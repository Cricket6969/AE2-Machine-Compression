![AE2 Machine Compression • Tiered upgrades for Applied Energistics 2](docs/images/banner.png)

# AE2 Machine Compression

Upgrade familiar Applied Energistics 2 machines to do more work in the same space. Each tier keeps the original machine's controls and adds a material accent. Pack authors can tune each tier independently.

**[Download 1.6.0-beta.6](https://github.com/Cricket6969/AE2-Machine-Compression/releases/download/v1.6.0-beta.6/ae2compression-1.6.0-beta.6.jar)** · [Changelog](CHANGELOG.md) · [Controllers and cables](docs/Networks.md) · [Inscribers](docs/Inscribers.md) · [ME Interfaces](#me-interfaces) · [Pattern Providers](#pattern-providers) · [Configuration](docs/Configuration.md) · [KubeJS](docs/KubeJS.md) · [Build and test](docs/Building.md)

**New in 1.6.0-beta.6** — Each Inscriber upgrade now requires two finished AE2 processors. If you automate these upgrades, re-encode your crafting patterns using the [new recipes](docs/Inscribers.md#upgrades-and-handling). Existing machines keep working.

## Installation

1. Set up **Minecraft Java 1.21.1** with **Java 21** and [NeoForge](https://neoforged.net/) 21.1.265 or newer in the 21.1 series. The tested loader is 21.1.265.
2. Install [Applied Energistics 2 **19.2.20**](https://modrinth.com/mod/ae2/version/7Ac6mXbf) and its required [GuideME dependency](https://modrinth.com/mod/guideme/version/QeYKsstN) (tested with 21.1.22). The addon requires this exact AE2 version for its recipe matching.
3. Remove any older AE2 Machine Compression JAR before upgrading. Put the [standalone JAR](https://github.com/Cricket6969/AE2-Machine-Compression/releases/tag/v1.6.0-beta.6) alongside those mods in `mods/` on the client and server. Restart Minecraft. Look for the stacked copper, gold and diamond icon in Creative Mode.

| Optional integration | Tested versions | What it adds |
|---|---|---|
| [Allthemodium](https://www.curseforge.com/minecraft/mc-mods/allthemodium) | 3.2.1 with GeckoLib 4.9.6 | Three more machine tiers. Install on both sides and keep installed in worlds using these blocks. |
| [JEI](https://modrinth.com/mod/jei) | 19.76.1.484 with Mezz Config 0.7.6 | Browse crafting recipes and find compatible machines in the Inscriber and Charger categories. |
| [KubeJS](https://kubejs.com/) | NeoForge 2101.7.2-build.381 | Change crafting costs using standard server recipe events. |

## Machines

![Copper Inscriber, Diamond Pattern Provider and Unobtainium ME Interface](docs/images/machine-families.png)

Choose from six tiers per machine, or nine with Allthemodium. Each family upgrades a different part of your ME network.

Hover over a tiered item to compare its configured rating, such as batch size, slots, growth attempts or power output. Controllers show channels per face and dense cables show total capacity. These values use the local configuration, so keep the addon and AE2 common settings in sync with your server.

| Machine | What increases | Base mod tiers | With Allthemodium |
|---|---|---:|---:|
| [ME Interface](#me-interfaces) | Stocking requests | 12–27 | Up to 36 |
| [Pattern Provider](#pattern-providers) | Encoded patterns | 18–108 | Up to 216 |
| [Inscriber](#inscribers) | Batch size and speed | Up to 64 per batch | Up to 7 Acceleration Cards |
| [ME Drive](#storage-and-wireless) | Storage cell slots | 20–70 | Up to 100 |
| [ME IO Port](#storage-and-wireless) | Base transfer budget | 2–7× | Up to 10× |
| [Wireless Access Point](#storage-and-wireless) | Added range before boosters | 16–96 blocks | Up to 144 blocks |
| [Molecular Assembler](#crafting-and-growth) | Crafting progress per tick | 105–130% | Up to 145% |
| [Growth Accelerator](#crafting-and-growth) | Growth attempts per interval | 2–12 | Up to 32 |
| [Charger](#crafting-and-growth) | Items per charging recipe batch | 2–32 | Up to 64 |
| [Crafting Co-Processing Unit](#crafting-cpus-and-power) | Additional parallel operations per block | 2–8 | Up to 16 |
| [Energy Cell](#crafting-cpus-and-power) | Stored energy | 3.2–102.4 million AE | Up to 819.2 million AE |
| [Vibration Chamber](#crafting-cpus-and-power) | Peak output before cards | 80–2,560 AE/t | Up to 20,480 AE/t |
| [Crystal Resonance Generator](#crafting-cpus-and-power) | Passive generation | 40–1,280 AE/t | Up to 10,240 AE/t |
| [ME Controller](#me-controllers-and-cables) | Channels per exposed face | 36–56 | Up to 68 |
| [Dense Smart and Covered cables](#me-controllers-and-cables) | Channels per cable | 36–56 | Up to 68 |

All fourteen machine families start with two plain AE2 machines for Copper. Every later upgrade consumes two plain machines of the preceding tier and produces one upgraded machine. Empty both machines first.

| Left | Center | Right |
|---|---|---|
| Ingot or gem | Ingot or gem | Ingot or gem |
| Previous machine | Material block | Previous machine |
| Ingot or gem | Ingot or gem | Ingot or gem |

Use the new tier's material for the center block and all six ingots or gems. **Inscribers** replace the top and bottom center ingredients with two [finished AE2 processors](docs/Inscribers.md#upgrades-and-handling) starting in 1.6.0-beta.6. The final Unobtainium tier costs 512 original machines across the full chain. [Tier defaults and settings](docs/Configuration.md#additional-machines) · [Recipe IDs](docs/KubeJS.md#additional-machines)

### ME Controllers and cables

![Original AE2 and nine tiers of Smart Dense cable, with matching controllers and drives](docs/images/cable-lineup.png)

From left to right, the original AE2 Controller and Dense Smart Cable are followed by Copper through Unobtainium. The base limit increases by four channels per tier, from 32 to 68. Mixed controller multiblocks work within AE2's normal shape limits. Each exposed face uses its own controller's rating.

**Build a route.** Use eight identical dense cables of the previous tier around the new material block. You get eight upgraded cables in the same color and style. Start with standard AE2 Dense Smart or Dense Covered cables. The separate **AE2 Machine Compression • Cables** Creative tab lists each tier in Fluix and all 16 dye colors. Recoloring keeps the material tier.

**Check the whole route.** A Diamond cable limits a 68-channel run to 48. A standard dense segment brings it down to 32. Existing ME P2P tunnels adapt to the controller or cable on their outer face. Link them with the usual Memory Card. Their transport network still follows AE2's channel and power rules.

| Mixed cable tiers and controller column | Smart cable loads |
|---|---|
| ![Connected branches with changes in diameter](docs/images/cable-junctions.png) | ![Unobtainium runs carrying 0, 17, 34, 51 and 68 channels](docs/images/cable-load.png) |

[Full gallery and tier table](docs/Networks.md) · [Channel settings](docs/Configuration.md#network-infrastructure) · [Cable recipes](docs/KubeJS.md#controllers-and-cables)

### Crafting CPUs and power

![Crystal Resonance Generators, Energy Cells, Vibration Chambers and Crafting Co-Processing Units from Copper to Unobtainium](docs/images/power-tiers.png)

**Crafting Co-Processing Units** save space inside a crafting CPU. An Unobtainium unit contributes the same parallel capacity as sixteen standard units. Co-processors help one job run more operations in parallel. Each independent crafting job still needs its own CPU and crafting storage.

**Energy Cells** start with two plain, empty **AE2 Dense Energy Cells** for Copper. Each tier doubles capacity and item charging rate. Stored energy travels with a dismantled cell. Discharge cells before upgrading.

**Vibration Chambers** adjust output to demand, keep the three AE2 card slots and get more energy from each fuel item. With default settings and no cards, one coal yields 8,800 AE at Copper and 20,000 AE at Unobtainium.

**Crystal Resonance Generators** use AE2's selection rules. Only the strongest generator contributes power across a connected energy network. A lower tier takes over when the strongest is removed.

| Mixed crafting CPU | Unobtainium Vibration Chamber |
|---|---|
| ![Two Unobtainium units and a Diamond unit with crafting storage](docs/images/crafting-cpu.png) | ![Chamber with Energy and Acceleration Cards, alongside JEI](docs/images/live-vibration_chamber.png) |

[All nine tiers and configuration ranges](docs/Configuration.md#crafting-cpus-and-power)

### Storage and wireless

![Wireless Access Points, ME IO Ports and ME Drives in tier order](docs/images/network-tiers.png)

**ME Drives** display up to 50 cells per page. All installed cells remain mounted while you browse. The ten physical bays show the first ten cells.

**ME IO Ports** keep AE2's transfer direction, fullness settings and redstone control. **Wireless Access Points** keep terminal linking and accept two to ten stacks of Wireless Boosters.

| ME Drive | Wireless Access Point |
|---|---|
| ![First page of a 100-cell Drive](docs/images/live-drive.png) | ![Ten slots for boosters with native terminal linking](docs/images/live-wireless_access_point.png) |

### Crafting and growth

![Molecular Assemblers, Growth Accelerators and Chargers in tier order](docs/images/processing-tiers.png)

**Molecular Assemblers** work with encoded crafting patterns and Pattern Providers. Assemblers and IO Ports have 6–14 upgrade slots by default, arranged in columns of eight.

| Molecular Assembler | ME IO Port |
|---|---|
| ![Assembler with fourteen upgrade slots](docs/images/live-molecular_assembler.png) | ![IO Port with fourteen upgrade slots](docs/images/live-io_port.png) |

**Growth Accelerators** spread growth attempts across AE2's configured interval. At the default 10 ticks, Allthemodium performs one or two attempts per tick for 16 total. Unobtainium delivers 32. For GeOre, place the accelerator against the budding block. A second accelerator on another face adds its own attempts. See [growth speeds, power and existing configurations](docs/Configuration.md#growth-accelerators).

**Chargers** process stacks of recipe ingredients and charge powered tools individually. Use the usual right-click interaction or automation. JEI lists the installed charging recipes.

### ME Interfaces

![Nine ME Interfaces from Copper through Unobtainium](docs/images/interfaces.png)

Each full-block upgrade adds three stocking requests to AE2's original nine. Use two plain full-block ME Interfaces for Copper and two matching previous-tier Interfaces for each subsequent upgrade.

| Tier | Requests | Tier | Requests | Allthemodium tiers | Requests |
|---|---:|---|---:|---|---:|
| Copper | 12 | Diamond | 21 | Allthemodium | 30 |
| Iron | 15 | Emerald | 24 | Vibranium | 33 |
| Gold | 18 | Netherite | 27 | Unobtainium | 36 |

Use the **layout button** on the left to cycle through 12, 18 and 36 requests per page. Each request sits above its stored resources. Use the gear above a configured request to change its target amount. AE2 keeps every page stocked while you browse.

The layout defaults to 18. Your Minecraft instance remembers the choice for all upgraded Interfaces across worlds and servers. Other clients can choose independently. If three rows would clip, the screen temporarily shows 18 per page.

| 12 per page | 18 per page | 36 per page |
|---|---|---|
| ![Three pages](docs/images/live-interface-36-12.png) | ![Two pages](docs/images/live-interface-36-18.png) | ![One page](docs/images/live-interface-36-36.png) |

[Allthemodium tier close-up](docs/images/interface-alloys.png) · [Configure capacity and layout](docs/Configuration.md#me-interfaces) · [Interface IDs and KubeJS example](docs/KubeJS.md#me-interfaces)

### Pattern Providers

![The nine full-block Pattern Providers, Copper through Unobtainium](docs/images/providers.png)

Each tier increases pattern storage. AE2 handles dispatch, blocking mode, crafting locks, priority, directional output and the nine return slots. All installed patterns remain available to the network while you browse. Each player selects their own page.

| Tier | Patterns | Pages of up to 72 |
|---|---:|---:|
| Copper | 18 | 1 |
| Iron | 36 | 1 |
| Gold | 54 | 1 |
| Diamond | 72 | 1 |
| Emerald | 90 | 2 |
| Netherite | 108 | 2 |
| Allthemodium | 144 | 2 |
| Vibranium | 180 | 3 |
| Unobtainium | 216 | 3 |

Place two plain full-block AE2 Pattern Providers on either side of a copper block in the middle row. Fill the top and bottom rows with copper ingots. Repeat with two providers of the previous tier, the next material's storage block and six matching ingots or gems. The final tier costs 512 original providers across the full chain.

| Unobtainium • 146 configured slots | Unobtainium • 216 default slots on a short screen |
|---|---|
| ![Full 72-pattern page with nine return slots below](docs/images/provider-middle-146.png) | ![Unobtainium Pattern Provider](docs/images/provider-middle-216.png) |

[Configure capacity and recipes](docs/Configuration.md#pattern-providers) · [Provider IDs and KubeJS example](docs/KubeJS.md#pattern-providers)

### Inscribers

| Copper through Netherite | Allthemodium, Vibranium and Unobtainium |
|---|---|
| ![Copper, Iron and Gold frame details](docs/images/metals.png) | ![Unobtainium, Vibranium and Allthemodium frame details](docs/images/alloys.png) |
| Each tier doubles the number of crafts per batch. | Each tier adds a card slot. Extra cards speed up both processing and the press stroke. |

Use an original AE2 Inscriber to make two Calculation Processors before crafting the Copper upgrade. Put a copper block between two plain AE2 Inscribers, place the processors above and below the block, and fill the four corners with copper ingots. Iron also uses Calculation Processors. Gold and Diamond use Logic Processors. Emerald and higher tiers use Engineering Processors.

Connect AE power on a non-front face or supply FE. Insert a Logic Press and gold ingots to print your first pair of circuits. **Shift + right-click** with Acceleration Cards to install them. Right-click with an AE2 quartz wrench to rotate the Inscriber. **Shift + right-click** with the wrench to return it, its cards and its contents to your inventory.

| Tier | Crafts per batch | Card slots | Ticks per cycle with all cards |
|---|---:|---:|---:|
| Copper | 2 | 4 | 21 |
| Iron | 4 | 4 | 21 |
| Gold | 8 | 4 | 21 |
| Diamond | 16 | 4 | 21 |
| Emerald | 32 | 4 | 21 |
| Netherite | 64 | 4 | 21 |
| Allthemodium | 64 | 5 | 11 |
| Vibranium | 64 | 6 | 6 |
| Unobtainium | 64 | 7 | 3 |

These are default limits with sufficient power, ingredients and output space. Each batch runs one recipe. [See the full lineup](docs/images/lineup.png) or read the [Inscriber guide](docs/Inscribers.md) for crafting costs, press behavior, ME automation and measured energy use.

## Modpack customization

Edit `config/ae2compression-common.toml` after the first launch. Distribute matching settings to clients and servers, then restart both. Each tier has its own switches for machine availability and built-in crafting, plus settings specific to each machine.

| Default Netherite • 4 slots | Custom Unobtainium • 20 slots |
|---|---|
| ![Four Acceleration Card slots](docs/images/panel-4.png) | ![Twenty slots across three columns beside JEI](docs/images/panel-20.png) |

[Configuration reference](docs/Configuration.md) covers tier settings, ranges, examples and panel layouts. [Recipe customization](docs/KubeJS.md) lists the registry IDs and shows how to edit, remove, replace or add recipes using KubeJS or datapacks.

## Development and licensing

[Build from source and run the test suites](docs/Building.md). The standalone JAR contains the addon and notices. Install dependencies separately.

Original contributions are dedicated under [CC0 1.0](LICENSE). You can fork, redistribute and maintain that work without attribution. Third-party rights remain with their owners. See [licenses and credits](THIRD_PARTY.md) before redistribution.

The banner and screenshots use a staged Minecraft world. AE2 artwork © Ridanisaurus Rid and AlgorithmX2 et al., [CC BY-NC-SA 3.0](https://creativecommons.org/licenses/by-nc-sa/3.0/), with frame recoloring and interface accents. Minecraft belongs to Mojang and Microsoft. This independent addon is unofficial and has no affiliation with Mojang, Microsoft or the AE2 team.
