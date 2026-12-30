ServerEvents.recipes(event => {
  event.replaceInput({id: 'ae2compression:copper_inscriber'}, 'minecraft:copper_ingot', 'minecraft:quartz')
  event.replaceInput({id: 'ae2compression:copper_inscriber'}, 'ae2:calculation_processor', 'ae2:logic_processor')
  event.remove({id: 'ae2compression:iron_inscriber'})
  event.replaceInput({id: 'ae2compression:copper_pattern_provider'}, 'minecraft:copper_ingot', 'minecraft:quartz')
  event.replaceInput({id: 'ae2compression:copper_interface'}, 'minecraft:copper_ingot', 'minecraft:quartz')
  event.replaceInput({id: 'ae2compression:copper_controller'}, 'minecraft:copper_ingot', 'minecraft:quartz')
  event.replaceInput({id: 'ae2compression:copper_red_smart_dense_cable'}, 'minecraft:copper_block', 'minecraft:quartz_block')
  const families = ['drive', 'molecular_assembler', 'io_port', 'charger', 'growth_accelerator', 'wireless_access_point',
    'crafting_accelerator', 'dense_energy_cell', 'vibration_chamber', 'crystal_resonance_generator']
  families.forEach(machine => {
    event.replaceInput({id: 'ae2compression:copper_' + machine}, 'minecraft:copper_ingot', 'minecraft:quartz')
  })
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
