# Quest statistics (1.0.50)

Movement Statistics tasks display both progress and target in blocks. For example,
`1,234.56 blocks / 100,000 blocks` represents the existing values `123456 / 10000000`
centimetres. All 15 vanilla movement distances are covered: walking, crouching,
sprinting, walking on/under water, falling, climbing, flying, minecarts, boats,
pigs, horses, elytra, swimming and striders. Up to two decimal places preserve
centimetre precision. Jump counts, time and other non-distance statistics retain
their original units.

This is a client display change. Statistic IDs, quest definitions, editor target
values, network data, saved progress and completion thresholds retain their native
units. Existing quests require no migration or target edits; distance targets in
the editor and SNBT are still entered in centimetres (100 cm = 1 block).

## CEconomy totals

The existing item-specific `calemicrime:buy` and `calemicrime:sell` quest tasks
remain available. CrimeAdditions additionally registers these cumulative vanilla
custom statistics on both server and client, selectable with FTB Quests' standard
**Statistics** task:

| Statistic | Label | Unit |
| --- | --- | --- |
| `crimeadditions:ceconomy_items_bought` | Items Bought (CEconomy) | Individual items purchased |
| `crimeadditions:ceconomy_items_sold` | Items Sold (CEconomy) | Individual items sold |
| `crimeadditions:ceconomy_money_spent` | Money Spent Buying (CEconomy) | RC actually paid for purchases |
| `crimeadditions:ceconomy_money_earned` | Money Earned Selling (CEconomy) | RC actually received from sales |

Both money statistics display comma-separated whole RC, for example
`1,234,567 RC`, in the vanilla Statistics screen and in quest progress and targets.
Formatting does not change stored totals, quest targets or completion thresholds.

They count the positive item quantities from CEconomy's successful trade events,
independently of whether a quest exists or is available. Buying a stack of 64
counts as 64 items. Failed transactions, previews, inventory changes, empty or
non-positive events and fake players do not increase these statistics. Any trade
path emitting CEconomy's completed Buy/Sell event is included, including the
CrimeAdditions vending machines. Only the player performing the transaction is
credited. The item counters measure quantities; the money counters measure RC,
using the final committed payment rather than multiplying quantities by a later
price. Dynamic bulk prices, matching-item sale quotes and vending payments are
included. Failed or rolled-back trades, quote previews, rejected quote replays and
free transactions do not increase the money counters. A quote covering multiple
item stacks contributes its price once.

The money integration selects one compatible implementation: successful legacy
payments/quote commits on CEconomy 1.0.14, or the shared successful transaction
boundary on newer CEconomy builds. It does not count general wallet deposits,
withdrawals, bank transfers or changes unrelated to a purchase/sale.

Item totals begin with 1.0.48; money totals begin with 1.0.49. Earlier trades cannot be
reconstructed from existing item-specific quest progress. Vanilla player statistics
handle persistence and synchronization. Counts, including RC totals, saturate at the native limit of
2,147,483,647. Install the same updated CrimeAdditions JAR on server and clients.

## Verification

```powershell
.\gradlew.bat runGameTestServer -PquestChecks -PwithoutMekanism -PwithoutJei --offline --no-daemon --gradle-user-home .gradle-user --no-configuration-cache
.\gradlew.bat runClient -PquestClientSmoke -PwithoutMekanism -PwithoutJei --offline --no-daemon --gradle-user-home .gradle-user --no-configuration-cache
.\gradlew.bat build compileQuestVerificationJava --offline --no-daemon --gradle-user-home .gradle-user --no-configuration-cache
```

The server tests exercise unchanged raw movement progress/targets, fractional-block
completion, network data, real CEconomy purchase/sale quantities and rejection,
independent player totals, native Statistics task completion, saving/reloading,
invalid events, fake-player exclusion and overflow protection. The client smoke
checks all 15 distance displays, fractional precision, unchanged task data,
unaffected non-distance tasks, localized labels and buy/sell selector entries.

Money verification also runs the focused suite with the newer, explicitly selected
CEconomy binary as a read-only test input; the normal pinned dependency is unchanged:

```powershell
.\gradlew.bat runGameTestServer -PquestChecks -PquestStatisticsChecks '-PceconomyJar=../LATEST BUILT JARS/ceconomy-1.0.23.jar' -PwithoutMekanism -PwithoutJei --offline --no-daemon --gradle-user-home .gradle-user --no-configuration-cache
```

Logs: `build/quest-money-legacy.log`, `build/quest-money-modern.log`,
`build/quest-money-client.log` and `build/quest-money-build.log`.
Verification sources remain outside the release.

Verified on 27 October 2026: 31 dedicated-server tests passed with CEconomy 1.0.14,
including real dynamic bulk purchases, free trades, matching sale quotes across
two item variants, quote replay rejection, item/money totals, native statistic
quest completion and saved-statistics reload. Two optional migration/CalemiCrime
integration tests were skipped because their fixtures were not selected. All five
focused statistics tests also passed against CEconomy 1.0.23, verifying its separate
transaction hook without double counting.

The CEconomy 1.0.23 native client smoke also passed: all four CEconomy statistics
were selectable with translated labels and retained integer targets/progress.
Movement formatting, zoom, cursor anchoring and quest menu regression checks passed.

The 1.0.50 client check verified comma-separated RC for both money statistics in
quest progress, quest targets and vanilla statistics, covering zero, 999, 1,000,
1,234,567 and the maximum native target. Serialized task data and raw targets
remain unchanged. Logs: `build/quest-money-format-client.log` and
`build/quest-money-format-build.log`.
