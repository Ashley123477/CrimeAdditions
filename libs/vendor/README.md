# Pinned integration binaries

`ceconomy-1.0.4.jar` and `cplots-1.0.2.jar` are the CurseForge releases of CEconomy and CPlots. CrimeAdditions compiles against them, and development and CI use them for real economy and protected-area checks. Neither mod has a public Maven release, so the jars are versioned with the sources.

`checksums.sha256` pins both binaries. Gradle's `verifyVendoredDependencies` task verifies them before compilation or development runs. They are `compileOnly` plus `localRuntime`: they are never embedded in the CrimeAdditions JAR or published as a Maven dependency. Players install CEconomy (required) and CPlots (optional) separately, as declared in the mod metadata.

The CalemiCrime binary used by `-PquestPartyChecks` and `-PquestMigrationChecks` is not part of the repository. Place it here locally as named in `build.gradle` to run those checks.

When updating a dependency, replace the binary, update its checksum, the filename in `build.gradle` and the version range in `neoforge.mods.toml`, then run the content and quest suites.
