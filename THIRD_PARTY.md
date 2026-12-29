# Scope of CC0 and third-party notices

The contributors dedicate their original work on AE2 Machine Compression to the public domain under [CC0 1.0 Universal](LICENSE), to the extent they hold rights and the law permits. This covers the original code, documentation, tests, configuration and original content of resource files. No attribution, permission or fee is requested for that work, including commercial reuse. CC0 leaves patent, trademark and third-party rights unaffected.

The dedication excludes third-party material. Keep the notices and licenses applicable to any material you redistribute. Modpack authors should check the terms of each included mod and the [Minecraft EULA](https://www.minecraft.net/en-us/eula) separately. Permission for this addon's original work alone cannot authorize sales of Minecraft mods or commercial use of independently licensed assets.

## Applied Energistics 2

This addon uses Applied Energistics 2 (AE2) 19.2.20 as a separately installed library. [Upstream licensing and credits](https://github.com/AppliedEnergistics/Applied-Energistics-2/blob/neoforge/v19.2.20/README.md#license) distinguish the following works.

* **API** © 2013–2020 AlgorithmX2 et al. [MIT license and notice](LICENSES/AE2-API-MIT.txt).
* **Implementation** © 2013–2020 AlgorithmX2 et al. Other files carry their own credits, including [UpgradesPanel](https://github.com/AppliedEnergistics/Applied-Energistics-2/blob/neoforge/v19.2.20/src/main/java/appeng/client/gui/widgets/UpgradesPanel.java) © 2021 TeamAppliedEnergistics. AE2 and its use are covered by the [GNU LGPL v3 and incorporated GPL v3](LICENSES/AE2-LGPL-3.0-and-GPL-3.0.txt), with later versions permitted where specified upstream. [Corresponding upstream source](https://github.com/AppliedEnergistics/Applied-Energistics-2/tree/neoforge/v19.2.20). The addon loads AE2 through NeoForge. No restriction is imposed on replacing the library with an interface-compatible modified build, modifying it or reverse engineering to debug those modifications. The declared version must satisfy the loader's dependency check.
* **Textures and models** © 2020 [Ridanisaurus Rid](https://github.com/Ridanisaurus/), © 2013–2020 AlgorithmX2 et al. [Creative Commons Attribution–NonCommercial–ShareAlike 3.0 Unported](https://creativecommons.org/licenses/by-nc-sa/3.0/). [Original AE2 assets](https://github.com/AppliedEnergistics/Applied-Energistics-2/tree/neoforge/v19.2.20/src/main/resources/assets/ae2). The addon references AE2's Inscriber, ME Interface, Pattern Provider, ME Drive, Molecular Assembler, ME IO Port, Growth Accelerator, Charger, Wireless Access Point, Crafting Co-Processing Unit, Dense Energy Cell, Vibration Chamber, Crystal Resonance Generator, ME Controller and dense cable models, interfaces, textures, icons and extra panels. It recolors selected frame pixels at runtime, adjusts dense cable geometry and adds material trim. Cable items also reference material block textures supplied by Minecraft and the optional Allthemodium mod. AE2 artwork and adaptations of that artwork remain under the artwork license. Redistribution of adapted AE2 art under that license requires credit, a license link, identification of changes, noncommercial use and share-alike terms. A replacement resource pack may have different rights holders and terms.
* **Text and translations** are identified as CC0 by the upstream project.

The standalone addon does not package AE2's classes, models, textures or sounds. The model parent references, sprite generation code and texture identifiers in this project do not transfer rights in the referenced artwork. Screenshots depicting third-party art are outside the addon's CC0 dedication. The addon is independent of the upstream projects.

## Other separate dependencies

These components are installed separately or used by the build and tests. The addon JAR does not include them. Licenses below refer to the tested versions. See each component's own distribution for its full terms and embedded notices.

| Component | Role and terms |
|---|---|
| Minecraft Java Edition 1.21.1 | Game, [Minecraft EULA](https://www.minecraft.net/en-us/eula) and [usage guidelines](https://www.minecraft.net/en-us/usage-guidelines) |
| NeoForge 21.1.265 | Loader and APIs, GNU LGPL v2.1 |
| [GuideME 21.1.22](https://github.com/AppliedEnergistics/GuideME/tree/v21.1.22#license) | Guide integration, LGPL v3, with separately licensed embedded libraries |
| Allthemodium 3.2.1 | Optional tier integration, All Rights Reserved. Its ingot colors inform the accent palette. No ingot textures are distributed. |
| GeckoLib 4.9.6 | Optional profile, MIT |
| JEI 19.76.1.484 and Mezz Config 0.7.6 | Optional recipe viewer integration and support library, MIT |
| KubeJS 2101.7.2-build.381, Rhino 2101.2.8-build.91 and Better Advanced Tooltips 2101.1.0-build.5 | Isolated test profile, LGPL v3, MPL 2.0 and MIT respectively |

## Gradle wrapper in the source repository

The Gradle 9.1.0 wrapper files `gradlew`, `gradlew.bat` and `gradle/wrapper/gradle-wrapper.jar` are distributed under [Apache License 2.0](LICENSES/Apache-2.0.txt). Retain the script copyright headers, embedded license and applicable [Gradle distribution notices](LICENSES/Gradle-NOTICE.txt). The full Gradle distribution and its plugins are separate build tools.
