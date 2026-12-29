# Balancing machines

[Home](../README.md) / [Inscribers](Inscribers.md) / [Configuration](Configuration.md) / [KubeJS](KubeJS.md)

## Machine configuration

NeoForge creates `config/ae2compression-common.toml` on first launch. Pack authors should distribute the same common file to the server and clients. The server controls processing and recipes. Creative entries and JEI use local settings. Restart both sides after edits. A recipe reload alone does not apply balance changes.

Each section controls one tier. Optional sections are inactive without Allthemodium. All defaults preserve the original balance. The file lists valid ranges and defaults. NeoForge corrects out-of-range settings on load. Use valid TOML syntax and whole numbers for numeric settings.

Defaults are `enabled = true`, `craftingRecipe = true`, `processingTimePercent = 100`, `pressTicks = 0`, `energyPercent = 100`, `bufferAE = 1000000` and `exportRetryTicks = 5`. See the [tier table](../README.md#inscribers) for `batchSize` and `accelerationCards`.

| Setting | Effect |
|---|---|
| `enabled` | False stops processing, power input, new insertions and normal placement. Hides the Creative entry and JEI catalyst and disables the built-in recipe. Existing blocks can be emptied or broken. IDs remain registered for save safety, so commands and custom recipes can still supply the item. |
| `craftingRecipe` | False removes only this tier's supplied recipe. Leave enabled true for a working machine with custom crafting. |
| `batchSize` | Maximum simultaneous crafts, 1–64. Inventory, ingredients, power and result limits still apply. |
| `accelerationCards` | Number of physical upgrade slots, 0–252 on any tier. Defaults remain 4 through Netherite, then 5, 6 and 7. |
| `processingTimePercent` | Scale powered ticks after card effects, 1–10000%. Round up to whole ticks. |
| `pressTicks` | 0 follows card timing. 2, 4, 8 or 16 fixes the total closing and return time. |
| `energyPercent` | 0–10000% of the usual per-craft AE at the effective card count. Rounded down to whole AE before AE2's multiplier. Zero allows free processing. |
| `bufferAE` | FE input storage in AE, 250000–100000000. Lowering the limit clips stored energy on load. Allow enough for peak demand. |
| `exportRetryTicks` | Retry auto-export every 1–1200 ticks after the initial attempt. |

### Upgrade panel preview

| Netherite · 4 default slots | Emerald · 8 configured slots |
|---|---|
| ![One column of four](images/panel-4.png) | ![One column of eight](images/panel-8.png) |
| **Diamond · 12 configured slots** | **Unobtainium · 20 configured slots** |
| ![Eight plus four slots](images/panel-12.png) | ![Eight plus eight plus four slots](images/panel-20.png) |

These captures use the [panel test configuration](../src/smoke/panels.toml) with JEI. [Artwork credits](../THIRD_PARTY.md#applied-energistics-2).

Set `accelerationCards = 20` in the desired tier and restart. The server sends the slot count when the menu opens. AE2 draws the upgrade panel, with eight slots per column. Twenty cards use 8 + 8 + 4. Zero hides the panel. When the columns exceed the available screen width, use the arrows below the panel to page through them. The 252-slot ceiling comes from the current save format, which uses a one-byte slot number for four processing slots plus upgrades.

Reducing capacity keeps existing cards. Cards are moved into free configured slots on load. Any surplus stays in temporary removal-only slots and gives no speed bonus. Remove those cards and reopen the menu to shrink the panel.

Default timings through seven cards are unchanged. With automatic press timing (`pressTicks = 0`) and default processing time, more than seven cards average `max(1, 21 / cards)` ticks per full cycle. At 12 cards that is 1.75 ticks, at 20 it is 1.05 ticks. The machine carries fractional time between batches. Very short cycles can complete without a separate press animation. At 21 or more cards the machine can complete one batch each server tick. The usual 2,500 AE per craft still applies. An explicit press duration overrides the extra stroke acceleration. Slower processing settings add powered ticks.

For example, edit the existing Copper section to run three crafts with at most two cards. At two cards the powered phase takes 21 ticks instead of 41. The press adds four ticks. Each craft costs 3,075 AE before AE2's multiplier.

```toml
[copper_inscriber]
batchSize = 3
accelerationCards = 2
processingTimePercent = 50
pressTicks = 4
energyPercent = 150
```

Finish active batches before changing settings. Changes to time, price, effective cards or available capacity can cancel unfinished work. Inputs remain and spent power is not refunded. Disabling an intermediate tier can leave the next recipe without a source for its two machines. Adjust the next recipe to suit your pack.
