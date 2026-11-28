# Nifty vending machines (1.0.25)

With NiftyBlocks 1.35.6+ and CEconomy 1.0.14+ installed, all four existing Nifty vending-machine IDs become multi-product trading machines. Original block IDs, items, models and recipes remain in use. The cabinet GUI uses Nifty's original metal texture and follows its black glass, cyan surround and retrieval hatch.

| Selection | Default item | Initial price |
| --- | --- | --- |
| A1 | `create_confectionery:full_chocolate_bar` | 30 RC |
| A2 | `nifty:cherry_bottle_full` | 7 RC |
| A3 | `create:bar_of_chocolate` | 5 RC |
| B1 | `nifty:cola_bottle_full` | 7 RC |
| B2 | `create_confectionery:full_black_chocolate_bar` | 32 RC |

Prices come from the existing local CEconomy trade-sheet entries. Set initial prices in `crimeadditions-vending-server.toml`. Each machine saves its prices independently. A1 retains the original CEconomy configurable trade, amount and catalog pricing; the other four selections vend one item per unit and have separate fixed prices.

Right-click either half, with an empty hand or a held item. Select a product code, choose the quantity with **+ / -** (or scroll over the quantity), then press **Dispense**. The glass shows each item's stock count, or infinity in admin mode. Products go into the player's inventory after CEconomy approves payment.

Authorized owners use **Prices** to change A2/A3/B1/B2 prices. **...** opens CEconomy's original stock and settings screen, including A1's price, amount and item, shared 27-slot stock, ownership, connected bank and admin mode. Restock each desired product in this shared inventory. Machines configured as buyers or matching sales retain CEconomy's native bulk screen for those flows.

Creative placement, including crouching placement, creates an active admin seller. New placements by non-Creative players or other entities are inert and remain inert after saving and loading. Existing machines without placement provenance remain active admin sellers. Saved prices, products, stock and ownership are preserved; active machines use infinite stock and never credit a connected bank.

Purchases run through CEconomy's original TradeHelper: wallet detection (including its Curios support), balance/capacity checks, stock limits, bank accounting, ownership/plot checks, component matching and trade events remain authoritative. Missing-wallet and transaction errors appear in the vending GUI. The selection packet resolves the server-owned open CEconomy menu and validates the current machine, position, distance, permissions, selection, quantity and arithmetic. Additional products use transaction-local views of the shared inventory/security; selecting a product never changes the real machine's primary trade or another customer's selection. Only A1 is advertised by CEconomy's single-offer trade directory.

An invisible `crimeadditions:vending_machine_upper` supplies the upper hitbox. It forwards use and break authorization to the base; only the base stores stock/settings. Breaking either half removes the cabinet and drops stock once. The upper break also fires the base's break event, allowing other protection mods to veto it. Both halves resist explosions like CEconomy posts. New placement requires two blocks of space. Loaded legacy chunks are scanned only in sections containing vending states; no neighboring chunks are loaded. Solid blocks above legacy machines are preserved; clear the obstruction for the upper hitbox to appear.

The wallet trading integration requires CEconomy and Nifty. The original emerald exchange is always disabled when Nifty is installed, including when CEconomy is absent. Without CEconomy, machine interactions are rejected rather than reverting to emerald purchases. Dependency jars are not bundled into CrimeAdditions.

## Verification

`runGameTestServer -PvendingChecks -PpackModsDir=<mods directory>` loads the explicitly supplied integration mods and runs the focused vending suite. Tests cover all four Nifty variants, both halves, cancellation of emerald exchanges, wallet/bank accounting, atomic failures, persistence, upper break security, stock drops, mixed-product customers, invalid purchases, menu/distance/permission checks and owner price updates.

An earlier broader run passed 64/65 tests; the existing unrelated `certusMining` Silk Touch assertion failed. That failure was not changed by this work.

`runClient -PvendingChecks -PpackModsDir=<mods directory> -PvendingVisualSmoke=true` renders the actual GUI in the isolated `run-visual` client and checks moved inventory hitboxes, absence of old ghost hitboxes, resize stability and CEconomy error routing. Screenshots are saved under `run-visual/screenshots/vending-*.png`.

`runGameTestServer -PniftyOnlyChecks -PpackModsDir=<mods directory>` selects the Nifty emerald-exchange regression. Main-hand, off-hand and default interactions must leave emeralds untouched and dispense no free items. The same regression also runs with `-PvendingChecks`. Since the quest integration, CEconomy is a required runtime dependency; this command no longer represents an economy-free runtime.

## Dispense sound (1.0.27)

A successful purchase of any selection broadcasts the original `crimeadditions:vending_dispense` motor/coil/clunk sound to nearby clients. Each successful bulk transaction emits one notification. Missing wallets, insufficient balances, full inventories and invalid purchases emit none. The client retains one active dispense sound across all vending machines and drops additional requests while the audio engine reports it active; it neither restarts nor queues sounds. Playback is allowed again after completion, including the actual duration of any resource-pack replacement. Purchases remain available while audio plays.

The bundled mono Vorbis clip is 1.65 seconds, synthesized by `tools/generate_vending_sound.py` without third-party audio. The client smoke check exercises same-frame and cross-machine overlap rejection and replay after completion. The server regression observes the real success notifications for all five products and confirms silence for rejected purchases.

## Shared Nifty class isolation (1.0.32)

Only `nifty:vending_machine`, `nifty:vending_machine_cola`, `nifty:vending_machine_pepsi` and `nifty:vending_machine_quantum` receive vending behavior. `VendingMachines` holds the exact registry allowlist used for block-entity registration and behavior checks. Nifty also uses its `BlockVendingMachine` class for ATMs, payphones, arcade cabinets and other decorations. Those blocks return no vending entity or ticker, retain their original shape and placement rules, pass interactions through, and use normal removal and explosion handling. The vending block-entity type is not expanded to accept them.

`VendingIsolationTests` discovers every registered block using the shared class. It checks all four facings, factory and lazy lookup, exact block-entity registration, ticker types, shapes, both hands and empty-hand interaction, obstructed/ceiling placement, upper creation/removal and explosions. A second regression covers all four vending variants' Creative/Survival placement policy and saved prices/activation. These tests run alongside the existing wallet, product, packet, security, stock and emerald regressions.

For a real client check, add `-PvendingIsolationSmoke=true` to `runClient` with the same vending dependencies and `-PwithAe2`. It creates a dedicated world under `build/vending-1.0.32-client`, checks client lookups and interactions, posts the actual outline event through AE2's listener, and opens every vending menu through the normal client/server interaction packet. Run again with `-PvendingIsolationReload=true` to reopen only that generated world and repeat the checks against saved blocks and prices. Test code is excluded from the release JAR.

## Crash-test hardening (1.0.34)

Vending save data is normalized to the cabinet's fixed 27-slot inventory before CEconomy's generic loader allocates it. Negative or oversized serialized sizes cannot trigger an invalid allocation; valid stock in the 27 slots is preserved and the incoming tag is not mutated. Invalid secondary-price arrays recover the configured defaults instead of being marked initialized. Valid saved prices, placement provenance, ownership and stock retain their existing behavior.

The adversarial suite uses `-PcrashChecks` with the usual vending dependencies. `-PstressSeed=<number>` changes the deterministic operation order. `-PminimalChecks` selects a small optional-dependency fixture; supply an isolated Nifty-only or empty mod directory for that check. Real client packet/editor/live-reload/replacement tests use `-PcrashClient=true`, followed by `-PcrashReload=true` to reopen the generated world. All fixtures stay under `build/crash-audit` and are absent from the release JAR.

## CPlots upper-half interaction (1.0.37)

CPlots' generic block-use rule previously rejected the invisible upper hitbox in protected areas, even where the lower trading machine was publicly usable. Active upper halves now receive the same public-use treatment. Opening still resolves to the real machine below and runs its access checks. This exception does not clear another listener's cancellation or grant stock/settings or break access; inactive and orphan upper blocks retain ordinary plot protection.

Add `-PvendingPlotChecks` to the vending GameTest command to load pinned CPlots and run the protected-area regression. An explicit `-PvendingPlotsJar=<jar>` selects another CPlots build for compatibility testing. The regression covers all four variants, empty and held items in both hands, the real server menu, ordinary protected chests, inactive/orphan upper blocks, preserved cancellation and upper-break denial. The client isolation smoke also checks menu opening through raycast clicks on both halves.
