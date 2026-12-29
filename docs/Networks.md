# ME Controllers and dense cable gallery

[Home](../README.md) · [Configuration](Configuration.md#network-infrastructure) · [KubeJS](KubeJS.md#controllers-and-cables)

![Original AE2 through Unobtainium, all in Fluix](images/cable-lineup.png)

The leftmost run uses an original AE2 Controller, Dense Smart Cable and ME Drive. The other nine show the upgrades in crafting order. The material trim identifies each tier, while the insulation color determines which cables can connect.

| Tier | Channels per face or dense cable | Cable width in model pixels |
|---|---:|---:|
| Original AE2 | 32 | 10 |
| Copper | 36 | 10.5 |
| Iron | 40 | 11 |
| Gold | 44 | 11.5 |
| Diamond | 48 | 12 |
| Emerald | 52 | 12.5 |
| Netherite | 56 | 13 |
| Allthemodium | 60 | 14 |
| Vibranium | 64 | 14.5 |
| Unobtainium | 68 | 15 |

The last three tiers require Allthemodium. All values assume default channel mode. With the optional tiers installed, the machines tab has 126 entries and the cables tab has 306. The base install has 84 and 204 respectively.

## Mixing materials

![Unobtainium, Vibranium and Allthemodium up close](images/cable-close.png)

Combine native and upgraded controllers in the same valid AE2 multiblock. Replace individual blocks where you need more channels. Each exposed face has its own capacity. Adjacent controllers still count toward the same AE2 shape and size rules.

![Copper, Diamond and Unobtainium cables with junctions and a covered branch](images/cable-junctions.png)

For a single route, the lowest capacity along the way limits downstream channels. In a network with several routes, AE2 chooses paths. A standard 8-channel spur still limits devices connected through that spur. An ordinary dense cable still carries 32.

![Diamond to Unobtainium transition](images/cable-reducers.png)

The larger cable adds a short collar where adjacent dense cables change diameter. It requires no additional parts. The selection box uses the local cable width at these transitions.

## Reading Smart Cables

![Five Smart Cables connected to increasing numbers of drives](images/cable-load.png)

These five Unobtainium Smart Cables carry **0, 17, 34, 51 and 68 channels** from left to right. The gallery connects each cable to a separate bank of ME Drives above the ceiling. The server verifies each load before the screenshot. The markings follow AE2's proportional Smart Cable display.

Keep using standard ME P2P tunnels. Connect the input face to the controller or feed cable, link the output using the same Memory Card and use an adequately rated cable on the receiving side. Both outward faces adapt to their physical connections. The carrier network still powers the tunnels and supplies their own channels. Branches share the input limit.

## Colors and facades

![Sixteen dyed Unobtainium runs, Covered above and Smart below](images/cable-colors.png)

Every tier includes Fluix and all sixteen dye colors in both Dense Covered and Dense Smart styles. Fluix connects across colors. Different dye colors keep adjacent runs apart even when the tiers match. Eight matching Fluix cables around one dye yield eight colored cables. Use the standard AE2 color-removal ingredient to clean a dyed cable.

![Iron facades on maximum-width Unobtainium cables](images/cable-facades.png)

Unobtainium leaves half a model pixel on either side. An installed facade needs additional space, so the cable recedes to an inset of 1.05 pixels on that face only. Both the model and collision shape adjust.

![Cable Creative inventory in the six-tier client](images/cables-creative.png)
