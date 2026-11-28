# Permanent compatibility ownership — 5 October 2026

CrimeAdditions 1.0.7 owns the vanilla and Amendments hanging-sign complete-text renderer hooks. They have no BlockMigrator class dependencies and remain available after BlockMigrator is removed. Amendments support is optional and client-only. Install CrimeAdditions on clients as well as the server.

The legacy calemicrime:rent_acceptor update-tag/packet shim is also in CrimeAdditions, guarded by the actual registry ID. It is inert if that legacy type is removed. CPlots provides native synchronization and does not need this shim. The city generation limit was already permanently owned by CrimeAdditions.

BlockMigrator 1.0.31 removes all three permanent hooks to avoid duplicate rendering, pose transformations or packet interception when both mods are present. Install CrimeAdditions 1.0.7 and BlockMigrator 1.0.31 together. Earlier BlockMigrator versions contain the same runtime fixes and must not be retained alongside the new CrimeAdditions JAR.

CrimeAdditions build passed. An isolated dedicated-server smoke launch on NeoForge 21.1.252 reached ready state, saved and shut down without BlockMigrator in its mod list. This verifies independent server startup, not the client renderers or a complete migrated city. The full installed pack and an in-game visual/removal check remain to be performed.

Plot templates are finalized on disk using BlockMigrator's preview/apply command before its removal. Converters for old chunks, entities, inventories and Create structures remain temporary: load all required data, save it, inspect for unresolved content and test removal on a copy. CrimeAdditions does not carry the migration engine or automatically decode unmigrated legacy IDs.

The original 1.18.2 world and installed packs were not changed. Existing CrimeAdditions source changes were preserved; modified properties/mixin configuration were backed up under build/compat-handoff-backup-*.
