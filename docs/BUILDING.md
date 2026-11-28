# Portable builds and gameplay CI

Use a Java 21 JDK and the checked-in Gradle 9.2.1 wrapper. CI pins Temurin 21.0.12+8. The first build needs network access to the public dependency repositories; subsequent builds can use `--offline` once the required artifacts are cached.

```powershell
./gradlew.bat build compileGametestJava compileQuestVerificationJava
```

On Linux/macOS, use `bash ./gradlew` in place of `./gradlew.bat`. The wrapper works from Windows paths containing spaces and ampersands.

The release is `build/libs/crimeadditions-1.0.42.jar`. Normal builds write inside the checkout. They do not need an installed modpack, `libs/dev`, a sibling project, or the workspace's external `build-tools` folder. Checked-in production resources are used directly; asset generators and art tooling are not needed to compile the release.

## Dependency pins and integrity

`build.gradle` lists every public mod dependency explicitly and disables their transitive dependencies. This prevents upstream POMs from adding older FTB libraries or recipe viewers. These are development/compile dependencies; players' required and optional mods remain described by `neoforge.mods.toml`.

| Dependency | Pinned release | Source |
| --- | --- | --- |
| FTB Quests | 2101.1.36 | FTB Maven |
| FTB Library | 2101.1.37 | FTB Maven |
| FTB Teams | 2101.1.11 | FTB Maven |
| FTB Filter System | 21.1.4 | FTB Maven |
| Architectury | 13.0.11 | Architectury Maven |
| CustomNPCs Unofficial | 1.21.1.20251230, file 7411561 | Curse Maven, compile-only; NPC verification runtime |
| Mekanism | 10.7.19.85, version ID `5KzzycBT` | Modrinth Maven |
| JEI | 19.57.0.450, version ID `Tn0dgwL0` | Modrinth Maven |
| EMI | 1.1.24, version ID `5sIPA1To` | Modrinth Maven |
| AE2 | 19.2.18, version ID `KDnFUmMm` | Modrinth Maven, opt-in runtime |
| GuideME | 21.1.19, version ID `hFpGwC6q` | Modrinth Maven, opt-in runtime |
| CEconomy | 1.0.4 (CurseForge release) | Versioned `libs/vendor` integration binary |
| CPlots | 1.0.2 (CurseForge release) | Versioned `libs/vendor` binary; protected vending verification |
| CalemiCrime | 2.0.58 | Local-only `libs/vendor/calemicrime-*.jar`, not in the repository; party verification only |

Gradle enforces the SHA-256 checksums in `gradle/verification-metadata.xml`, including build plugins, metadata, mod artifacts and the platform-native libraries. The wrapper separately pins the Gradle distribution checksum. `verifyVendoredDependencies` checks all versioned integration binaries against `libs/vendor/checksums.sha256` before compiling or preparing runs. No third-party JAR is embedded in the release.

For an intentional dependency update, change the pin, regenerate checksums, review their changes against the publisher's release, and rerun the build and gameplay matrix:

```powershell
./gradlew.bat build compileGametestJava compileQuestVerificationJava resolveVerificationArtifacts --write-verification-metadata sha256
```

The maintenance-only `resolveVerificationArtifacts` task includes optional mods and Linux/macOS natives so checksums can be maintained on Windows. Normal builds and CI enforce existing checksums; they do not regenerate them. Local pack overrides are for manual integration work and are outside the pinned CI dependency set.

## Gameplay matrix

```powershell
./gradlew.bat runGameTestServer -PciChecks -PwithoutMekanism -PwithoutJei
./gradlew.bat runGameTestServer -PciChecks -PwithAe2 -PwithoutJei
./gradlew.bat runGameTestServer -PciChecks -PquestChecks -PwithoutMekanism -PwithoutJei
./gradlew.bat runGameTestServer -PciChecks -PquestPartyChecks -PwithoutMekanism -PwithoutJei
./gradlew.bat runGameTestServer -PciChecks -PcaveMineChecks -PwithoutMekanism -PwithoutJei
./gradlew.bat runGameTestServer -PciChecks -PnpcFacingChecks -PwithoutMekanism -PwithoutJei
```

`-PciChecks` selects separate worlds under `build/ci-gametest/{baseline,ae2,quests,party,cavemine,npc,vending,dupes}` (plus `nifty` and `migration` when selected). Suite isolation is applied after all optional run configuration. These do not open normal development worlds. To start all CI suites with fresh worlds, run `clean` first. Ordinary `build` performs compilation/packaging verification; gameplay suites are separate commands, explicitly required by the CI workflow.

The baseline content suite excludes AE2, Mekanism and JEI. The AE2 suite adds pinned AE2, GuideME and Mekanism, covering the Certus regression with and without AE2. Quest tests include a portable legacy migration fixture. A separate party suite loads actual CalemiCrime and verifies individual/shared progression, transactions, rewards and persistence. The full original-pack migration remains an explicit local integration check. Missing optional integrations are JUnit skips rather than passes. See [migration and party verification](QUEST-VERIFICATION.md) for coverage, commands and report requirements. Cave-mine tests cover the built-in planner and behavior; the installed-pack ore inventory case needs the additional pack dependencies.

`.github/workflows/build.yml` runs on pushes, pull requests and manual dispatch, with read-only repository permissions, immutable action commits and bounded job runtimes. Gameplay failures propagate through `tee` via `pipefail`. Logs/reports are uploaded even after failure. A separate build job compares two cleanly compiled release JARs byte for byte, with build-cache reuse disabled for the second build. Archive entries have stable ordering and timestamps.

The quest jobs require the structure-filter regression to execute. Cave-mine CI requires durable break replay, checksum/truncation/write-failure protection and snapshot-rewrite avoidance checks. NPC CI exercises all eight directions, native ticks, unlock, reload and dialogue.

The hosted `quest-client` job runs the native client under Xvfb with software OpenGL. It verifies quest synchronization/UI, ghost rendering and actual structure-click cancellation for building items, empty hands and enabled/disabled filters. `runClient -PquestClientSmoke` removes the old `client-smoke-passed.txt` marker and requires a fresh one, so an early client exit cannot reuse stale success evidence. Run it locally with `./gradlew.bat runClient -PquestClientSmoke -PwithoutMekanism -PwithoutJei --no-configuration-cache`.

## Offline optional integration matrix

On the prepared Windows PC, run `.\test-offline.bat` from the project folder. This runs vending/trash, duplication and duplication restart verification with the local cache, checks required tests, and saves readable results/logs under `build/offline-ci`. It needs no GitHub connection, WSL or background service. See [Local offline tests](LOCAL-OFFLINE-TESTS.md).

The following commands and optional GitHub runner instructions are for reproducing that setup elsewhere.

Vending/trash and duplication use the exact public binaries listed in `config/integration-tests.json`. Their filename and SHA-256 pins are checked locally by `tools/prepare_integration_mods.py`. This helper never looks up or downloads dependencies, never edits the source directory, and refuses unexpected JARs in its destination. Keep the listed versions in a separate dependency folder.

```powershell
python tools/prepare_integration_mods.py vending C:/path/to/dependencies build/integration-mods/vending
python tools/prepare_integration_mods.py dupes C:/path/to/dependencies build/integration-mods/dupes
./gradlew.bat runGameTestServer -PciChecks -PvendingChecks -PvendingPlotChecks -PpackModsDir=build/integration-mods/vending -PwithoutMekanism -PwithoutJei --offline --no-configuration-cache
./gradlew.bat runGameTestServer -PciChecks -PdupeChecks -PdupeModsDir=build/integration-mods/dupes -PwithoutJei --offline --no-configuration-cache
./gradlew.bat runServer -PciChecks -PdupeChecks -PdupeReload -PdupeModsDir=build/integration-mods/dupes -PwithoutJei --offline --no-configuration-cache
```

The last command reopens only the duplication test world, compares native evidence stacks against the saved counts/components, and exits. Cache Gradle's existing pinned dependencies before using `--offline`.

To run this matrix in GitHub Actions, prepare a Linux x64 self-hosted runner with label `crimeadditions-integration`, Java 21, Python 3.10+, a prewarmed Gradle user home, and the listed dependency files. Set repository variable `CRIME_INTEGRATION_MODS` to their absolute folder on that runner. Manually dispatch **Build and gameplay tests** with **offline_integrations** enabled. The job verifies/stages pins, runs both suites, requires named test cases, performs duplication restart verification and uploads diagnostics. It is opt-in and does not run pull-request code on the private runner. Hosted push/PR jobs continue to cover baseline, AE2, quests, party, cave mine and NPC facing.

Local tooling checks: `python tools/test_gametest_report.py` and `python tools/test_prepare_integration_mods.py`.

## Optional local integrations and release publication

`-PwithEmi` enables pinned EMI, `-PwithoutJei` excludes JEI, and `-PwithoutMekanism` excludes Mekanism from development runs. `-PwithAe2` enables pinned AE2 and GuideME without reading a modpack folder.

For pack-specific vending/cave checks, pass both the suite flag and `-PpackModsDir=<mods directory>`. `-PcompatModsDir=<mods directory>` and `-PcityCompatModsDir=<mods directory>` remain explicit opt-in overrides for the existing manual integration checks. Avoid supplying duplicate versions of a pinned mod through those directories. The former implicit `questModsDir`/installed CurseForge dependency source is removed.

Publication is a separate operation:

```powershell
./gradlew.bat publishLatestJar '-PworkspaceReleaseDir=C:/path/to/LATEST BUILT JARS'
```

`copyLatestBuild` is an alias for this task. It validates packaging, copies the release atomically and removes older JARs for this mod only. CI never invokes publication. The implementation is checked in at `gradle/workspace-release.gradle`.

## Optional Macaw garage regression suite

Use `runGameTestServer -PgarageChecks -PgarageModJar=<absolute Macaw Doors 1.1.5 JAR> -PwithoutMekanism -PwithoutJei`. The integration binary is checked against its pinned SHA-256. Tests run only in isolated `build/ci-gametest/garage`; add `-PgarageControl` for the single original-code overflow control in `build/ci-gametest/garage-control`. Tests and their fixture/configuration are excluded from release JARs. See [garage fix verification](GARAGE-DOOR-FIX.md).
