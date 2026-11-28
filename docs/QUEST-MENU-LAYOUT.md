# FTB Quests menu layout (1.0.43)

Long quest, task and reward titles could make the right-click context menu wider
than the screen. FTB Library sizes each menu column from its longest row, and
FTB Quests puts the entire object title in the first row. A command reward such
as the Tanium Tier2 message therefore pushed the menu and its actions off-screen.

CrimeAdditions now limits the total menu width to the available quest screen
width, with a 20-pixel allowance. Existing columns share that width. Labels that
cannot fit show an ellipsis; hovering them reveals the complete original text.
Titles, commands, quest definitions, callbacks and saved progress are unchanged.
Short menus keep their original sizes. The patch also applies to nested menus
opened from FTB Quests screens and leaves other mods' context menus alone.

This is a client UI patch, shipped in the normal CrimeAdditions JAR. Update
CrimeAdditions on clients; use the matching release on the server as usual.
No FTB JAR replacement or questbook conversion is needed.

## Verification

The isolated native client smoke uses the actual command reward text from the
reported screenshot, checks full-title tooltips, creates a 24-action menu with
at least three columns, presses each row through its native mouse hit box,
opens a submenu and checks that short menus stay compact. It repeats the checks
at GUI scales 1–4 with a 1280×960 client window. Existing quest sync, cursor zoom,
secret tasks and structure-guide checks remain in the same smoke suite.

```powershell
$env:JAVA_HOME = 'C:/Program Files/Eclipse Adoptium/jdk-21.0.12.8-hotspot'
$env:GRADLE_USER_HOME = Join-Path (Get-Location) '.gradle-user'
./gradlew.bat runClient -PquestClientSmoke -PwithoutMekanism -PwithoutJei --offline --no-configuration-cache
./gradlew.bat build compileQuestVerificationJava --offline --no-configuration-cache
```

The run requires a fresh `client-smoke-passed.txt` marker. The rendered example
is `run-quest-client/screenshots/crimequestaddons-smoke.png`. Test-only sources
are excluded from the release JAR. The patch is verified with the portable pins:
FTB Quests 2101.1.36 and FTB Library 2101.1.37.

Verified on 24 October 2026: native client smoke and release build passed.
The command reward menu measured 623 pixels at a 1280×960 GUI, 620 at 640×480,
407 at 427×320, and 300 at 320×240. All 24 action hit boxes worked at each scale;
full-title tooltips, nested menus and compact short menus passed as well.
Logs: `build/quest-menu-client.log` and `build/quest-menu-build.log`.
