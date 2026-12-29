# Changelog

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
