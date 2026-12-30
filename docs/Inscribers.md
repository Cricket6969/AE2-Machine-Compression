# Tiered Inscribers

[Home](../README.md) / [Inscribers](Inscribers.md) / [Configuration](Configuration.md) / [KubeJS](KubeJS.md)

## Upgrades and handling

The original AE2 Inscriber still needs no processors. Use it to make your first two Calculation Processors. Starting in 1.6.0-beta.6, every upgrade uses two finished processors and makes one Inscriber. Update any encoded crafting patterns that use the old six-material recipes.

| Left | Center | Right |
|---|---|---|
| Ingot or gem | Processor | Ingot or gem |
| Previous Inscriber | Material block | Previous Inscriber |
| Ingot or gem | Processor | Ingot or gem |

| Tier | Previous Inscriber ×2 | Corners ×4 | Block ×1 | Processor ×2 | Crafts per cycle |
|---|---|---|---|---|---:|
| Copper | AE2 | Copper ingots | Copper | Calculation | 2 |
| Iron | Copper | Iron ingots | Iron | Calculation | 4 |
| Gold | Iron | Gold ingots | Gold | Logic | 8 |
| Diamond | Gold | Diamonds | Diamond | Logic | 16 |
| Emerald | Diamond | Emeralds | Emerald | Engineering | 32 |
| Netherite | Emerald | Netherite ingots | Netherite | Engineering | 64 |
| Allthemodium | Netherite | Allthemodium ingots | Allthemodium | Engineering | 64 |
| Vibranium | Allthemodium | Vibranium ingots | Vibranium | Engineering | 64 |
| Unobtainium | Vibranium | Unobtainium ingots | Unobtainium | Engineering | 64 |

One Netherite Inscriber takes 64 base Inscribers, 96 Calculation Processors, 24 Logic Processors and 6 Engineering Processors. The upgrade grids also consume 416 copper, 208 iron, 104 gold, 52 diamonds, 26 emeralds and 13 netherite, counting each block as nine units.

Craft with plain machines. The shaped recipes use strict component matching, so custom data, including stored upgrades, inventories or custom names, can prevent matching. Breaking an addon machine with a pickaxe drops its shell, cards and current inventory separately. Stored power and unfinished progress are lost on break. If the press already produced the result, the consumed inputs are gone and only the actual remaining inventory drops.

**Shift + right-click** a machine with Acceleration Cards to fill its available upgrade slots. AE2 handles insertion and leaves any excess cards in the same hand. Ordinary right-click opens the menu. Both insertion paths respect the active batch lock.

Each card slot holds one ordinary AE2 Acceleration Card. Give the machine grid power on any face except the front, or supply FE. Each operation pays 10 AE times its progress step per active processing tick at default settings. A new batch is sized to the first affordable step, up to the number of complete inputs and the number of full results that fit. Once started, it pauses if the next whole step cannot be funded. The FE buffer holds 1,000,000 AE and uses AE2's FE conversion. A full four-card Netherite batch needs 32,000 AE per active tick for five ticks, then 16 pressing ticks at no further cost.

The input and card slots lock until the press produces output. Restore power to resume a stalled batch. The output can always be extracted. Loaded work is checked against the live recipe, inputs and remaining space. Invalid work is canceled without consuming ingredients or refunding previously spent energy. Dynamic name-press recipes run one craft per cycle. Ordinary INSCRIBE recipes reuse the outer inputs. PRESS consumes each occupied outer input once per operation. All slots respect item limits up to 64.

## Automation

The left toolbar opens the AE2 Inscriber guide and controls side routing, auto-export and automated input limits. The bottom button cycles between 1, 4 and 64 items per input. The default is 64. Lowering it leaves existing items intact. Keep it at 64 for full-sized ME patterns.

**Shared inputs** is the default. Any face accepts matching ingredients and allows extraction of the finished output. **Separate sides** routes the two outer inputs to the machine's local top and bottom. Other faces handle the middle slot and output. AE2's full placement strategy supplies 24 orientations, including vertical fronts. Auto-export starts off. Enable it to push into neighboring inventories on output-capable faces.

For an ME Pattern Provider, use shared inputs, enable auto-export, and point the provider into the machine. Supply power separately to another non-front face. A directional provider does not connect grid power through its output face. Keep the provider's return path clear and avoid adjacent inventories that could take the results first. Disable provider blocking mode when leaving a reusable press in the machine.

The two tested processing patterns use a powered ME grid, a drive with a 1K item cell, a 4K crafting CPU and a directional Pattern Provider. Request 64 outputs.

* For printing, leave a Logic Press in an outer slot. Encode 64 gold ingots → 64 Printed Logic Circuits.
* For assembly, remove the press. Encode 64 Printed Logic Circuits + 64 redstone dust + 64 Printed Silicon → 64 Logic Processors.

A one-at-a-time pattern can start small batches immediately. Encode the intended batch size in the pattern and request matching quantities for full throughput. Smaller patterns can be used when smaller orders are needed.

## Measurements

The server benchmark uses placed machines with a continuous supply of gold, a Logic Press and isolated energy buffers. After a warmup cycle it records five full return-to-return cycles at each card count, refilling power and clearing the Netherite output. Each row represents five stock crafts and 320 Netherite crafts. Tick counts and processing energy were measured. The per-second values are calculated at 20 TPS and exclude external transport or crafting network overhead.

| Cards | Measured progress per step | Ticks per cycle, both | AE per craft, both | Stock crafts/s | Netherite crafts/s |
|---:|---:|---:|---:|---:|---:|
| 0 | 2 | 117 | 2,020 | 0.171 | 10.940 |
| 1 | 3 | 83 | 2,010 | 0.241 | 15.422 |
| 2 | 5 | 57 | 2,050 | 0.351 | 22.456 |
| 3 | 10 | 37 | 2,100 | 0.541 | 34.595 |
| 4 | 50 | 21 | 2,500 | 0.952 | 60.952 |

### Optional tiers

Each extra card speeds up both processing and the press stroke. With the same number of cards, all 64-capacity machines run at the same speed. The server measured five full batches per combination, covering all nine valid configurations of four or more cards on the optional tiers.

| First tier supporting this many cards | Cards | Processing + pressing ticks | Cycle ticks | Full batch peak AE/t | Crafts/s at 20 TPS |
|---|---:|---:|---:|---:|---:|
| Netherite | 4 | 5 + 16 | 21 | 32,000 | 60.952 |
| Allthemodium | 5 | 3 + 8 | 11 | 53,760 | 116.364 |
| Vibranium | 6 | 2 + 4 | 6 | 80,000 | 213.333 |
| Unobtainium | 7 | 1 + 2 | 3 | 160,000 | 426.667 |

At four through seven cards each craft costs 2,500 AE, or 160,000 AE per full batch. Seven cards draw that entire amount in one tick, averaging about 53,333 AE/t at continuous full speed. Keep enough energy buffered for that peak. The rates above assume one result per craft, immediate restocking and prompt output removal.
