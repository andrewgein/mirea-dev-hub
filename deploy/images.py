#!/usr/bin/env python3
"""Plan service images from committed build inputs, not the whole repository SHA."""
import argparse
import base64
import hashlib
import json
import os
from pathlib import Path
import posixpath
import re
import subprocess

GLOBAL_INPUTS = (".dockerignore", ".github/workflows/images-and-deploy.yml", "deploy/images.py")
PROJECT_DIR = re.compile(r'project\("[^"]+"\)\s*\.projectDir\s*=\s*file\("([^"]+)"\)')


def git(root, *args):
    return subprocess.check_output(["git", "-C", str(root), *args])


def files_at(root, ref):
    git(root, "rev-parse", "--verify", f"{ref}^{{commit}}")
    files = {}
    for entry in git(root, "ls-tree", "-r", "-z", ref).split(b"\0"):
        if entry:
            metadata, path = entry.split(b"\t", 1)
            files[path.decode()] = metadata.decode()
    return files


def services_in(files):
    services = sorted(path.split("/")[1] for path in files
                      if re.fullmatch(r'backend/[^/]+/build\.gradle\.kts', path)
                      and (path.split("/")[1].endswith("-service") or path.split("/")[1] == "api-gateway"))
    if "frontend/package.json" in files:
        services.append("frontend")
    return services


def input_paths(root, ref, files, service):
    paths = list(GLOBAL_INPUTS)
    if service == "frontend":
        paths.append("frontend")
    else:
        directory = f"backend/{service}"
        paths += [directory, "backend/Dockerfile", "backend/auth-service/gradlew", "backend/auth-service/gradle"]
        settings_path = f"{directory}/settings.gradle.kts"
        settings = git(root, "show", f"{ref}:{settings_path}").decode()
        for relative in PROJECT_DIR.findall(settings):
            module = posixpath.normpath(posixpath.join(directory, relative))
            if not (module == "backend/shared" or module.startswith("backend/shared/")) or f"{module}/build.gradle.kts" not in files:
                raise ValueError(f"Unsupported/missing Gradle module: {module}")
            # The gRPC module is the shared root; its nested sibling modules are not its inputs.
            paths += [f"{module}/build.gradle.kts", f"{module}/src"]
    return paths


def fingerprints(root, ref):
    files = files_at(root, ref)
    result = {}
    for service in services_in(files):
        paths = input_paths(root, ref, files, service)
        digest = hashlib.sha256()
        for path, metadata in sorted(files.items()):
            if any(path == prefix or path.startswith(prefix + "/") for prefix in paths):
                digest.update(f"{metadata}\t{path}\n".encode())
        result[service] = digest.hexdigest()
    return result


def manifest(tags):
    return "".join(f"{service.upper().replace('-', '_')}_IMAGE_TAG={tag}\n" for service, tag in sorted(tags.items()))


def select(tags, previous=None, available=None, force=False):
    if force:
        return list(tags)
    if previous is not None:
        return [service for service, tag in tags.items() if previous.get(service) != tag]
    if available is not None:
        return [service for service, tag in tags.items() if not available(service, tag)]
    return list(tags)


def image_available(image):
    try:
        probe = subprocess.run(["docker", "manifest", "inspect", image], capture_output=True, timeout=30)
        return probe.returncode == 0
    except subprocess.TimeoutExpired:
        return False


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--ref", default="HEAD")
    parser.add_argument("--manifest-output", type=Path, help="Write the complete per-service tag manifest")
    parser.add_argument("--base", help="PR base commit; only changed fingerprints are built")
    parser.add_argument("--check-registry", action="store_true", help="Build missing GHCR images, including gaps left by failed builds")
    parser.add_argument("--force", action="store_true", help="Rebuild all images, e.g. to update moving base images")
    args = parser.parse_args()
    if args.base and args.check_registry:
        parser.error("--base and --check-registry are mutually exclusive")
    root = Path(__file__).resolve().parent.parent
    tags = fingerprints(root, args.ref)
    if not tags:
        raise ValueError("No application build files found")
    previous = fingerprints(root, args.base) if args.base else None
    prefix = os.environ.get("IMAGE_PREFIX", "")
    if args.check_registry and not re.fullmatch(r"ghcr\.io/[a-z0-9._/-]+", prefix):
        parser.error("Set IMAGE_PREFIX to the lowercase GHCR repository prefix")

    def available(service, tag):
        # Never skip a build if registry availability/permissions cannot be confirmed.
        return image_available(f"{prefix}/{service}:{tag}")

    selected = select(tags, previous, available if args.check_registry else None, args.force)
    matrix = {"include": [{"service": service, "tag": tags[service]} for service in selected]}
    image_env = manifest(tags)
    if args.manifest_output:
        args.manifest_output.write_text(image_env)
    print("Images to build:", ", ".join(selected) or "none (all reusable)")
    if output := os.environ.get("GITHUB_OUTPUT"):
        with open(output, "a") as stream:
            stream.write("matrix=" + json.dumps(matrix, separators=(",", ":")) + "\n")
            stream.write("has_images=" + str(bool(selected)).lower() + "\n")
            stream.write("image_env_b64=" + base64.b64encode(image_env.encode()).decode() + "\n")


if __name__ == "__main__":
    main()
