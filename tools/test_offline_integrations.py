"""Ensure the local runner cannot report success after missing evidence or failed tasks."""
import contextlib
import hashlib
import io
import json
import subprocess
import sys
import time
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import run_offline_integrations as runner


class OfflineRunnerTests(unittest.TestCase):
    def setUp(self):
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.root = Path(self.temporary.name)
        self.mods = self.root / "mods"
        self.mods.mkdir()
        (self.mods / "fixture.jar").write_bytes(b"frozen fixture")
        (self.root / "config").mkdir()
        (self.root / "config/integration-tests.json").write_text(json.dumps([{
            "filename": "fixture.jar", "sha256": hashlib.sha256(b"frozen fixture").hexdigest(), "suites": ["vending", "dupes"]
        }]))

    def execute(self, callback, selected=None):
        with patch.object(runner, "gradle", side_effect=callback) as gradle, contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(io.StringIO()):
            code = runner.run(self.root, self.root / "cache", self.mods, selected or list(runner.SUITES))
        summary = json.loads((self.root / "build/offline-ci/latest-results.json").read_text())
        return code, summary, gradle

    def test_gradle_failure_is_not_a_pass_and_stops_before_restart(self):
        code, summary, gradle = self.execute(RuntimeError("simulated Gradle failure"))
        self.assertEqual(code, 1)
        self.assertEqual(summary["status"], "failed")
        self.assertIn("simulated Gradle failure", summary["error"])
        self.assertEqual(gradle.call_count, 1)

    def test_missing_required_test_is_not_a_pass(self):
        def wrong_report(root, cache, task, flags, log, timeout):
            evidence = root / "build/ci-gametest/vending/test-results"
            evidence.mkdir(parents=True)
            (evidence / "gametest.xml").write_text('<testsuite tests="1" skipped="0" failures="0"><testcase name="unrelated"/></testsuite>')
        code, summary, gradle = self.execute(wrong_report, ["vending"])
        self.assertEqual(code, 1)
        self.assertIn("Required check is absent", summary["error"])

    def test_stale_restart_evidence_is_removed_and_fresh_evidence_required(self):
        evidence = self.root / "build/ci-gametest/dupes/test-results"
        evidence.mkdir(parents=True)
        (evidence / "dupe-persistence-expected.nbt").write_bytes(b"stale")
        (evidence / "dupe-persistence-reload.txt").write_text("PASS: stale")
        def cases_without_evidence(root, cache, task, flags, log, timeout):
            names = runner.SUITES["dupes"]["required"]
            cases = ''.join(f'<testcase name="{name}"/>' for name in names)
            (evidence / "gametest.xml").write_text(f'<testsuite tests="{len(names)}" skipped="0" failures="0">{cases}</testsuite>')
        code, summary, gradle = self.execute(cases_without_evidence, ["dupes"])
        self.assertEqual(code, 1)
        self.assertIn("no fresh restart evidence", summary["error"])
        self.assertEqual(gradle.call_count, 1)
        self.assertFalse((evidence / "dupe-persistence-reload.txt").exists())

    def test_every_gradle_invocation_forces_offline_and_propagates_failure(self):
        with patch.object(runner, "execute", return_value=17) as process:
            with self.assertRaisesRegex(RuntimeError, "exit 17"):
                runner.gradle(self.root, self.root / "cache", "runGameTestServer", [], self.root / "failure.log")
        self.assertIn("--offline", process.call_args.args[0])
        self.assertIn("--no-daemon", process.call_args.args[0])
        self.assertEqual(process.call_args.args[3], runner.DEFAULT_TIMEOUT)

    def test_second_run_is_rejected_before_staging_or_changing_results(self):
        latest = self.root / "build/offline-ci/latest-results.json"
        latest.parent.mkdir(parents=True)
        latest.write_text('previous completed run')
        with runner.workspace_lock(self.root), patch.object(runner, "prepare") as prepare, patch.object(runner, "gradle") as gradle:
            with contextlib.redirect_stderr(io.StringIO()) as errors:
                self.assertEqual(runner.run(self.root, self.root/'cache', self.mods, ['vending']), 1)
            self.assertIn("Another offline test run", errors.getvalue())
            prepare.assert_not_called()
            gradle.assert_not_called()
        self.assertEqual(latest.read_text(), 'previous completed run')
        # The lock file remains, but the OS lock is released after exceptions.
        with self.assertRaisesRegex(RuntimeError, "simulated"):
            with runner.workspace_lock(self.root):
                raise RuntimeError("simulated")
        with runner.workspace_lock(self.root):
            pass

    def test_stale_report_cannot_make_a_noop_task_pass(self):
        evidence = self.root / "build/ci-gametest/vending/test-results"
        evidence.mkdir(parents=True)
        (evidence / "gametest.xml").write_text('stale')
        code, summary, _ = self.execute(lambda *args: None, ['vending'])
        self.assertEqual(code, 1)
        self.assertFalse((evidence / "gametest.xml").exists())

    def test_timeout_is_a_failure_with_log_location(self):
        with patch.object(runner, "execute", side_effect=subprocess.TimeoutExpired('gradle', 5)):
            with self.assertRaisesRegex(RuntimeError, "timed out after 5 seconds.*failure.log"):
                runner.gradle(self.root, self.root/'cache', 'runServer', [], self.root/'failure.log', 5)

    def test_crashed_owner_releases_cross_process_lock(self):
        script = "from pathlib import Path; import sys; import run_offline_integrations as r; " \
                 "lock=r.workspace_lock(Path(sys.argv[1])); lock.__enter__(); print('locked', flush=True); sys.stdin.read()"
        with subprocess.Popen([sys.executable, '-c', script, str(self.root)], cwd=Path(runner.__file__).parent,
                              stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True) as owner:
            try:
                self.assertEqual(owner.stdout.readline().strip(), 'locked')
                with self.assertRaisesRegex(RuntimeError, "Another offline test run"):
                    with runner.workspace_lock(self.root):
                        self.fail('Other process did not hold the lock')
            finally:
                owner.kill()
                owner.wait(timeout=5)
        with runner.workspace_lock(self.root):
            pass

    def test_interruption_records_failure_and_releases_lock(self):
        code, summary, _ = self.execute(KeyboardInterrupt())
        self.assertEqual(code, 130)
        self.assertEqual(summary['status'], 'interrupted')
        with runner.workspace_lock(self.root):
            pass

    def test_real_timeout_stops_child_processes(self):
        marker = self.root / 'survived.txt'
        child = "import time; from pathlib import Path; print('child ready', flush=True); time.sleep(3); Path(" + repr(str(marker)) + ").write_text('still alive')"
        parent = "import subprocess,sys,time; subprocess.Popen([sys.executable, '-c', " + repr(child) + "]); time.sleep(30)"
        log = self.root / 'tree.log'
        started = time.monotonic()
        with log.open('w') as output:
            with self.assertRaises(subprocess.TimeoutExpired):
                runner.execute([sys.executable, '-c', parent], self.root, output, 2)
        self.assertLess(time.monotonic() - started, 10)
        self.assertIn('child ready', log.read_text())
        time.sleep(2)
        self.assertFalse(marker.exists(), 'Timed-out Java-equivalent child escaped cleanup')


if __name__ == "__main__":
    unittest.main()
