# Fast flight movement (1.0.22)

Operators (at any op level) and creative players automatically bypass Minecraft's player "moved too quickly" and "moved wrongly" checks. This prevents these checks from teleporting trusted players back during fast flight, including flight speed 10.

Other players can receive the Boolean permission `crimeadditions.movement.bypass` through a permission mod implementing NeoForge's permission API. The node defaults to false. Operators and creative players remain exempt regardless of the node's value. For LuckPerms with its NeoForge permission handler active, grant it using the [LuckPerms permission command](https://luckperms.net/wiki/Usage):

```text
/lp user <player> permission set crimeadditions.movement.bypass true
```

Without a permission mod, the automatic operator/creative exemptions still work. Survival/adventure players without the node retain vanilla movement checks. The change does not grant flight, change flight speed, affect vehicle movement, disable collision checks, or bypass invalid-packet and teleport-confirmation handling. Collision corrections or another mod's movement checks can still cause rubber banding.

Install the updated CrimeAdditions jar on the server and restart it. No extra client movement feature or configuration is required.

## Verification

The release build and packaging checks passed. All 62 required game tests passed with optional JEI and Mekanism disabled. `MovementPacketTests` sends actual movement packets through the transformed server listener and checks 12 scenarios: survival/adventure rejection, creative and level-1 operator fast movement, movement discrepancies, permission grants through a substituted NeoForge handler, and collision rejection for each exemption route. A live speed-10 flight session on the production modpack has not been tested.
