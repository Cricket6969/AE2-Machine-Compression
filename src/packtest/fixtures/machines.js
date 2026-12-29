ServerEvents.recipes(event => {
  event.replaceInput({id: 'ae2compression:copper_inscriber'}, 'minecraft:copper_ingot', 'minecraft:quartz')
  event.remove({id: 'ae2compression:iron_inscriber'})
  event.replaceInput({id: 'ae2compression:copper_pattern_provider'}, 'minecraft:copper_ingot', 'minecraft:quartz')
  event.replaceInput({id: 'ae2compression:copper_interface'}, 'minecraft:copper_ingot', 'minecraft:quartz')
  const replacement = 'ae2compression:vibranium_inscriber'
  event.remove({id: replacement})
  event.shaped(replacement, ['XX'], {X: 'minecraft:emerald'}).id(replacement)
  const tiers = ['copper', 'iron', 'gold', 'diamond', 'emerald', 'netherite', 'allthemodium', 'vibranium', 'unobtainium']
  tiers.forEach((tier, i) => {
    const id = 'ae2compression:' + tier + '_inscriber'
    event.shaped(id, ['X'], {X: 'minecraft:' + ['stone', 'dirt', 'sand', 'gravel', 'granite', 'diorite', 'andesite', 'basalt', 'calcite'][i]})
      .id('kubejs:extra_' + tier)
  })
})
