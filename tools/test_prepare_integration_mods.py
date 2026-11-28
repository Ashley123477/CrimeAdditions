"""Dependency integrity and isolation regressions for offline integration CI."""
import hashlib
import json
from pathlib import Path
import tempfile
import unittest
from prepare_integration_mods import prepare


class IntegrationStagingTests(unittest.TestCase):
    def setUp(self):
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.root = Path(self.temporary.name)
        self.source, self.target = self.root / "source", self.root / "target"
        self.source.mkdir()
        self.raw = b"frozen integration binary"
        (self.source / "fixture.jar").write_bytes(self.raw)
        self.entry = {"filename": "fixture.jar", "sha256": hashlib.sha256(self.raw).hexdigest(), "suites": ["vending"]}
        self.manifest = self.root / "pins.json"
        self.write_manifest([self.entry])

    def write_manifest(self, entries):
        self.manifest.write_text(json.dumps(entries), encoding="utf-8")

    def test_exact_inputs_copy_and_repeat_without_changes(self):
        self.assertEqual(prepare(self.manifest, self.source, self.target, "vending"), 1)
        self.assertEqual((self.target / "fixture.jar").read_bytes(), self.raw)
        timestamp = (self.target / "fixture.jar").stat().st_mtime_ns
        prepare(self.manifest, self.source, self.target, "vending")
        self.assertEqual((self.target / "fixture.jar").stat().st_mtime_ns, timestamp)

    def test_changed_and_missing_dependencies_fail_before_copy(self):
        (self.source / "fixture.jar").write_bytes(b"different release")
        with self.assertRaisesRegex(ValueError, "checksum mismatch"):
            prepare(self.manifest, self.source, self.target, "vending")
        self.assertFalse(self.target.exists())
        (self.source / "fixture.jar").unlink()
        with self.assertRaises(FileNotFoundError):
            prepare(self.manifest, self.source, self.target, "vending")

    def test_stale_unpinned_jar_is_rejected_without_deleting_it(self):
        self.target.mkdir()
        (self.target / "old-version.jar").write_bytes(b"unexpected")
        with self.assertRaisesRegex(ValueError, "Unpinned JARs"):
            prepare(self.manifest, self.source, self.target, "vending")
        self.assertTrue((self.target / "old-version.jar").exists())

    def test_unknown_suite_duplicate_and_path_escape_fail(self):
        with self.assertRaisesRegex(ValueError, "No pinned dependencies"):
            prepare(self.manifest, self.source, self.target, "dupes")
        self.write_manifest([self.entry, self.entry])
        with self.assertRaisesRegex(ValueError, "Invalid or duplicate"):
            prepare(self.manifest, self.source, self.target, "vending")
        for filename in ["../escaped.jar", r"..\escaped.jar"]:
            self.write_manifest([dict(self.entry, filename=filename)])
            with self.assertRaisesRegex(ValueError, "Invalid or duplicate"):
                prepare(self.manifest, self.source, self.target, "vending")


if __name__ == "__main__":
    unittest.main()
