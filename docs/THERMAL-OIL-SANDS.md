# Thermal oil sands

The supplied Thermal Foundation 1.18.2-9.2.2.58 jar provides both variants:

| ID | Display name |
| --- | --- |
| `crimeadditions:oil_sand` | Bituminous Sand |
| `crimeadditions:oil_red_sand` | Bituminous Red Sand |

Both appear in the CrimeAdditions creative tab. They use vanilla Sand/Red Sand properties and falling behavior, Thermal's original falling-particle colors, shovel mining, and self-drop loot tables. Both are furnace fuels lasting 2,400 ticks (120 seconds, enough for 12 ordinary smelts). Fuel values use NeoForge's furnace fuel data map.

Original Team CoFH textures are copied byte-for-byte. Blockstates, block/item models, loot tables and English names are copied with namespace and resource-directory changes for Minecraft 1.21.1. No Thermal runtime dependency is required. No natural generation or machine recipes are added, matching this mod's controlled-mine content scope.

Reimport with PowerShell 7: `./tools/import_thermal_oil_sands.ps1`. An optional `-SourceJar` selects another copy of the source jar. Source paths and SHA-256 hashes are recorded in `art/reference/thermal-oil-sands-import.json`.

Verification: `gradlew.bat build` and `gradlew.bat runGameTestServer`. `OilSandTests` checks resource-loaded loot, shovel tags, furnace fuel values, and actual falling/landing for both variants.
