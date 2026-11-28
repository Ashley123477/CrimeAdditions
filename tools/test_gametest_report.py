"""Regression checks for CI's handling of skipped and missing GameTests."""
import contextlib
import io
from pathlib import Path
import tempfile
import unittest
from check_gametest_report import check


class ReportTests(unittest.TestCase):
    def report(self, xml, required=()):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "results.xml"
            path.write_text(xml, encoding="utf-8")
            with contextlib.redirect_stdout(io.StringIO()):
                return check(path, required)

    def test_skip_is_not_a_pass(self):
        xml = '<testsuite tests="2" failures="0" skipped="1"><testcase name="ran"/><testcase name="optional"><skipped message="Missing fixture"/></testcase></testsuite>'
        self.assertEqual(self.report(xml, ["ran"]), "1 passed, 0 failed, 1 skipped")
        with self.assertRaisesRegex(ValueError, "Required check was skipped"):
            self.report(xml, ["optional"])

    def test_failure_cannot_be_green(self):
        with self.assertRaisesRegex(ValueError, "Failed tests"):
            self.report('<testsuite tests="1" failures="1" skipped="0"><testcase name="bad"><failure message="Assertion"/></testcase></testsuite>')

    def test_missing_required_check_is_rejected(self):
        with self.assertRaisesRegex(ValueError, "Required check is absent"):
            self.report('<testsuite tests="1" failures="0" skipped="0"><testcase name="other"/></testsuite>', ["migration"])

    def test_missing_report_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            with self.assertRaises(FileNotFoundError):
                check(Path(directory) / "never-created.xml", [])

    def test_all_skipped_and_inconsistent_totals_are_rejected(self):
        with self.assertRaisesRegex(ValueError, "No tests actually ran"):
            self.report('<testsuite tests="1" failures="0" skipped="1"><testcase name="optional"><skipped message="Missing mod"/></testcase></testsuite>')
        with self.assertRaisesRegex(ValueError, "Report totals"):
            self.report('<testsuite tests="2" failures="0" skipped="0"><testcase name="ran"/></testsuite>')


if __name__ == "__main__":
    unittest.main()
