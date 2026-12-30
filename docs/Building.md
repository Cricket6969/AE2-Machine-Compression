# Building and testing

`src/main/java/dev/ae2compression` contains registration, placement, AE2 grid power, inventory routing, batch state, menu, client rendering and optional JEI integration. `src/main/resources` holds the model references and platen, atlas definition, English strings, blockstates, recipes, loot and tags. The screen uses the installed AE2 background, controls and upgrade panel texture. Each machine inherits its corresponding AE2 geometry. Interfaces use AE2 stocking logic and pair each visible request with its storage slot. A client sprite source shades selected frame pixels using the AE2 19.2.20 texture layout. Packs that remap those UVs may move the accents. No AE2 textures are redistributed. One mixin in the Pattern Access Terminal splits updates above AE2's 128-entry packet limit into standard full and incremental messages. The native Pattern Provider block, logic, menu and screen supply the behavior, layout and controls. The addon tints the installed provider frames. Its access transformer matches AE2's mutable slot coordinates for the 12-column menu. The smoke harness checks for overlapping slots and clicks through to the final page. Use `smokeClient -Pjei -Patm` to check the compact layout and add `-Ppanels` for the taller layout with a two-slot final page. The standalone build excludes `src/gametest`, `src/packtest`, `src/verification`, `src/smoke` and their fixtures.

## Build a standalone JAR

Clone this repository and open PowerShell in its root on Windows. Use a Java 21 JDK with `JAVA_HOME` set. The script can also use an Eclipse Adoptium 21 JDK cached by Gradle. The included Gradle 9.1.0 wrapper uses ModDevGradle 2.0.148. The first run requires internet access.

```powershell
.\dev.ps1 build
```

Find the standalone addon in `build/libs/`. The script downloads AE2, GuideME, JEI and Mezz Config to ignored `libs/` and checks their SHA-256 hashes. The same addon JAR works with or without Allthemodium.

## Run development profiles

For `-Patm` only, download [Allthemodium 3.2.1](https://www.curseforge.com/minecraft/mc-mods/allthemodium/files) to `libs/allthemodium-3.2.1_mc_1.21.1.jar`. The script fetches GeckoLib. If you already keep the exact AE2 or Allthemodium JARs in `../Original_Mods/`, those copies take precedence. The pack profile also fetches KubeJS, Rhino and Better Advanced Tooltips. Keep dependency JARs out of commits.

```powershell
.\dev.ps1 runGameTestServer
.\dev.ps1 smokeClient
.\dev.ps1 smokeClient -Pjei
.\dev.ps1 runGameTestServer -Patm
.\dev.ps1 runGameTestServer -Patm -PpackTest
.\dev.ps1 smokeClient -Pjei -Patm
.\dev.ps1 smokeClient -Pjei -Patm -Ppanels
.\dev.ps1 runClient -Pjei -Patm
```

Run these commands separately. Only launch a client when Minecraft is closed. Omit `-Patm` to use the six-tier profile. Omit `-Pjei` from `runClient` to play without JEI. The GameTest server uses `build/gameTestRun`. The smoke client creates a disposable flat world in `build/smokeRun`, verifies models, menu and live press synchronization and exits. `build/inscriber.png` is a sample menu populated by the harness. `build/machines.png` shows the six base Inscribers in the disposable test world.

The optional profile uses `build/atmGameTestRun` and `build/atmSmokeRun`. See `build/machines-atm.png` for all nine Inscribers and `build/unobtainium_inscriber.png` for the seven-card menu.

The panel profile stages the in-game gallery in a disposable world in `build/panelRun`. It writes `lineup.png`, `metals.png`, `alloys.png`, `providers.png`, `interfaces.png`, `interface-alloys.png`, `machine-families.png`, `network-tiers.png`, `processing-tiers.png`, `provider-*.png`, `live-*.png` and `panel-*.png` under `build/`. Interactive clients use `run/` or `run-atm/`. Keep play saves separate from test output.

For a focused 1536 × 864 network gallery, run `.\dev.ps1 smokeClient -Pjei -Patm -Ppanels -Pcables`. The client checks the baked jacket geometry and facade clearance, then verifies five measured loads. See `build/cable-*.png`. Run the full panel profile for Creative tab and GUI checks.

## Release checks

Run the following checks separately. The first command compiles the client harness without opening Minecraft. The load test runs 500 Netherite Inscribers through five full batches each. It checks every machine's input, output and power use. The normal suite runs the same test with eight Inscribers. Game ticks measure processing behavior here. They do not predict frame rate or real-world server performance.

```powershell
.\dev.ps1 checkSmoke -Pjei -Patm
.\dev.ps1 runGameTestServer -Pstress
.\dev.ps1 runGameTestServer -Patm -Pstress -Pcompat
```

The optional `-Pcompat` profile loads extra JARs from `build/compat`. Supply trusted server-compatible mods and their dependencies there before running it. Exclude duplicates of the profile dependencies and of this addon. The profile uses `build/compatRun` or `build/compatJarRun` for packaged checks. Inspect the mod list and startup errors as well as the test result. The ordinary and KubeJS suites compile to separate directories so switching profiles cannot leave the other suite's classes behind.

### Testing an upgrade

Build the candidate first. Put a previous standalone release in `build/libs` and adjust both filenames as needed. The first run writes a fresh test fixture to `build/legacyRun/machines.nbt`. The second loads it with the candidate. Repeat the pair for another release. Both runs use a separate test mod and load the addon from the specified JAR. Keep the quotes around the Gradle properties in PowerShell.

```powershell
.\dev.ps1 build
.\dev.ps1 runGameTestServer '-PverifyJar=build/libs/ae2compression-1.6.0-beta.2.jar' -PwriteLegacy
.\dev.ps1 runGameTestServer '-PverifyJar=build/libs/ae2compression-1.6.0-beta.5.jar'
```

The fixture covers Inscriber inputs and upgrades, pattern 108 and Interface request and stock slot 27. For versions with Drives it also checks a filled cell in bay 70, Drive priority and Energy Cell charge. This tests block data across versions without opening a player world. A second check changes a recipe during a power pause using a server resource reload. The two inputs must survive, progress must reset and only the four replacement items may appear.

## Maintaining the additional families

The project includes generated JSON. Gradle builds directly from these files. If you change the machine list, model references or upgrade templates, run `node tools/machine-resources.mjs` from the project root and review the diff. The machine generator uses Pattern Provider recipes as templates for ME Interfaces and ten other families. It also builds the controller and cable translations and pickaxe tags. Run `node tools/controller-resources.mjs` to update the controller models, drops and upgrade recipes and `node tools/cable-resources.mjs` to regenerate the cable items and recipes. The two optional client profiles check block and item models and the ordering of all enabled tiers.

## Verification and limitations

The Allthemodium test client logs missing models for two optional Lootr blocks (suspicious clay and suspicious soul sand). The addon machine models load in this profile.

* All eight pack tests passed with KubeJS NeoForge 2101.7.2-build.381, Rhino 2101.2.8-build.91 and Better Advanced Tooltips 2101.1.0-build.5. The isolated `build/packTestRun` profile loads fixtures from `src/packtest`, tests invalid values and balance changes, modifies strict recipes for all fourteen machine families and a bulk cable upgrade, removes a recipe, replaces a recipe under its original ID and adds alternatives for all nine Inscribers. Its example costs are test inputs only.
* All 55 headless GameTests passed in the base and Allthemodium profiles without JEI. Tooltip tests inspect every tier and cable color. The pack profile also checks custom ratings, including channel limits in default, triple and unlimited modes when run with those AE2 settings. The wrench tests cover all fourteen machine families, plus Inscriber rotation and dismantling before and after the output appears. Growth checks verify per-tick scheduling, power use and capacity. The tests also cover native card insertion with both hands, incompatible cards, excess cards, active locks, toolbar input limits, progression, upgrades, loot, native timing and energy parity, partial batches and power, reversed PRESS inputs, output limits, component-sensitive datapack results, the name press, interruption, save/load, pre- and post-commit breaks, 24 orientations, sided export and three ME crafting requests including one from a provider's last slot. The tests also check provider crafting costs, save/load, returns and pattern recovery after reducing capacity. An Interface test checks first and last requests, refill and restoration after a capacity reduction. Two simultaneous menus check independent paging and shift-click destinations. The new family tests cover pickaxe tags, progressive crafting, drops, powered assembly, IO Port transfers, Drive paging and cell recovery, batch and tool charging, growth attempts, wireless booster limits and linking a native Wireless Terminal. The crafting and power checks cover a mixed crafting CPU, cell charge and dismantling, passive generator selection and failover, fuel conservation, card effects, automation and sustained output. A separate test encodes and decodes full and incremental terminal updates at 252 patterns.
* For beta.5 the client harness compiled with JEI and Allthemodium. The new tooltip checks ran headlessly. In an earlier beta, the base client without JEI and the Allthemodium client with JEI verified the Creative tab title, icon and ordered entries as well as live menu and press synchronization. The JEI run verified 432 upgrade recipes, nine Inscriber catalysts, 15 Inscriber recipes, ten Charger catalysts and three charging recipes. The client checks charged cell item models, connected CPU models and chamber card slots. Expanded menu checks verify that visible slots fit on screen without overlap. The Interface checks cycle layouts across tiers and edit the last request on a partial page. The smoke harness checks all 24 orientations and a real unload/reload of a distant chunk before and after the output was removed.
* Network tests exercise mixed controller assemblies, invalid shape recovery, per-face limits, a loaded ME P2P pair linked by a Memory Card, changes in downstream capacity, color isolation, facade clearance, cable drops and a save/load round trip. The isolated pack suite passed in DEFAULT, X2, X3, X4 and INFINITE channel modes. Jade overlays still need a visual check.
* Two simulated players open independent menus on one Inscriber. The test serializes vanilla menu packets, checks settings and processing locks, then lets a pipe take 11 of 37 prints before both viewers shift-click the output. It verifies all 37 prints and the remaining cards. A second test replaces a machine while both menus are open. Real client prediction, latency, disconnects and rendering still need a two-client session on a dedicated server. Repeat the 37-print test, disconnect one player mid-batch and check inventory totals after reconnecting.
* The title-screen sample screenshot is independent of the in-world checks. The production launcher was checked with Gradle's dry run. No files are installed into existing player modpacks.
