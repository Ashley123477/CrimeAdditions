# Local offline tests

From the CrimeAdditions project folder in PowerShell, run:

```powershell
.\test-offline.bat
```

This runs the vending/trash tests, the duplication tests, and a fresh-server restart check of saved item counts/components. It prints **PASS** only when the required tests and restart verification succeed. A failed command returns a nonzero exit code.

The setup on this PC is ready: Java 21 and Python are installed, Gradle dependencies are cached in `.gradle-user`, and all 22 pinned integration JARs are stored in `.offline-ci/dependencies`. The local JAR store survives `gradlew clean` and is excluded from Git. Every run checks its hashes against `config/integration-tests.json`, then stages only the required files into `build/integration-mods`.

No GitHub account, WSL, background service or scheduler is required. Gradle always receives `--offline`; the runner does not look up or download mods. Test worlds are under `build/ci-gametest/vending` and `build/ci-gametest/dupes`. The live server world is not opened.

Results are written to `build/offline-ci/latest-results.json`. Each run also retains a timestamped folder in `build/offline-ci` containing its results and full vending, duplication and restart logs.

Only one invocation may run in this project at a time. A second command exits with a clear message before changing test worlds or results. The OS releases the lock when the process exits; the persistent `runner.lock` file does not need deleting. Wait for the active command to finish before running another Gradle command against its test worlds or cleaning `build`.

Each Gradle/server process has a 20-minute limit. A timeout or Ctrl+C stops its child processes before releasing the project lock, and records a failed or interrupted result. To change the limit, pass a positive number of seconds, for example `--timeout-seconds 1800`. Each run removes old test reports before launch, so stale results cannot make an incomplete run pass.

To run just one suite:

```powershell
.\test-offline.bat --suite vending
.\test-offline.bat --suite dupes
```

The duplication option includes its restart check. If dependencies need to come from another explicitly selected local folder, use `--mods "C:/path/to/dependencies"`. Only the exact pinned versions are accepted. Missing or changed files stop the run; there is no automatic download fallback.
