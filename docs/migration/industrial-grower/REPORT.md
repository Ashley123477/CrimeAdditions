# Old Insolator investigation and future migration schema

Read-only target: `C:\Users\Ashley\Desktop\Modding\C&KOrganizedCrime Workspace\Server Files 1.18.2\world`.

## Findings

The scan read all 123 terrain region files across the supplied world's dimensions: **64,717 chunks, zero `thermal:machine_insolator` palette blocks, zero matching block entities, zero scan errors**. Non-terrain entity/POI regions were not treated as placed blocks. The sibling `OrganizedCrime` directory contains NPC data, not another terrain world. Consequently there are no found instances with inventory, augments, energy, fluids, configuration or processing state to list. These are findings about this supplied snapshot, not a claim about other backups or the live server.

`old-insolators.json` records the result; `read-only-region-manifest.json` records SHA-256 hashes/sizes of every terrain region read. `tools/audit_insolators.py` opens all source files read-only. It supports old gzip/zlib/uncompressed chunks and external oversized chunks, and records unsupported/corrupt data as errors. No world or BlockMigrator writes were performed.

Available jars inspected without extracting textures:

- Thermal Expansion 1.18.2-9.2.2.24, `MachineInsolatorTile`.
- Thermal Foundation 1.18.2-9.2.2.58, `MachineBlockEntity`, `AugmentableBlockEntity`, `Reconfigurable4WayBlockEntity`.
- CoFH Core 1.18.2-9.2.3.47, inventory/tank/energy and redstone/side control serialization.

The supplied `world/serverconfig/thermal-server.toml` sets Insolator base power to **20 RF/t**. The old constructor creates a 4,000 mB water tank before augment modifiers. The jar's wheat recipe uses wheat seeds, yield chance values 2.0 wheat / 1.1 seeds and water modifier 0.5; these old expected-yield conventions are not the new recipe probability format. The old KubeJS supplies the expensive 5×5 machine recipe and 2 apatite dust + sand + charcoal → 8 Phyto-Gro.

## Jar-derived old fields (not observed placed-instance NBT)

| Old field/layout | Meaning | Future translation |
|---|---|---|
| Block state / `Facing` | Horizontal machine orientation | New block `facing`; force `lit=false` initially |
| `ItemInv` list, `Slot` byte | Slots 0 plant, 1 catalyst, 2–5 outputs, 6 charge item; augments are tracked separately/by base storage rules | Map 0→0, 1→1, outputs 2–5→3–6; leave new substrate slot 2 empty. Export unsupported charge items separately |
| `Augments` | Upgrade item list/base-class augment data | Preserve raw data in migration audit/escrow; no automatic recreation or equivalent upgrade slots |
| `Energy` integer | Stored RF | New integer `Energy`, clamp at 1,000,000 with explicit overflow handling/reporting |
| `TankInv` list with `Tank` index | Forge fluid stack NBT, water tank 0 | Convert 1.18 fluid NBT into 1.21.1 `Water.Fluid` format; retain only water, clamp at 16,000 mB with recorded overflow |
| `RSControl` compound | `RSMode`, `RSThreshold`, `RSPower` bytes | Translate semantic ignored/low/high modes to new 0/2/1; do not copy raw enum ordinals. Advanced threshold semantics need explicit review |
| `Sides` byte array | Six old side modes; serialization order below, above, front, opposite, right, left relative to facing | Decode old enum and write named new side modes. New front is always disabled; report displaced connections rather than silently treating raw bytes as new modes |
| `TrackIn`, `TrackOut` | Old automatic transfer tracking/configuration | Audit; new machine exposes pull-based ports and has no automatic push toggle |
| `Active`, `ActivePrev`, `Proc`, `ProcMax`, `ProcTick` | Old running/process fields | Do not copy directly: old work/energy units and consumption timing differ from new paid-job ticks |
| Security/filter/other base data | Ownership, access and filtering if present | Preserve/report separately; no equivalent access-control implementation in this feature |

Item IDs and NBT must be explicitly migrated to 1.21.1 item components; copying an old stack compound is not safe. Unknown/removed items, catalyst variants and augments should go to an audit/escrow plan rather than being deleted. Since no instance exists in this snapshot, no concrete per-machine losses or mappings were exercised.

## New schema v1

Block ID and entity ID: `crimeadditions:industrial_grower`.

- `SchemaVersion`: integer 1.
- `Inventory`: NeoForge ItemStackHandler `{Size:7, Items:[...]}`, modern item stacks with `Slot`.
- `Energy`: integer FE, 0–1,000,000.
- `Water`: FluidTank compound containing modern `Fluid`, water only, up to 16,000 mB.
- `Sides`: named strings `FRONT`, `BACK`, `LEFT`, `RIGHT`, `TOP`, `BOTTOM` with values `DISABLED`, `INPUT`, `OUTPUT`, `BOTH`; front remains disabled even if edited in NBT.
- `RedstoneMode`: 0 ignored, 1 high signal required, 2 stop on signal.
- `Progress`, `Duration`: tick counters for a paid job.
- `JobRecipe`: recipe ID for diagnostics; active job completion uses the snapshot, not a new lookup.
- `PendingOutputs`: modern ItemStack list, rolled once and already paid for.

Safe initial migration should preserve mapped inventory, water, bounded energy and compatible side/redstone settings but initialize `Duration=0`, `Progress=0`, `PendingOutputs=[]` unless a separately reviewed conversion proves old work has already paid equivalent costs. Never fabricate paid outputs merely from a nonzero old progress number. Breaking the new machine cancels unpaid completion and drops only normal inventory.

Future expected mappings: `thermal:apatite_ore` → `crimeadditions:apatite_ore`; `thermal:deepslate_apatite_ore` → `crimeadditions:deepslate_apatite_ore`; `thermal:machine_insolator` → `crimeadditions:industrial_grower`. BlockMigrator remains outside this project/task.
