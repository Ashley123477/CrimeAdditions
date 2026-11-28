# Certus optional-AE2 loot regression

Verified 17 October 2026 with Java 21.0.12, Minecraft 1.21.1 and NeoForge 21.1.262.

Both Certus ore tables previously decoded unconditional AE2 item references, rejecting the entire table when AE2 was absent. Silk Touch therefore also stopped dropping the ore. Each table now has an unconditional Silk Touch pool and two AE2-conditioned material pools. The existing 1.0.23 dust quantities, crystal chances, Fortune bonuses and explosion decay are preserved.

The resource generator and packaged-content audit now use the same three-pool layout. The mining GameTest covers both stone and deepslate ores, exact Silk Touch recovery, normal mining and Fortune I–III, absence of substitute materials without AE2, bounded dust/crystal quantities with AE2, both outcomes of the crystal chance, and Silk Touch taking precedence over Fortune. Material rolls use 512 fixed seeds per ore and Fortune level, independent of world RNG and test order. Existing tool-tier and XP checks remain.

## Results

| Check | Result | Evidence |
| --- | --- | --- |
| Compilation, assembly and packaging checks | Passed | `build/certus-fix-build.log` |
| Full default GameTest suite without AE2 | All 62 required tests passed | `build/certus-without-ae2-tests.log` |
| Same suite with AE2 19.2.18 and GuideME 21.1.19 | All 62 required tests passed | `build/certus-with-ae2-tests.log` |
| Loot decoding in both runs | No loot parsing errors | Same logs |
| Generator comparison | Both generated Certus tables match checked-in tables, allowing omitted zero bonus rolls | Certus-only generator execution with a comparison callback; other resources were not regenerated |
| Packaged Certus audit | Both fixed tables match source byte for byte; both material pools are AE2-conditioned | Certus assertions from `tools/check_permanent_content.py` executed against the built JAR |

Both runtimes used Mekanism 10.7.19.85 and the existing required quest/economy dependencies. The AE2 run used project-local copies of AE2, GuideME and Mekanism in `build/certus-ae2-mods`; it did not load the entire server modpack. The reused compatibility test world logged unrelated historical Immersive Engineering attachment warnings. No Certus test was skipped.

## Reproduction

The Windows wrapper's ampersand-path issue is avoided by invoking the wrapper main class directly. These commands reuse the existing Minecraft artifacts:

```powershell
$env:GRADLE_USER_HOME = Join-Path (Get-Location) '.gradle-user'
java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain check assemble compileGametestJava --offline --no-daemon -x createMinecraftArtifacts
java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain runGameTestServer -PpermanentContentChecks --offline --no-daemon -x createMinecraftArtifacts
$certusModsDir = Join-Path (Get-Location) 'build/certus-ae2-mods'
java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain runGameTestServer -PpermanentContentChecks "-PcompatModsDir=$certusModsDir" --offline --no-daemon -x createMinecraftArtifacts
```

Populate `build/certus-ae2-mods` with `appliedenergistics2-19.2.18.jar`, `guideme-21.1.19.jar` and `Mekanism-1.21.1-10.7.19.85.jar` before the AE2 run. Baseline and AE2 tests use separate project test worlds, selected by the existing `permanentContentChecks` configuration.

Verified artifact: `build/certus-fix/crimeadditions-1.0.29.jar`, copied from the build's configured staging output for a stable project-local result. SHA-256: `39a14139ebce7cf6b20442235e5336fab4d28903bc6a418276d1c07c2b6f917d`. The version is unchanged. The release publication task was not invoked.
