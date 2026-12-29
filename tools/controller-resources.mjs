// Run from the project root. Installed AE2 provides geometry and animated light overlays.
// Model textures are resolved by InscriberSprites from the active resource pack.
import { readFileSync, writeFileSync } from 'node:fs'

const assets = 'src/main/resources/assets/ae2compression/'
const data = 'src/main/resources/data/ae2compression/'
const write = (file, value) => writeFileSync(file, JSON.stringify(value, null, 2) + '\n')
const tiers = ['copper','iron','gold','diamond','emerald','netherite','allthemodium','vibranium','unobtainium']

for (const tier of tiers) {
  const id = tier + '_controller'
  const base = 'ae2compression:block/' + id
  const variants = {}
  const model = (name, parent, textures, cutout = false) => {
    write(assets+'models/block/'+id+name+'.json', {
      parent:'ae2:block/controller/controller_'+parent, textures:{particle:base,...textures},
      ...cutout && {render_type:'minecraft:cutout'}
    })
    return base+name
  }

  for (const state of ['offline','online','conflicted']) {
    const powered = state !== 'offline'
    const suffix = powered ? '_'+state : ''
    const block = model(suffix, 'block_'+state, powered ? {block:base+'_powered'} : {all:base}, powered)
    const column = model('_column'+suffix, 'column_'+state, powered
      ? {block:base+'_column_powered'} : {side:base+'_column',end:base}, powered)
    variants['state='+state+',type=block'] = {model:block}
    variants['state='+state+',type=column_x'] = {model:column,x:90,y:90}
    variants['state='+state+',type=column_y'] = {model:column}
    variants['state='+state+',type=column_z'] = {model:column,x:90}
  }
  for (const type of ['inside_a','inside_b']) {
    const normal = model('_'+type, type, {all:base+'_'+type})
    const conflict = model('_'+type+'_conflicted', type+'_conflicted', {block:base+'_'+type+'_powered'}, true)
    variants['state=offline,type='+type] = {model:normal}
    variants['state=online,type='+type] = {model:normal}
    variants['state=conflicted,type='+type] = {model:conflict}
  }

  write(assets+'blockstates/'+id+'.json', {variants})
  write(assets+'models/item/'+id+'.json', {parent:base})
  for (const folder of ['recipe/','loot_table/blocks/']) {
    const source = readFileSync(data+folder+tier+'_pattern_provider.json','utf8')
    write(data+folder+id+'.json', JSON.parse(source.replaceAll('pattern_provider','controller')))
  }
}
