# Cosmetic armour in PvP zones (1.0.46)

With CPlots 1.0.12+ and Cosmetic Armor Reworked installed, players automatically show their real equipped armour while their effective CPlots PvP rule is ALLOW. Cosmetics return when they leave. This applies to all PvP regions, including global regions, and follows region priorities, safe-area PREVENT rules and tenant overrides.

The server updates visibility each player tick, including after teleporting and when region rules change while a player stands still. Visibility uses ordinary synchronized player entity data, so both existing observers and players who begin tracking someone inside a PvP area receive it. First-person and third-person cosmetic rendering both respect the flag. Cosmetic items, real equipment and each player's cosmetic/skin-slot preferences are preserved.

Install the updated CrimeAdditions JAR on the server and every client. CPlots and Cosmetic Armor Reworked remain optional; the integration activates only when both are installed. There is no configuration switch.

## Verification

Offline dedicated-server regression checks use the actual pinned CPlots and Cosmetic Armor Reworked JARs in an isolated test world:

```powershell
.\gradlew.bat --offline --gradle-user-home .gradle-user runGameTestServer -PcosmeticPvpChecks -PwithoutMekanism -PwithoutJei
```

Three tests cover zone entry/exit, teleporting, stationary rule edits, deleted regions, global PvP, safe-area priority/ties, initial observer synchronization, subsequent updates, and equipment/preference preservation. Results: `build/ci-gametest/cosmetics/test-results/gametest.xml`.

The isolated client startup check verifies that the player-state and cosmetic rendering mixins apply, then closes automatically:

```powershell
.\gradlew.bat --offline --gradle-user-home .gradle-user runClient -PcosmeticPvpChecks -PwithoutMekanism -PwithoutJei
```

Its result is `build/cosmetic-client-check/cosmetic-client-check.txt`. This is a hook-loading check; it does not perform a visual multiplayer test. Verification classes and test structures are excluded from the release JAR.
