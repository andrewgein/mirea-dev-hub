import hashlib
import os
from pathlib import Path
import subprocess
import tempfile
import unittest

import images

SERVICES = ["auth-service", "profile-service", "organization-service", "project-service", "access-service",
            "repository-service", "implementation-service", "review-service", "transfer-service", "search-service",
            "notification-service", "api-gateway", "frontend"]


class DeploymentManifestTest(unittest.TestCase):
    def setUp(self):
        self.temporary = tempfile.TemporaryDirectory(prefix="devhub-deploy-manifest-")
        self.addCleanup(self.temporary.cleanup)
        self.root = Path(self.temporary.name)
        self.target = self.root / "deployment"
        (self.target / "secrets").mkdir(parents=True)
        (self.target / ".env").write_text("host-secret-file-must-not-change\n")
        (self.target / "secrets/signing.p12").write_text("test fixture, not a key")
        self.manifest = self.root / "candidate.env"
        self.manifest.write_text(images.manifest({service: hashlib.sha256(service.encode()).hexdigest() for service in SERVICES}))
        binary = self.root / "bin"
        binary.mkdir()
        docker = binary / "docker"
        docker.write_text('#!/bin/sh\nprintf "%s\\n" "$*" >> "$DOCKER_CALLS"\n'
                          'case "$*" in *"--wait-timeout 600"*) exit "${FAIL_ROLLOUT:-0}";; esac\nexit 0\n')
        docker.chmod(0o755)
        self.log = self.root / "docker.log"
        self.env = os.environ.copy()
        self.env.update(DEPLOY_DIR=str(self.target), IMAGE_PREFIX="ghcr.io/example/project", IMAGE_TAG="a" * 40,
                        IMAGE_MANIFEST=str(self.manifest), DOCKER_CALLS=str(self.log),
                        PATH=str(binary) + os.pathsep + self.env["PATH"])
        self.script = Path(__file__).with_name("deploy.sh")

    def run_deploy(self):
        return subprocess.run(["sh", str(self.script)], env=self.env, capture_output=True, text=True)

    def test_per_service_tags_are_used_without_sourcing_the_manifest(self):
        result = self.run_deploy()
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertEqual(self.manifest.read_text(), (self.target / "image-tags.env").read_text())
        self.assertEqual("a" * 40, (self.target / "current-image-tag").read_text().strip())
        self.assertEqual("host-secret-file-must-not-change\n", (self.target / ".env").read_text())
        self.assertTrue(all(f"--env-file {self.manifest}" in line for line in self.log.read_text().splitlines()))

    def test_failed_rollout_preserves_last_healthy_manifest(self):
        previous = self.target / "image-tags.env"
        previous.write_text("previous healthy image versions")
        self.env["FAIL_ROLLOUT"] = "1"
        self.assertNotEqual(0, self.run_deploy().returncode)
        self.assertEqual("previous healthy image versions", previous.read_text())
        self.assertFalse((self.target / "current-image-tag").exists())

    def test_malformed_tag_is_rejected_before_any_docker_command(self):
        payload = self.manifest.read_text().splitlines()
        payload[0] = f"ACCESS_SERVICE_IMAGE_TAG=$(touch {self.root / 'injected'})"
        self.manifest.write_text("\n".join(payload) + "\n")
        self.assertNotEqual(0, self.run_deploy().returncode)
        self.assertFalse(self.log.exists())
        self.assertFalse((self.target / "compose.yml").exists())
        self.assertFalse((self.root / "injected").exists())

    def test_missing_service_tag_is_rejected(self):
        self.manifest.write_text("\n".join(self.manifest.read_text().splitlines()[1:]) + "\n")
        self.assertNotEqual(0, self.run_deploy().returncode)
        self.assertFalse(self.log.exists())

    def test_duplicate_service_tag_is_rejected(self):
        lines = self.manifest.read_text().splitlines()
        lines[-1] = lines[0]
        self.manifest.write_text("\n".join(lines) + "\n")
        self.assertNotEqual(0, self.run_deploy().returncode)
        self.assertFalse(self.log.exists())

    def test_existing_single_tag_manual_deployment_remains_available(self):
        del self.env["IMAGE_MANIFEST"]
        result = self.run_deploy()
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertFalse((self.target / "image-tags.env").exists())


if __name__ == "__main__":
    unittest.main()
