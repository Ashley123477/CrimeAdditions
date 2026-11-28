"""Stage exact, locally supplied integration JARs; never search or download dependencies."""
import argparse
import hashlib
import json
from pathlib import Path
import shutil
import tempfile


def digest(path):
    value = hashlib.sha256()
    with path.open("rb") as source:
        for chunk in iter(lambda: source.read(1024 * 1024), b""):
            value.update(chunk)
    return value.hexdigest()


def prepare(manifest, source, destination, suite):
    entries = json.loads(Path(manifest).read_text(encoding="utf-8"))
    selected = [entry for entry in entries if suite in entry["suites"]]
    if not selected:
        raise ValueError(f"No pinned dependencies for suite: {suite}")
    names = [entry["filename"] for entry in selected]
    if len(set(names)) != len(names) or any(Path(name).name != name or "/" in name or "\\" in name or not name.endswith(".jar") for name in names):
        raise ValueError("Invalid or duplicate integration filenames")
    source, destination = Path(source), Path(destination)
    # Validate every input before copying, and reject stale/unpinned runtime JARs.
    for entry in selected:
        if digest(source / entry["filename"]) != entry["sha256"]:
            raise ValueError(f"Integration dependency checksum mismatch: {entry['filename']}")
    extras = {path.name for path in destination.glob("*.jar")} - set(names)
    if extras:
        raise ValueError("Unpinned JARs in destination: " + ", ".join(sorted(extras)))
    destination.mkdir(parents=True, exist_ok=True)
    for entry in selected:
        target = destination / entry["filename"]
        if target.is_file() and digest(target) == entry["sha256"]:
            continue
        with tempfile.NamedTemporaryFile(dir=destination, suffix=".pending", delete=False) as output:
            temporary = Path(output.name)
        try:
            shutil.copyfile(source / entry["filename"], temporary)
            if digest(temporary) != entry["sha256"]:
                raise ValueError(f"Dependency changed during copy: {entry['filename']}")
            temporary.replace(target)
        finally:
            temporary.unlink(missing_ok=True)
    return len(selected)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("suite", choices=["vending", "dupes"])
    parser.add_argument("source", type=Path)
    parser.add_argument("destination", type=Path)
    parser.add_argument("--manifest", type=Path, default=Path(__file__).resolve().parents[1] / "config/integration-tests.json")
    args = parser.parse_args()
    try:
        count = prepare(args.manifest, args.source, args.destination, args.suite)
    except (OSError, ValueError, KeyError, TypeError) as error:
        parser.exit(1, f"Integration dependency staging failed: {error}\n")
    print(f"Verified and staged {count} pinned {args.suite} dependencies (offline).")
