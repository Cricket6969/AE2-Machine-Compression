![AE2 Machine Compression • Tiered upgrades for Applied Energistics 2](docs/images/banner.png)

# AE2 Machine Compression

Upgrade familiar Applied Energistics 2 machines to do more work in the same space. Each tier keeps the original machine's controls and adds a material accent. Pack authors can tune each tier independently.

**[Download 1.4.0-beta.3](https://github.com/Cricket6969/AE2-Machine-Compression/releases/download/v1.4.0-beta.3/ae2compression-1.4.0-beta.3.jar)** · [Release notes](CHANGELOG.md) · [Machine guide](docs/Inscribers.md) · [Configuration](docs/Configuration.md) · [KubeJS](docs/KubeJS.md) · [Build and test](docs/Building.md)

## Installation

1. Set up **Minecraft Java 1.21.1** with **Java 21** and [NeoForge](https://neoforged.net/) 21.1.265 or newer in the 21.1 series. The tested loader is 21.1.265.
2. Install [Applied Energistics 2 **19.2.20**](https://modrinth.com/mod/ae2/version/7Ac6mXbf) and its required [GuideME dependency](https://modrinth.com/mod/guideme/version/QeYKsstN) (tested with 21.1.22). The addon requires this exact AE2 version for its recipe matching.
3. Put the [standalone JAR](https://github.com/Cricket6969/AE2-Machine-Compression/releases/tag/v1.4.0-beta.3) alongside those mods in `mods/` on the client and server. Restart Minecraft. Look for the stacked copper, gold and diamond icon in Creative Mode.

| Optional integration | Tested versions | What it adds |
|---|---|---|
| [Allthemodium](https://www.curseforge.com/minecraft/mc-mods/allthemodium) | 3.2.1 with GeckoLib 4.9.6 | Three more machine tiers. Install on both sides and keep installed in worlds using these blocks. |
| [JEI](https://modrinth.com/mod/jei) | 19.76.1.484 with Mezz Config 0.7.6 | Browse crafting recipes and find compatible machines in AE2's Inscriber category. |
| [KubeJS](https://kubejs.com/) | NeoForge 2101.7.2-build.381 | Change crafting costs using standard server recipe events. |

## Machines

### Inscribers

| Copper through Netherite | Allthemodium, Vibranium and Unobtainium |
|---|---|
| ![Copper, Iron and Gold frame details](docs/images/metals.png) | ![Unobtainium, Vibranium and Allthemodium frame details](docs/images/alloys.png) |
| Each tier doubles the number of crafts per batch. | Each tier adds a card slot. Extra cards speed up both processing and the press stroke. |

To get started, put a copper block between two plain AE2 Inscribers in the middle row of a crafting grid. Fill both remaining rows with copper ingots. Connect AE power on a non-front face or supply FE. Insert a Logic Press and gold ingots to print your first pair of circuits. **Shift + right-click** with Acceleration Cards to install them.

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

Edit `config/ae2compression-common.toml` after the first launch. Distribute matching settings to clients and servers, then restart both. Each tier has its own switches for machine availability and built-in crafting, plus controls for batch size, card capacity, timing, power and export.

| Default Netherite • 4 slots | Custom Unobtainium • 20 slots |
|---|---|
| ![Four Acceleration Card slots](docs/images/panel-4.png) | ![Twenty slots across three columns beside JEI](docs/images/panel-20.png) |

[Configuration reference](docs/Configuration.md) covers all nine settings, ranges, examples and panel layouts. [Recipe customization](docs/KubeJS.md) lists the registry IDs and shows how to edit, remove, replace or add recipes using KubeJS or datapacks.

## Development and licensing

[Build from source and run the test suites](docs/Building.md). The standalone JAR contains the addon and notices. Install dependencies separately.

Original contributions are dedicated under [CC0 1.0](LICENSE). You can fork, redistribute and maintain that work without attribution. Third-party rights remain with their owners. See [licenses and credits](THIRD_PARTY.md) before redistribution.

The banner and screenshots use a staged Minecraft world. AE2 artwork © Ridanisaurus Rid and AlgorithmX2 et al., [CC BY-NC-SA 3.0](https://creativecommons.org/licenses/by-nc-sa/3.0/), with frame recoloring and interface accents. Minecraft belongs to Mojang and Microsoft. This independent addon is unofficial and has no affiliation with Mojang, Microsoft or the AE2 team.
