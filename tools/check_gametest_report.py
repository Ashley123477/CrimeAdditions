"""Validate the GameTest JUnit report and require selected checks to actually run."""
import argparse
import os
from pathlib import Path
import xml.etree.ElementTree as ET


def check(path, required):
    suite = ET.parse(path).getroot()
    cases = suite.findall("testcase")
    names = {case.attrib["name"]: case for case in cases}
    if len(names) != len(cases):
        raise ValueError("Duplicate test names in report")
    failures = [case for case in cases if case.find("failure") is not None or case.find("error") is not None]
    skipped = [case for case in cases if case.find("skipped") is not None]
    if int(suite.attrib["tests"]) != len(cases) or int(suite.attrib["skipped"]) != len(skipped):
        raise ValueError("Report totals do not match its test cases")
    if int(suite.attrib["failures"]) + int(suite.attrib.get("errors", "0")) != len(failures):
        raise ValueError("Failure totals do not match the test cases")
    if not cases or len(skipped) == len(cases):
        raise ValueError("No tests actually ran")
    if failures:
        raise ValueError("Failed tests: " + ", ".join(case.attrib["name"] for case in failures))
    for name in required:
        if name not in names:
            raise ValueError("Required check is absent: " + name)
        if names[name].find("skipped") is not None:
            raise ValueError("Required check was skipped: " + name)
    summary = f"{len(cases) - len(skipped)} passed, 0 failed, {len(skipped)} skipped"
    print(summary)
    for case in skipped:
        print(f"SKIPPED {case.attrib['name']}: {case.find('skipped').attrib['message']}")
    return summary


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("report", type=Path)
    parser.add_argument("--require", action="append", default=[])
    args = parser.parse_args()
    try:
        summary = check(args.report, args.require)
    except (OSError, ET.ParseError, ValueError, KeyError) as error:
        parser.exit(1, f"GameTest report validation failed: {error}\n")
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with Path(os.environ["GITHUB_STEP_SUMMARY"]).open("a", encoding="utf-8") as output:
            output.write(f"GameTests: **{summary}**\n")
