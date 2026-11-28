# FTB Quests zoom (1.0.47)

CrimeAdditions lowers the quest book's minimum zoom from 4 to 2 for FTB Quests
2101.1.36 (previously 3 in CrimeAdditions 1.0.45–1.0.46). At full zoom-out,
quest icons and spacing are half the original minimum size, fitting twice as
much of the map across the same viewport. The default zoom remains 16,
the maximum remains 28, and the normal scroll step is unchanged.

The existing client-only `QuestScreenMixin` changes just the lower-bound argument
of the native zoom clamp. Both normal and optional cursor-centred zoom use that
same limit. No FTB JAR edit, configuration change or questbook migration is needed.
Install the updated CrimeAdditions JAR on clients to get the extra zoom-out.

## Verification

The native quest client smoke checks the default, unchanged scroll step, reaching
2 from the original minimum of 4, and clamping at both 2 and 28 with cursor zoom
enabled and disabled. The existing cursor-anchor and quest UI checks also run.

```powershell
$env:JAVA_HOME = 'C:/Program Files/Eclipse Adoptium/jdk-21.0.12.8-hotspot'
$env:GRADLE_USER_HOME = Join-Path (Get-Location) '.gradle-user'
./gradlew.bat runClient -PquestClientSmoke -PwithoutMekanism -PwithoutJei --offline --no-configuration-cache
./gradlew.bat build compileQuestVerificationJava --offline --no-configuration-cache
```

Verification logs: `build/quest-zoom-client.log` and `build/quest-zoom-build.log`.

Verified on 27 October 2026: native client smoke passed with minimum 2,
default 16, maximum 28 and step 4 in both zoom modes. Existing cursor
anchoring and quest menu checks also passed.
