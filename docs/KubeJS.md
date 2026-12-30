# Custom crafting recipes

[Home](../README.md) / [Inscribers](Inscribers.md) / [Configuration](Configuration.md) / [KubeJS](KubeJS.md)

## KubeJS and datapacks

The item, block and default crafting recipe share each ID. In each family the last three tiers require Allthemodium.

### Controllers and cables

Controller IDs use `ae2compression:<tier>_controller`. Cable IDs use `ae2compression:<tier>_<color>_<smart_or_covered>_dense_cable`. Use `fluix` for uncolored cable and Minecraft's dye names for colored cables. The bulk upgrade has the same ID as its output. The dye recipe starts with `dye/` and the cleaning recipe starts with `clean/` followed by the Fluix cable ID path.

```js
ServerEvents.recipes(event => {
  event.replaceInput({id: 'ae2compression:copper_controller'}, 'minecraft:copper_ingot', 'minecraft:quartz')
  event.replaceInput({id: 'ae2compression:copper_red_smart_dense_cable'}, 'minecraft:copper_block', 'minecraft:quartz_block')
})
```

These edits keep the two standard Controllers and eight standard red Dense Smart Cables in the respective recipes. To change the color recipes separately, target IDs such as `ae2compression:dye/copper_red_smart_dense_cable` or `ae2compression:clean/copper_fluix_smart_dense_cable`.

### Additional machines

Use `ae2compression:<tier>_<family>` for blocks, items and built-in recipes. The tier names are `copper`, `iron`, `gold`, `diamond`, `emerald`, `netherite`, `allthemodium`, `vibranium` and `unobtainium`.

| Family | Example ID |
|---|---|
| ME Drive | `ae2compression:copper_drive` |
| Molecular Assembler | `ae2compression:iron_molecular_assembler` |
| ME IO Port | `ae2compression:gold_io_port` |
| Growth Accelerator | `ae2compression:diamond_growth_accelerator` |
| Charger | `ae2compression:emerald_charger` |
| Wireless Access Point | `ae2compression:netherite_wireless_access_point` |
| Crafting Co-Processing Unit | `ae2compression:unobtainium_crafting_accelerator` |
| Energy Cell | `ae2compression:copper_dense_energy_cell` |
| Vibration Chamber | `ae2compression:vibranium_vibration_chamber` |
| Crystal Resonance Generator | `ae2compression:allthemodium_crystal_resonance_generator` |

Copper Energy Cells require two empty `ae2:dense_energy_cell` items. The strict ingredient prevents recipes from consuming a charged cell.

This example changes the six copper ingots on the ten Copper recipes below and preserves the center copper block and both strict machine ingredients.

```js
ServerEvents.recipes(event => {
  const families = ['drive', 'molecular_assembler', 'io_port', 'charger', 'growth_accelerator', 'wireless_access_point',
    'crafting_accelerator', 'dense_energy_cell', 'vibration_chamber', 'crystal_resonance_generator']
  families.forEach(machine => {
    event.replaceInput({id: 'ae2compression:copper_' + machine}, 'minecraft:copper_ingot', 'minecraft:quartz')
  })
})
```

### ME Interfaces

```text
ae2compression:copper_interface
ae2compression:iron_interface
ae2compression:gold_interface
ae2compression:diamond_interface
ae2compression:emerald_interface
ae2compression:netherite_interface
ae2compression:allthemodium_interface
ae2compression:vibranium_interface
ae2compression:unobtainium_interface
```

Change the six copper ingots while retaining the copper block in the center and one plain ME Interface on each side.

```js
ServerEvents.recipes(event => {
  event.replaceInput({id: 'ae2compression:copper_interface'}, 'minecraft:copper_ingot', 'minecraft:quartz')
})
```

### Pattern Providers

```text
ae2compression:copper_pattern_provider
ae2compression:iron_pattern_provider
ae2compression:gold_pattern_provider
ae2compression:diamond_pattern_provider
ae2compression:emerald_pattern_provider
ae2compression:netherite_pattern_provider
ae2compression:allthemodium_pattern_provider
ae2compression:vibranium_pattern_provider
ae2compression:unobtainium_pattern_provider
```

This example changes the six Copper recipe ingots to quartz and preserves both strict AE2 Pattern Provider ingredients.

```js
ServerEvents.recipes(event => {
  event.replaceInput({id: 'ae2compression:copper_pattern_provider'}, 'minecraft:copper_ingot', 'minecraft:quartz')
})
```

### Inscribers

```text
ae2compression:copper_inscriber
ae2compression:iron_inscriber
ae2compression:gold_inscriber
ae2compression:diamond_inscriber
ae2compression:emerald_inscriber
ae2compression:netherite_inscriber
ae2compression:allthemodium_inscriber
ae2compression:vibranium_inscriber
ae2compression:unobtainium_inscriber
```

Use [KubeJS recipe events](https://kubejs.com/wiki/tutorials/recipes) in `kubejs/server_scripts/inscribers.js`. KubeJS is optional. The addon supplies vanilla shaped recipes with NeoForge load conditions. You can also override the JSON under `data/ae2compression/recipe/` in a datapack. The following independent examples illustrate changing a material, removing a recipe, adding an alternative and replacing an existing ID. Choose the examples that fit your progression.

```js
ServerEvents.recipes(event => {
  event.replaceInput({id: 'ae2compression:copper_inscriber'}, 'minecraft:copper_ingot', 'minecraft:quartz')
  // From beta.6, change both processors independently of the four corner ingredients.
  event.replaceInput({id: 'ae2compression:copper_inscriber'}, 'ae2:calculation_processor', 'ae2:logic_processor')
  event.remove({id: 'ae2compression:iron_inscriber'})
  event.shaped('ae2compression:iron_inscriber', ['III', 'IBI', 'III'], {
    I: 'minecraft:iron_ingot', B: 'minecraft:iron_block'
  }).id('kubejs:alternative_iron_inscriber')

  if (Platform.isLoaded('allthemodium')) {
    const id = 'ae2compression:vibranium_inscriber'
    event.remove({id: id})
    event.shaped(id, ['VVV', 'VNV', 'VVV'], {
      V: 'allthemodium:vibranium_ingot', N: 'minecraft:nether_star'
    }).id(id)
  }
})
```

Use `/reload` after server script edits. Keep the supplied recipe enabled when editing its inputs. To change only the material cost, target the ingot or block with `replaceInput`. This retains strict matching on the previous machine. If writing a new recipe that consumes machines, preserve the original `neoforge:components` ingredient with `strict: true` and empty `components` via JSON or `event.custom` to avoid consuming customized machines.
