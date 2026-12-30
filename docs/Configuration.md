# Balancing machines

[Home](../README.md) / [Inscribers](Inscribers.md) / [Configuration](Configuration.md) / [KubeJS](KubeJS.md)

## Additional machines

Each machine has a section named after its item ID without the namespace in `config/ae2compression-common.toml`. Restart after editing and distribute matching settings to clients and servers. Each section has `enabled` and `craftingRecipe` switches, both true by default. Disabling a tier can interrupt the crafting chain. Supply replacement recipes when needed.

```toml
[copper_drive]
enabled = true
craftingRecipe = true
cellSlots = 20

[copper_molecular_assembler]
enabled = true
craftingRecipe = true
speedPercent = 105
upgradeSlots = 6
energyPercent = 100
```

### Network infrastructure

[Controller and cable progression](Networks.md) lists the defaults. The controller and both dense cable types have separate settings per tier. Smart and Covered cables of all colors share the same values within each tier.

```toml
[unobtainium_controller]
enabled = true
craftingRecipe = true
channelsPerFace = 68
idleAE = 3.0

[unobtainium_dense_cables]
enabled = true
craftingRecipe = true
channels = 68
```

- `channelsPerFace` and `channels` accept integers from 1 through 4096. AE2 applies its network channel mode multiplier afterward. Infinite mode removes the limit.
- `idleAE` sets the drain of each controller block in AE/t, from 0 through 1,000,000. Default 3.0.
- `enabled = false` hides the tier from its tab and disables placement and built-in recipes. Existing disabled controllers and cables revert to a standard 32-channel base rating. Disabled controllers use 3 AE/t.
- `craftingRecipe = false` disables the supplied crafting recipes for that section, including cable dyeing and washing. The blocks and items stay registered.
- Physical cable width follows the material tier. Capacity adjustments leave its appearance unchanged. If you lower a limit, some downstream devices may go offline.

### Default values

The IO Port and Charger share the multiplier column. IO Ports and Assemblers share the upgrade count. Each can be configured independently.

| Tier | Drive cells | Assembler speed | Upgrades | Multiplier | Charger batch | Extra range | Booster slots |
|---|---:|---:|---:|---:|---:|---:|---:|
| Copper | 20 | 105% | 6 | 2× | 2 | +16 | 2 |
| Iron | 30 | 110% | 7 | 3× | 4 | +32 | 3 |
| Gold | 40 | 115% | 8 | 4× | 8 | +48 | 4 |
| Diamond | 50 | 120% | 9 | 5× | 16 | +64 | 5 |
| Emerald | 60 | 125% | 10 | 6× | 24 | +80 | 6 |
| Netherite | 70 | 130% | 11 | 7× | 32 | +96 | 7 |
| Allthemodium | 80 | 135% | 12 | 8× | 40 | +112 | 8 |
| Vibranium | 90 | 140% | 13 | 9× | 48 | +128 | 9 |
| Unobtainium | 100 | 145% | 14 | 10× | 64 | +144 | 10 |

### Growth Accelerators

Each attempt applies a random tick to every eligible block sharing a face with the accelerator. The target decides whether growth succeeds. The machine spreads its attempts over AE2's growth interval and staggers the timing by position. The table uses AE2's default 10-tick interval and standard power settings.

| Tier | Attempts per interval | Attempts per tick | Grid draw (AE/t) | Local buffer (AE) |
|---|---:|---:|---:|---:|
| Copper | 2 | 0–1 | 16 | 3,200 |
| Iron | 3 | 0–1 | 24 | 4,800 |
| Gold | 4 | 0–1 | 32 | 6,400 |
| Diamond | 6 | 0–1 | 48 | 9,600 |
| Emerald | 8 | 0–1 | 64 | 12,800 |
| Netherite | 12 | 1–2 | 96 | 19,200 |
| Allthemodium | 16 | 1–2 | 128 | 25,600 |
| Vibranium | 24 | 2–3 | 192 | 38,400 |
| Unobtainium | 32 | 3–4 | 256 | 51,200 |

Each `[<tier>_growth_accelerator]` section has three settings.

- `speedMultiplier` (1–64) sets the number of attempts per interval. Defaults are in the table.
- `baseAE` (1–100,000, default 8) sets the cost before multiplying by speed. A powered ME grid pays the full draw directly, so the local buffer can read zero. On local power, one attempt costs `baseAE × interval`. Missed attempts do not accumulate during outages.
- `bufferAE` (0–2,000,000,000, default 0) sets local capacity. Zero automatically stores 200 ticks of power at the configured speed and cost. An explicit capacity reserves at least one full interval of work.

**Upgrading an existing pack** preserves saved multipliers. To adopt the faster tiers, change only the Growth Accelerator `speedMultiplier` entries from Diamond through Unobtainium to the values above. Alternatively remove those six keys and let NeoForge regenerate their defaults. Restart with matching client and server settings.

### Limits and behavior

- **ME Drive** — `cellSlots` accepts 1–100. AE2 handles cell types, idle draw and priority. Reducing capacity moves displaced cells into free slots. Remaining cells return to the player when the menu opens or drop when the block breaks.
- **Molecular Assembler** — `speedPercent` accepts 1–1000. The first five Acceleration Cards follow AE2's 10, 13, 17, 20, 25 and 50 progress per tick for zero through five cards. Each further card adds two before applying the percentage. A recipe takes 100 progress. Paid surplus carries into subsequent work during operation, up to one completed craft per tick. Output congestion and pattern delivery can reduce throughput. `energyPercent` accepts 1–10000 and defaults to 100% of the AE2 energy cost per unit of progress.
- **ME IO Port** — `transferMultiplier` accepts 1–256. The base budget is 256 operations per transfer call times this multiplier. The first three Acceleration Cards double the budget successively. Every subsequent card adds four times the scaled base. AE2 controls transfer units, energy costs and scheduling.
- **Both upgrade panels** — `upgradeSlots` accepts 0–32. A Redstone Card takes one IO Port slot. If you reduce the slot count, excess saved cards remain recoverable by restoring capacity or breaking the block.
- **Charger** — `speedMultiplier` and `batchSize` each accept 1–64. Recipe attempts retain AE2's 20% success chance. Each successful operation converts the entire batch for `recipeAE` per input (1–100000, default 1600 before AE2's power multiplier). Input and output must fit a single stack. Remove and reinsert oversized batches after reducing capacity. Powered items use the speed multiplier and their native charging rates.
- **Wireless Access Point** — `boosterSlots` accepts 1–10. `bonusRange` adds 0–100000 blocks to AE2's base range. `energyPercent` accepts 1–10000 and defaults to 100. Boosters are counted across slots, then evaluated in groups of up to 64 using AE2's range and idle power curves. Base range and base power apply once. With stock AE2 settings a full group adds 512 blocks and 4096 AE/t. Reducing capacity leaves excess stacks available for removal with no range benefit.

### Crafting CPUs and power

These defaults assume AE2's standard generation rates and no upgrade cards. The final three tiers require Allthemodium.

| Tier | Co-processor threads | Cell capacity (AE) | Item charge rate | Chamber peak (AE/t) | Fuel efficiency | Resonance (AE/t) |
|---|---:|---:|---:|---:|---:|---:|
| Copper | 2 | 3,200,000 | 3,200 | 80 | 110% | 40 |
| Iron | 3 | 6,400,000 | 6,400 | 160 | 120% | 80 |
| Gold | 4 | 12,800,000 | 12,800 | 320 | 130% | 160 |
| Diamond | 5 | 25,600,000 | 25,600 | 640 | 140% | 320 |
| Emerald | 6 | 51,200,000 | 51,200 | 1,280 | 150% | 640 |
| Netherite | 8 | 102,400,000 | 102,400 | 2,560 | 160% | 1,280 |
| Allthemodium | 10 | 204,800,000 | 204,800 | 5,120 | 180% | 2,560 |
| Vibranium | 12 | 409,600,000 | 409,600 | 10,240 | 200% | 5,120 |
| Unobtainium | 16 | 819,200,000 | 819,200 | 20,480 | 250% | 10,240 |

- **Crafting Co-Processing Unit** — `threads` accepts 1–16 per block, the range AE2 allows for additional parallel operations. Contributions add together inside one CPU. Storage and job scheduling follow AE2.
- **Energy Cell** — `capacityAE` and `chargeRate` accept 1–2,000,000,000 each. The rate applies to charging the item. Placed cells use AE2's grid transfer rules. Discharge cells before lowering capacity to avoid losing stored energy. Disabling placement leaves existing cells available to discharge.
- **Vibration Chamber** — `outputMultiplier` accepts 1–4096 and scales AE2's base peak of 40 AE/t. `efficiencyPercent` accepts 1–10000 and scales the base 5 AE per fuel tick. At 110%, coal provides 1,600 × 5 × 1.10 = 8,800 AE. Each Acceleration Card adds 50% of the tier's peak and each Energy Card adds 50% of its fuel yield. The chamber ramps up with demand and only spends fuel for accepted power. One tick can consume several items from the fuel slot.
- **Crystal Resonance Generator** — `outputMultiplier` accepts 1–4096 and scales AE2's passive rate of 20 AE/t. The strongest generator wins even when different tiers share a network. The default multiplier for both generator families starts at 2 for Copper and doubles through 512 for Unobtainium.

```toml
[unobtainium_crafting_accelerator]
threads = 16

[copper_dense_energy_cell]
capacityAE = 3200000
chargeRate = 3200

[copper_vibration_chamber]
outputMultiplier = 2
efficiencyPercent = 110

[copper_crystal_resonance_generator]
outputMultiplier = 2
```

## ME Interfaces

Each full-block Interface has a section in `config/ae2compression-common.toml`. Restart after changing these values.

```toml
[copper_interface]
enabled = true
craftingRecipe = true
requestSlots = 12
```

- `enabled` controls placement, Creative visibility, network access and the default recipe.
- `craftingRecipe` controls the supplied recipe independently. Disabling an intermediate recipe can block later upgrades.
- `requestSlots` sets 1–36 request and storage pairs. See [tier defaults](../README.md#me-interfaces). Reducing capacity preserves excess entries in the block until capacity increases again. Breaking the block drops stored items.

The layout button saves `interfacePageSize` in `config/ae2compression-client.toml`. Choose 12, 18 (default) or 36. This affects only the display on that client. AE2's original nine-slot Interface stays unchanged.

## Pattern Providers

Edit the provider sections in `config/ae2compression-common.toml`, separate from the Inscriber sections. For example, an Iron provider with two complete pages and a final page of two slots uses the following settings.

```toml
[iron_pattern_provider]
enabled = true
craftingRecipe = true
patternSlots = 146
```

- `enabled` defaults to true. False disables new placement, the Creative listing, the supplied recipe, pattern advertising and external returns. Existing blocks can be opened or broken for recovery.
- `craftingRecipe` defaults to true. False removes only the built-in recipe. Provide a replacement if higher tiers depend on it.
- `patternSlots` accepts 1–252. See [tier defaults](../README.md#pattern-providers). Each page holds up to 72 patterns in six rows of twelve. The nine return slots appear below the patterns. On shorter screens they form a 3 × 3 grid beside the player inventory.

Finish active jobs before resizing. When capacity decreases, the provider fills free slots with patterns from removed slots. It saves remaining patterns until a player opens the menu to collect them or breaks the block. Distribute matching settings to server and clients and restart both.

## Inscriber configuration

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
