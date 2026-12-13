import re
import subprocess
import tempfile
from pathlib import Path
import unittest
from unittest.mock import patch

import images


class ImagePlanningTest(unittest.TestCase):
    def setUp(self):
        self.temporary = tempfile.TemporaryDirectory(prefix="devhub-image-plan-")
        self.addCleanup(self.temporary.cleanup)
        self.root = Path(self.temporary.name)
        self.run_git("init", "-q", "-b", "main")
        self.run_git("config", "user.name", "CI test")
        self.run_git("config", "user.email", "ci@example.invalid")
        for path in images.GLOBAL_INPUTS:
            self.write(path, "configuration")
        self.write("backend/Dockerfile", "build")
        self.write("backend/auth-service/gradlew", "wrapper")
        self.write("backend/auth-service/gradle/wrapper/gradle-wrapper.properties", "distribution")
        for module in ["shared", "shared/kafka-contracts", "shared/outbox", "shared/notifications"]:
            self.write(f"backend/{module}/build.gradle.kts", "plugins {}")
            self.write(f"backend/{module}/src/main/source", "source")
        for service, modules in {
            "auth-service": ["shared/kafka-contracts"],
            "project-service": ["shared", "shared/kafka-contracts", "shared/outbox"],
            "access-service": ["shared", "shared/kafka-contracts", "shared/outbox", "shared/notifications"],
            "organization-service": [],
            "api-gateway": [],
        }.items():
            self.write(f"backend/{service}/build.gradle.kts", "plugins {}")
            self.write(f"backend/{service}/src/main/source", service)
            self.write(f"backend/{service}/settings.gradle.kts", "\n".join(
                f'project(":module{i}").projectDir = file("../{module}")' for i, module in enumerate(modules)))
        self.write("frontend/package.json", "{}")
        self.write("frontend/src/main.ts", "frontend")
        self.write("deploy/compose.yml", "compose")
        self.run_git("add", ".")
        self.run_git("commit", "-q", "-m", "baseline")
        self.before = images.fingerprints(self.root, "HEAD")

    def run_git(self, *args):
        return subprocess.check_output(["git", "-C", str(self.root), *args], stderr=subprocess.STDOUT)

    def write(self, path, text):
        target = self.root / path
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(text)

    def changed(self, path):
        self.write(path, "updated source")
        self.run_git("add", path)
        self.run_git("commit", "-q", "-m", "change")
        after = images.fingerprints(self.root, "HEAD")
        return set(images.select(after, previous=self.before))

    def test_frontend_change_builds_frontend_only(self):
        self.assertEqual({"frontend"}, self.changed("frontend/src/main.ts"))

    def test_service_change_builds_that_service_only(self):
        self.assertEqual({"project-service"}, self.changed("backend/project-service/src/main/source"))

    def test_grpc_change_rebuilds_consumers(self):
        self.assertEqual({"project-service", "access-service"}, self.changed("backend/shared/src/main/source"))

    def test_kafka_contract_change_rebuilds_consumers(self):
        self.assertEqual({"auth-service", "project-service", "access-service"},
                         self.changed("backend/shared/kafka-contracts/src/main/source"))

    def test_nested_shared_module_does_not_invalidate_every_grpc_consumer(self):
        self.assertEqual({"access-service"}, self.changed("backend/shared/notifications/src/main/source"))

    def test_outbox_change_does_not_rebuild_unrelated_services(self):
        self.assertEqual({"project-service", "access-service"}, self.changed("backend/shared/outbox/src/main/source"))

    def test_backend_dockerfile_change_rebuilds_backend_only(self):
        self.assertEqual(set(self.before) - {"frontend"}, self.changed("backend/Dockerfile"))

    def test_wrapper_change_rebuilds_backend_only(self):
        self.assertEqual(set(self.before) - {"frontend"}, self.changed("backend/auth-service/gradlew"))

    def test_deployment_configuration_change_requires_no_image_build(self):
        self.assertEqual(set(), self.changed("deploy/compose.yml"))

    def test_workflow_change_rebuilds_all_images(self):
        self.assertEqual(set(self.before), self.changed(".github/workflows/images-and-deploy.yml"))

    def test_missing_image_from_failed_previous_build_is_retried(self):
        self.assertEqual(["auth-service"], images.select(self.before,
            available=lambda service, tag: service != "auth-service"))

    def test_registry_timeout_does_not_skip_an_unconfirmed_image(self):
        with patch("images.subprocess.run", side_effect=subprocess.TimeoutExpired(["docker"], 30)):
            self.assertFalse(images.image_available("ghcr.io/example/project:tag"))

    def test_registry_probe_only_reuses_successfully_inspected_images(self):
        for status in [0, 1]:
            with patch("images.subprocess.run", return_value=subprocess.CompletedProcess(["docker"], status)):
                self.assertEqual(status == 0, images.image_available("ghcr.io/example/project:tag"))

    def test_existing_images_skip_builds_and_manual_force_rebuilds(self):
        self.assertEqual([], images.select(self.before, available=lambda service, tag: True))
        self.assertEqual(list(self.before), images.select(self.before, available=lambda service, tag: True, force=True))

    def test_manifest_contains_one_safe_tag_per_service(self):
        lines = images.manifest(self.before).splitlines()
        self.assertEqual(len(self.before), len(lines))
        self.assertTrue(all(re.fullmatch(r"[A-Z_]+_IMAGE_TAG=[0-9a-f]{64}", line) for line in lines))

    def test_untracked_files_do_not_change_tags(self):
        self.write("frontend/src/untracked.ts", "not committed")
        self.assertEqual(self.before, images.fingerprints(self.root, "HEAD"))

    def test_unsupported_shared_dependency_fails_instead_of_skipping_it(self):
        self.write("backend/access-service/settings.gradle.kts", 'project(":bad").projectDir = file("../../outside")')
        self.run_git("add", ".")
        self.run_git("commit", "-q", "-m", "invalid dependency")
        with self.assertRaises(ValueError):
            images.fingerprints(self.root, "HEAD")


if __name__ == "__main__":
    unittest.main()
