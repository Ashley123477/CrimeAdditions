# Portable build and CI validation

Verified 17 October 2026 on Windows, Temurin 21.0.12+8, Gradle 9.2.1, Minecraft 1.21.1 and NeoForge 21.1.262.

## Changes

- Replaced implicit local JAR/modpack lookups with fixed public Maven artifacts. Their checksums and metadata are enforced by `gradle/verification-metadata.xml`; optional AE2/GuideME can be selected with `-PwithAe2`.
- Versioned the exact CEconomy 1.0.14 integration binary in `libs/vendor` and added a SHA-256 verification task. Public binaries were also compared locally against the previously tested CustomNPCs/Mekanism/JEI/EMI files; they match.
- Moved workspace publication logic into this repository. Standard builds produce `build/libs` output; shared-directory publication now requires an explicit task and destination property.
- Pinned the Gradle distribution checksum, fixed Windows batch assignments for ampersand paths, and excluded generated cache directories/empty archive directories. Archive ordering and timestamps are deterministic.
- Added four CI gameplay jobs, an independent build/reproducibility job, pinned action commits/JDK, read-only permissions, timeouts and failure-log uploads. CI worlds are isolated under `build/ci-gametest`.

## Executed checks

A fresh project copy was assembled under `build/portable-checkout` using only repository inputs: root Gradle files/wrappers, `src`, `gradle`, `.github` and `libs/vendor`. It had no `libs/dev`, installed-pack references or sibling `build-tools`. Builds used the shared Gradle dependency cache, with offline mode and build-cache reuse disabled; project classes and resources were compiled from scratch. The full Minecraft artifact task ran and reused its verified transformation cache. No `-x createMinecraftArtifacts` shortcut was used.

| Check | Result | Log |
| --- | --- | --- |
| Full root build, including Minecraft artifacts and verification compilation | Passed | `build/portable-full-build.log` |
| Fresh relocated build and both verification compilations | Passed | `build/portable-checkout-build.log` |
| Baseline GameTests, without AE2/Mekanism/JEI | 62 required tests passed | `build/portable-baseline-tests.log` |
| AE2 GameTests, with AE2/GuideME/Mekanism and without JEI | 62 required tests passed | `build/portable-ae2-tests.log` |
| Quest GameTests | 24 reported passes | `build/portable-quests-tests.log` |
| Cave-mine GameTests | 4 reported passes | `build/portable-cavemine-tests.log` |
| Clean rebuild with build-cache reuse disabled | Passed; exact JAR byte equality | `build/portable-clean-rebuild.log` |
| Deliberately incorrect CEconomy checksum, isolated copy only | Rejected with the expected checksum error; file restored | `build/vendor-checksum-negative.log` |
| Deliberately incorrect Maven artifact checksum, isolated copy only | Rejected by strict Gradle dependency verification; file restored | `build/maven-checksum-negative.log` |
| Explicit publication/alias, isolated checkout-local destination | Passed | `build/portable-publish-smoke.log` |
| Workflow YAML and invariants | Parsed; four variants, SHA-pinned actions, permissions, timeouts and pipefail checked | Local Python/PyYAML validation |

The first archive comparison exposed an empty `.cache/` directory from the existing source tree. It was excluded, after which the original checkout, relocated checkout and clean rebuild produced identical JAR bytes. Verified final SHA-256 for `build/libs/crimeadditions-1.0.29.jar`: `5fcde303a3cac86d70e89ca84958949748f2dd5bbd91e0da286f168eff423e82`.

No loot parsing errors occurred in any of the four gameplay runs. The release contains the fixed Certus loot tables and excludes third-party JARs and generator-cache directories.

## Scope

The quest runner still reports two fixture-dependent early exits as successes: original-pack migration and CalemiCrime party isolation. The cave runner's installed-pack ore inventory case likewise needs external pack mods. These integrations are not certified by the portable CI matrix; see `docs/BUILDING.md`.

GitHub-hosted jobs have not been dispatched from this checkout. The four workflow-equivalent configurations passed locally; Ubuntu execution remains for the next push/manual workflow run. The local Docker Linux engine was unavailable. Checksums include the Linux/macOS natives required for cross-platform dependency resolution, but that is not a substitute for running the hosted jobs. No live server files or shared published release were changed by this validation.
