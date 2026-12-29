# Custom crafting recipes

[Home](../README.md) / [Inscribers](Inscribers.md) / [Configuration](Configuration.md) / [KubeJS](KubeJS.md)

## KubeJS and datapacks

The item, block and default crafting recipe share each ID. In each family the last three tiers require Allthemodium.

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

Change the eight surrounding ingredients while retaining the plain ME Interface in the center.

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
