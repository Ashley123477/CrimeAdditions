# Feature retention matrix

The behavioural inventory is `../reports/QUESTS-ADDITIONS-FULL-FEATURE-AUDIT.md`, from the installed 1.18.2-1.4.2 artifact, not the mod page. Every audited feature has a native equivalent or independent implementation in this addon.

| Feature | Implementation | Verification |
|---|---|---|
| Break/place | Exact block or tag, long counts, replaced block, held item/filter; cancelled events/fake players excluded | Block matching/count/replacement and held-filter tests |
| Successful use | Block-item, block-only, item-use and NeoForge item-use-first paths; successful main-hand results only | Real lever, PASS click and item placement tests |
| Advanced kills | Entity/tag/name/NBT, positional list prefix and held-item filter; kill credit | Real deaths, wrong entity and wrong held-item tests |
| Entity interaction | Entity ID, subset NBT, held filter, counts | Entity/type/NBT matching tests |
| Player NBT / world days | Automatic native FTB submission at 60 / 20 ticks; unordered subset / world day index | Player Health and world-day checks |
| Timer | Deadline in native progress; game/system/auto clocks; 10-tick submission, tooltip | Deadline persistence, completion and reset tests |
| Structure | Server template transfer/cache; original centring and rotations; locks, layer/held validation, custom images, state/air checking; fluids and BE preview | Four rotations, air requirements, malformed templates, request/lock/current-template tests; client rendering smoke |
| Repeat all/random | Every entry / guaranteed zero-weight entries plus one positive-weight choice, then parent reset | Selection distributions, real item payout and repeated claims |
| Repeat choice | Native FTB selection packet; claim-time parent reset | Real choice packet payout, replay rejection, second completion |
| Secret quests / repeatability | Native FTB invisible/can_repeat with legacy input aliases | Save/network aliases and completion tests |
| Secret tasks | Extended task save/network/editor; normal players hide until complete; editors see all; sequential gating retained | All task round-trips and client panel assertion |
| Minimum completed tasks | Arbitrary N, dependency-gated completion and top-N progress | Two-of-three completion and save test |
| Incompatibility | Referenced completed object blocks starts and yields zero displayed progress; colour stripe | Dependency/progress/network tests; client mixin loads |
| Loot-crate block/item/BE | Legacy IDs, component converter, facing/waterlogging, saved type, updates, tint/glow/name/variants; valid-only consumption | BE/component round-trip; guaranteed plus four rolls; invalid crate remains |
| Cursor zoom | Config defaults false; enabled zoom preserves cursor anchor | Actual client QuestScreen zoom anchor assertion, disabled path invoked |
| Editing and synchronization | Every custom task exposes its settings; native reward table editors; appended native codecs | Eleven task save/network tests and structure editor controls smoke |
| Economy buy/sell | Native item-task matching, exact transaction quantities, prerequisites/sequences/clamping; no inventory completion | Real CEconomy trading posts, balances, failed transaction, no double count, party independence |

No obsolete feature was omitted simply because the current questbook does not use it. The implementation preserves legacy identifiers as file compatibility contracts; the installed mod ID and artifact name are CrimeAdditions. Original screenshots/texture artwork from Quests Additions are not redistributed; custom pictures remain a resource-pack feature.

Structure validation in 1.0.39 follows `checkItem`: disabling it ignores an existing item filter; enabling it requires a nonempty matching filter. With `rightclick` enabled and `checkItem` disabled, use an empty hand to validate a locked guide. Held building blocks continue through normal placement. An enabled item filter uses that matching item for validation. Clicking the quest task remains available, with server-side item validation when applicable. Server packet regressions and the client smoke check cover these paths. Structure preview block maps are cached for the current template, location and rotation, avoiding rebuilding the entire map every frame.
