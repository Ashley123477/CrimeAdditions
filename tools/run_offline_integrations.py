"""Run local vending/trash and duplication regressions using cached dependencies only."""
import argparse
from contextlib import contextmanager
from datetime import datetime
import json
import os
import signal
from pathlib import Path
import subprocess
import sys
import xml.etree.ElementTree as ET

from check_gametest_report import check
from prepare_integration_mods import prepare

ROOT = Path(__file__).resolve().parents[1]
DEFAULT_TIMEOUT = 20 * 60
SUITES = {
    "vending": {
        "flags": ["-PvendingChecks", "-PvendingPlotChecks", "-PpackModsDir=build/integration-mods/vending", "-PwithoutMekanism", "-PwithoutJei"],
        "required": ["allmodelssharebackendandupper", "barrelanddumpsteropenateverypartandretainnativestorage", "uppertradesinprotectedareawithoutgrantingbuildaccess", "chunkrepairsareboundedandeventuallycomplete", "helpergeometryandlightingneverreadworldorloadchunks", "legacyhelpergeometryrepairsandpersistswithoutlosingcontents"],
    },
    "dupes": {
        "flags": ["-PdupeChecks", "-PdupeModsDir=build/integration-mods/dupes", "-PwithoutJei"],
        "required": ["workbenchpartialfullandnormaltransfers", "assemblerpipedfluidandrealbucketsacrossgrid", "repackagerfulloutputcycleconservesincompleteorders", "schematicclipboardcannotmaterializeunpaidcomponents"],
    },
}


@contextmanager
def workspace_lock(root):
    """An OS lock survives crashes safely; keep its inode stable between runs."""
    path = root / "build/offline-ci/runner.lock"
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("a+b") as handle:
        if path.stat().st_size == 0:
            handle.write(b"\0")
            handle.flush()
        handle.seek(0)
        try:
            if os.name == "nt":
                import msvcrt
                msvcrt.locking(handle.fileno(), msvcrt.LK_NBLCK, 1)
            else:
                import fcntl
                fcntl.flock(handle.fileno(), fcntl.LOCK_EX | fcntl.LOCK_NB)
        except OSError as error:
            raise RuntimeError("Another offline test run is using this project. Wait for it to finish.") from error
        try:
            yield
        finally:
            handle.seek(0)
            if os.name == "nt":
                msvcrt.locking(handle.fileno(), msvcrt.LK_UNLCK, 1)
            else:
                fcntl.flock(handle.fileno(), fcntl.LOCK_UN)


def stop_process_tree(process):
    # Gradle launches Java children. Releasing the workspace lock while those
    # children still own the test world would let the next run collide with them.
    if os.name == "nt":
        subprocess.run(["taskkill", "/PID", str(process.pid), "/T", "/F"],
                       stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, check=False)
    else:
        try:
            os.killpg(process.pid, signal.SIGKILL)
        except ProcessLookupError:
            pass
    process.wait()


def execute(command, root, output, timeout):
    options = {"creationflags": subprocess.CREATE_NEW_PROCESS_GROUP} if os.name == "nt" else {"start_new_session": True}
    with subprocess.Popen(command, cwd=root, stdout=output, stderr=subprocess.STDOUT, **options) as process:
        try:
            return process.wait(timeout=timeout)
        except (subprocess.TimeoutExpired, KeyboardInterrupt):
            stop_process_tree(process)
            raise


def gradle(root, cache, task, flags, log, timeout=DEFAULT_TIMEOUT):
    wrapper = [str(root / "gradlew.bat")] if os.name == "nt" else ["bash", str(root / "gradlew")]
    command = wrapper + ["--gradle-user-home", str(cache), task, "-PciChecks"] + flags
    command += ["--offline", "--no-daemon", "--no-configuration-cache", "--console=plain"]
    with log.open("w", encoding="utf-8") as output:
        try:
            code = execute(command, root, output, timeout)
        except subprocess.TimeoutExpired as error:
            raise RuntimeError(f"{task} timed out after {timeout:g} seconds; stopped its process tree. Log: {log}") from error
    if code:
        raise RuntimeError(f"{task} failed (exit {code}). Log: {log}")


def run(root, cache, mods, selected, timeout=DEFAULT_TIMEOUT):
    try:
        with workspace_lock(root):
            return run_locked(root, cache, mods, selected, timeout)
    except (OSError, RuntimeError) as error:
        print(f"FAIL: {error}", file=sys.stderr, flush=True)
        return 1


def run_locked(root, cache, mods, selected, timeout):
    output = root / "build/offline-ci" / datetime.now().strftime("%Y%m%d-%H%M%S-%f")
    output.mkdir(parents=True)
    summary = {"status": "running", "offline": True, "suites": {}, "logs": str(output)}
    exit_code = 0
    try:
        for name in selected:
            spec = SUITES[name]
            print(f"{name}: checking local dependency files...", flush=True)
            prepare(root / "config/integration-tests.json", mods, root / "build/integration-mods" / name, name)
            evidence = root / "build/ci-gametest" / name / "test-results"
            (evidence / "gametest.xml").unlink(missing_ok=True)
            if name == "dupes":
                # Restart verification must use evidence created by this run.
                (evidence / "dupe-persistence-expected.nbt").unlink(missing_ok=True)
                (evidence / "dupe-persistence-reload.txt").unlink(missing_ok=True)
            print(f"{name}: running offline tests...", flush=True)
            gradle(root, cache, "runGameTestServer", spec["flags"], output / f"{name}.log", timeout)
            report = evidence / "gametest.xml"
            check(report, spec["required"])
            attributes = ET.parse(report).getroot().attrib
            skipped = int(attributes["skipped"])
            summary["suites"][name] = {"passed": int(attributes["tests"]) - skipped, "skipped": skipped, "report": str(report)}
            if name == "dupes":
                if not (evidence / "dupe-persistence-expected.nbt").is_file():
                    raise RuntimeError("Duplication tests produced no fresh restart evidence")
                print("dupes: checking saved items in a fresh server process...", flush=True)
                gradle(root, cache, "runServer", spec["flags"] + ["-PdupeReload"], output / "dupes-restart.log", timeout)
                restart = (evidence / "dupe-persistence-reload.txt").read_text(encoding="utf-8").strip()
                if not restart.startswith("PASS:"):
                    raise RuntimeError("Duplication restart verification did not pass")
                summary["suites"][name]["restart"] = restart
        summary["status"] = "passed"
        total = sum(suite["passed"] for suite in summary["suites"].values())
        print(f"PASS: {total} tests; all required checks ran successfully.", flush=True)
    except (OSError, ValueError, KeyError, RuntimeError, ET.ParseError) as error:
        exit_code = 1
        summary.update(status="failed", error=str(error))
        print(f"FAIL: {error}", file=sys.stderr, flush=True)
    except KeyboardInterrupt:
        exit_code = 130
        summary.update(status="interrupted", error="Stopped by user")
    finally:
        summary["exit_code"] = exit_code
        rendered = json.dumps(summary, indent=2) + "\n"
        (output / "results.json").write_text(rendered, encoding="utf-8")
        (root / "build/offline-ci/latest-results.json").write_text(rendered, encoding="utf-8")
        print(f"Results: {root / 'build/offline-ci/latest-results.json'}", flush=True)
    return exit_code


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--suite", choices=["all", *SUITES], default="all")
    parser.add_argument("--mods", type=Path, default=ROOT / ".offline-ci/dependencies")
    parser.add_argument("--gradle-user-home", type=Path, default=ROOT / ".gradle-user")
    parser.add_argument("--timeout-seconds", type=int, default=DEFAULT_TIMEOUT, help="Maximum seconds per Gradle/server process (default: 1200)")
    args = parser.parse_args()
    if args.timeout_seconds <= 0:
        parser.error("--timeout-seconds must be positive")
    selected = list(SUITES) if args.suite == "all" else [args.suite]
    return run(ROOT, args.gradle_user_home.resolve(), args.mods.resolve(), selected, args.timeout_seconds)


if __name__ == "__main__":
    raise SystemExit(main())
