#!/usr/bin/env python3
"""Validate deployment configuration without Docker daemon access or real secrets."""
import json
import hashlib
import os
from pathlib import Path
import shutil
import subprocess
import tempfile

root = Path(__file__).resolve().parent.parent
env = os.environ.copy()
for key in list(env):
    if key.endswith("_IMAGE_TAG"):
        del env[key]
for line in (root / "deploy/.env.example").read_text().splitlines():
    if line and not line.startswith("#") and "=" in line:
        name, value = line.split("=", 1)
        env[name] = value or f"test-{name.lower()}-0123456789abcdef0123456789abcdef"
env.update(IMAGE_PREFIX="ghcr.io/andrewgein/mirea-dev-hub", IMAGE_TAG="a" * 40)
config = json.loads(subprocess.check_output([
    "docker", "compose", "--env-file", "/dev/null", "-f", str(root / "deploy/compose.yml"),
    "config", "--format", "json"
], env=env, text=True))
services = config["services"]
backend = sorted(p.name for p in (root / "backend").iterdir()
                 if p.is_dir() and (p.name.endswith("-service") or p.name == "api-gateway"))
for name in backend + ["frontend"]:
    assert services[name]["image"] == f"{env['IMAGE_PREFIX']}/{name}:{env['IMAGE_TAG']}", name
    assert (root / ("frontend/package.json" if name == "frontend" else f"backend/{name}/build.gradle.kts")).is_file()
with tempfile.TemporaryDirectory(prefix="devhub-image-tags-check-") as temporary:
    manifest = Path(temporary) / "image-tags.env"
    tags = {name: hashlib.sha256(name.encode()).hexdigest() for name in backend + ["frontend"]}
    manifest.write_text("".join(f"{name.upper().replace('-', '_')}_IMAGE_TAG={tag}\n" for name, tag in tags.items()))
    mixed = json.loads(subprocess.check_output([
        "docker", "compose", "--env-file", "/dev/null", "--env-file", str(manifest),
        "-f", str(root / "deploy/compose.yml"), "config", "--format", "json"
    ], env=env, text=True))
    for name, tag in tags.items():
        assert mixed["services"][name]["image"] == f"{env['IMAGE_PREFIX']}/{name}:{tag}", name
for name, service in services.items():
    for port in service.get("ports", []):
        if name == "nginx":
            assert port["target"] == 80 and str(port["published"]) == "80", "nginx must publish 80:80"
            assert port.get("host_ip", "0.0.0.0") in ("", "0.0.0.0", "::"), "nginx must be publicly bound"
        else:
            assert port["host_ip"] == "127.0.0.1", f"Public backend port: {name}"
assert services["api-gateway"]["scale"] == 1
assert any(mount.get("target") == "/run/secrets/signing.p12" and mount.get("read_only")
           for mount in services["auth-service"]["volumes"])
assert services["api-gateway"]["depends_on"]["nginx"]["condition"] == "service_healthy"
assert "api-gateway" not in services["nginx"].get("depends_on", {})
postgres_env = services["postgres"]["environment"]
passwords = []
for name in backend:
    runtime = services[name]["environment"]
    if "DB_URL" in runtime:
        role = runtime["DB_USERNAME"]
        expected = postgres_env[f"{role.upper()}_DB_PASSWORD"]
        assert runtime["DB_PASSWORD"] == expected, name
        assert runtime["DB_URL"] == f"jdbc:postgresql://postgres:5432/mdh_{role}", name
        passwords.append(expected)
assert len(set(passwords)) == len(passwords), "Database credentials must be isolated"
for name in ["profile-service", "project-service", "access-service", "repository-service", "review-service"]:
    assert services[name]["environment"]["GRPC_SERVER_HOST"] == "0.0.0.0", name
for name in [n for n in backend if n != "api-gateway"]:
    gateway_url = services["api-gateway"]["environment"][name.replace("-service", "").upper() + "_SERVICE_URL"]
    assert gateway_url == f"http://{name}:{services[name]['environment']['SERVER_PORT']}", name
assert set(config["volumes"]) == {"postgres-data", "kafka-data", "redis-data", "gitea-data", "opensearch-data"}
assert "clean build" in (root / "backend/Dockerfile").read_text()
assert "npm run build" in (root / "frontend/Dockerfile").read_text()
subprocess.run(["sh", "-n", str(root / "deploy/deploy.sh")], check=True)
subprocess.run(["sh", "-n", str(root / "deploy/postgres/init.sh")], check=True)
missing_secret = env.copy()
missing_secret["AUTH_DB_PASSWORD"] = ""
assert subprocess.run([
    "docker", "compose", "--env-file", "/dev/null", "-f", str(root / "deploy/compose.yml"), "config", "--quiet"
], env=missing_secret, capture_output=True).returncode != 0, "Empty database secret must fail closed"
with tempfile.TemporaryDirectory(prefix="devhub-deploy-check-") as temporary:
    invalid = env.copy()
    invalid.update(DEPLOY_DIR=temporary, IMAGE_TAG="../../invalid")
    assert subprocess.run(["sh", str(root / "deploy/deploy.sh")], env=invalid, capture_output=True).returncode != 0
    assert not list(Path(temporary).iterdir()), "Invalid deployment input must not write files"

if shutil.which("nginx"):
    with tempfile.TemporaryDirectory(prefix="devhub-nginx-check-") as temporary:
        folder = Path(temporary)
        proxy = folder / "proxy.conf"
        proxy.write_text((root / "deploy/nginx/proxy.conf").read_text())
        template = (root / "deploy/nginx/default.conf.template").read_text()
        for name in ["APP_HOST", "AUTH_HOST"]:
            template = template.replace("${" + name + "}", env[name])
        template = template.replace("/etc/nginx/snippets/devhub-proxy.conf", str(proxy))
        # Native CI checks run without root; production still listens on container port 80.
        template = template.replace("listen 80;", "listen 127.0.0.1:18080;")
        assert "listen 80;" not in template
        path = folder / "nginx.conf"
        path.write_text(f"error_log stderr;\npid {folder}/nginx.pid;\nevents {{}}\nhttp {{ access_log off;\n" + template + "\n}\n")
        subprocess.run(["nginx", "-t", "-p", str(folder) + "/", "-c", str(path)], check=True)
else:
    print("nginx binary unavailable; rendered syntax check skipped")
print(f"Validated {len(backend) + 1} application images, public nginx/private backend ports, database credentials, mounts, and deployment scripts")
