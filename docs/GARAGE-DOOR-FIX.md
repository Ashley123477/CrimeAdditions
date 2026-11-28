# Macaw garage-door crash fix — CrimeAdditions 1.0.42

The 23 October 2026 22:49:47 server crash contains a StackOverflowError and 1,008 repeated calls to Macaw's Doors 1.1.5 `GarageDoor.toggleDoor` at line 117. A compatibility patch now replaces that recursive traversal. Macaw's own JAR is not modified.

## Implementation

- Process connected door columns with a queue instead of recursive calls. Normalize clicked middle segments to their column head and visit each head at most once per requested open/closed state in an operation.
- Queue reentrant requests from native neighbour notifications in the same operation. Clear the operation context in a `finally` block.
- Stop vertical scans at the world height limits. Stop traversal at unloaded chunks, and stop extension/retraction when a block write is refused or does not take effect.
- Keep native door variants, facing, middle-section construction, obstructions and item interaction entry points. Different garage-door block variants do not propagate into one another.
- Remember the changed redstone input before toggling. The original neighbour handler wrote its old block state back after toggling, restoring a stale OPEN value; the replacement preserves the new open state.
- Activate the required Mixin injections only when `mcwdoors` is installed. Production code does not link to or embed Macaw classes. Tested target: Macaw's Doors 1.1.5, Minecraft 1.21.1, NeoForge 21.1.262, Java 21.

## Native evidence

An isolated negative control disabled only the production garage Mixin and retained test-only write-refusal hooks. With two adjacent garage heads refusing updates, the original Macaw method reproduced a StackOverflowError. This is a confirmed reproducible failure mode, not proof of which external condition caused the live city's crash.

With the patch enabled, all eight native Minecraft GameTests passed, with no skips:

1. Every registered Macaw garage variant in all four directions closes, extends and opens from a middle segment.
2. A 40 × 40 network of 1,600 connected columns closes and opens without recursive overflow.
3. Refused head updates terminate without extending the protected door; another operation works after protection is removed.
4. Refused middle placement/removal terminates and preserves protected blocks.
5. Doors operate at the minimum and maximum world heights without scanning out of bounds.
6. Actual redstone rising/falling edges and manual operation while powered preserve the correct state.
7. An obstruction chest retains its inventory, and a different adjacent door variant is unchanged.
8. Thirty connected close/open cycles preserve the heads and produce no item drops.

The existing baseline suite, with Macaw absent, also passed: **64 passed, 0 failed, 1 existing optional integration skipped** (`nativepressinstallprocessreusereloadremove`, Immersive Engineering absent). This checks that the new integration remains optional.

`build compileGametestJava compileQuestVerificationJava` passed, including the existing packaging checks and the new garage packaging check. There are no JUnit sources in this project; gameplay assertions above are native GameTests. Release packaging excludes garage test classes/configuration/fixtures and Macaw classes.

The successful local commands reused the existing generated NeoForge 21.1.262 platform and asset outputs with `-x createMinecraftArtifacts -x downloadAssets`. Regenerating them encountered pre-existing JUnit BOM module verification failures in the build-tool dependency graph. Dependency verification was not disabled and its checksum metadata was not changed.

Evidence is retained beside this document: `negative-control.log`, `stock-garage-overflow.txt`, `garage-control.xml`, `patched-native.log`, `garage.xml`, `baseline-without-macaw.log`, `baseline.xml` and `release-build.log`.

## Reproduce

From the CrimeAdditions project, with the required Gradle dependencies cached:

```powershell
./gradlew.bat runGameTestServer -PgarageChecks '-PgarageModJar=C:/path/to/mcw-doors-1.1.5-mc1.21.1neoforge.jar' -PwithoutMekanism -PwithoutJei --offline --no-configuration-cache
```

Add `-PgarageControl` to run only the intentional original-code overflow reproduction. The control catches the expected error and writes `test-results/stock-garage-overflow.txt`. Never publish control/test-configured builds. The integration input is pinned by SHA-256 in the build configuration; no installed pack folder is consulted by normal builds.

## Installation and remaining manual check

Replace CrimeAdditions 1.0.41 with 1.0.42 on the server and clients, keeping Macaw's Doors installed. Restart normally, then open and close the original city garage manually, including its redstone control if present. The live server, world, and installed client mod directories were not modified or restarted during this work. The exact live garage arrangement and full-pack client interaction remain for that manual check.
