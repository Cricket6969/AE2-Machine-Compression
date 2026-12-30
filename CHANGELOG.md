# Changelog

## 1.6.0-beta.6

![The nine upgraded Inscribers from Copper through Unobtainium.](docs/images/lineup.png)

### Inscriber crafting

* Each Inscriber upgrade now uses two finished processors, one above the material block and one below. Copper and Iron require Calculation Processors, Gold and Diamond require Logic Processors, and Emerald through Unobtainium require Engineering Processors.
* The four corners still use the tier material. The two previous-tier Inscribers stay on the left and right. The original AE2 recipe and existing machines are unchanged.
* Re-encode any Inscriber upgrade patterns that use the old recipes. [See the crafting grid](docs/Inscribers.md#upgrades-and-handling).

## 1.6.0-beta.5

![Release illustration of a workshop robot inspecting an Unobtainium Inscriber and its 64-operation batch tooltip.](docs/images/machine-tooltips.png)

### Machine and cable tooltips

* Hover over a tiered machine to compare Inscriber and Charger batch sizes, Growth Accelerator attempts, co-processing threads, Pattern Provider storage, Interface requests or Drive cell slots.
* Crystal Resonance Generators show their active output in AE/t. Vibration Chambers show peak AE/t before upgrades.
* Controllers show channels per face. Smart and covered dense cables show capacity in every color, including fluix. Both follow the configured AE2 channel mode.
* Ratings use the local common settings. Keep the client and server configurations in sync for accurate tooltips. This update leaves machine balance, recipes and saved data unchanged.

## 1.6.0-beta.4

![A little workshop robot holds a quartz wrench beside a crystal farm and an Inscriber.](docs/images/growth-and-wrenches.png)

### Growth and wrench support

- Fixed Shift + right-click dismantling of upgraded Inscribers through AE2's wrench handler. The machine returns its cards, remaining inputs and any finished outputs.
- Growth Accelerators now spread attempts across the AE2 growth interval. The new defaults are 2×, 3×, 4×, 6×, 8×, 12×, 16×, 24× and 32× in tier order. Existing configuration values are preserved. See [updating an existing pack](docs/Configuration.md#growth-accelerators).
- Added per-tier `bufferAE` for Growth Accelerators. The default automatically sizes the local buffer for 200 ticks of operation. The ME grid still pays the configured running cost directly.

### Stability fixes since beta.2

- Fixed an AE2 move-region action that could empty the wrong Pattern Provider page after switching pages. Paged menus also ignore out-of-range shift-clicks.
- Stopped removed Inscribers from accepting power or advertising inputs. Removed Chargers reject automation transfers.
- Protected Inscriber auto-export against a second extraction from a neighbor during the same transfer. Partial transfers leave the remainder available.
- Reused AE2's cached Acceleration Card count during processing. Timing and energy costs are unchanged.
- Added headless checks for simultaneous viewers, stale actions, 500-machine loads, live recipe replacement and upgrades from packaged releases. Separated KubeJS and standard test outputs.

## 1.6.0-beta.2

- Added ME Controllers with 36–68 channels per face, mixed-tier multiblocks and per-tier idle power settings.
- Added Dense Smart and Dense Covered cables in 17 colors per tier, with connected material trim, graduated widths up to 15 × 15, transitions between tiers and facade clearance.
- Added a cable Creative tab and eight-for-eight upgrades. Dyeing, cleaning and in-world recoloring preserve the cable tier.
- Extended standard ME P2P tunnels to carry upgraded channels based on the attached controller and cables. Memory Cards work as usual.

### Other additions since 1.5.0-beta.1

- Updated ME Interfaces to require two previous-tier machines, one matching storage block and six ingots or gems. The ten new families use this same progression.
- Added ME Drives, Molecular Assemblers, ME IO Ports, Growth Accelerators, Chargers and Wireless Access Points. Each has six base tiers and three optional Allthemodium tiers.
- Added Crafting Co-Processing Units with 2–16 additional parallel operations per block, plus Energy Cells, fuel-efficient Vibration Chambers and Crystal Resonance Generators. The strongest passive generator supplies the network.
- Added paged storage for up to 100 cells, expanded upgrade panels, batch charging and additional Wireless Booster slots.
- Added per-tier configuration and progressive crafting recipes for all ten new families. JEI now displays AE2 charging recipes with the original and upgraded Chargers.
- Added in-game galleries and automated checks for crafting, storage, energy, terminal linking, recipe edits and menu layouts.

## 1.5.0-beta.1

- Added full-block ME Interfaces with 12–36 requests, three more per tier. A shared client preference selects 12, 18 or 36 requests per page. Every page remains active.
- Added per-tier Interface availability, crafting and request capacity settings.
- Added six full-block Pattern Providers and three optional Allthemodium tiers. Each upgrade requires two plain providers of the preceding tier.
- Added per-tier pattern capacity, availability and recipe settings. The native menu displays up to 72 patterns per page and keeps all nine return slots accessible.
- Split oversized Pattern Access Terminal updates into standard AE2 messages so full inventories above 128 patterns can synchronize.

## 1.4.0-beta.3

First public beta for Minecraft 1.21.1 on NeoForge. This release introduces configurable machine tiers for Applied Energistics 2, starting with Inscribers.

### Machines

- Copper through Netherite process 2, 4, 8, 16, 32 and 64 crafts per batch using AE2's loaded recipes.
- Allthemodium, Vibranium and Unobtainium unlock five, six and seven Acceleration Card slots when Allthemodium is installed. Extra cards shorten the full cycle.
- Material accents distinguish tiers in the world and menu. The Creative tab lists available machines in progression order.
- Install cards with Shift + right-click. Connect AE or FE power, choose shared or separate inputs, set input limits and enable auto-export for automation.

### Modpacks

- Configure availability, crafting, throughput, card capacity, power and export timing per tier in `ae2compression-common.toml`.
- Upgrade panels support 0–252 cards, eight slots per column and paging for narrow screens. Surplus cards stay removable when capacity decreases.
- Standard shaped crafting recipes support KubeJS and datapack changes. JEI integration is optional.

### Compatibility

Requires Java 21, NeoForge 21.1.265 or later in the 21.1 series, AE2 19.2.20 and GuideME. See the [installation guide](README.md#installation) for optional mods and [verification notes](docs/Building.md#verification-and-limitations) for test coverage and limitations.
