// Run from the project root with Node. Models reference the installed AE2, Minecraft and ATM texture packs.
import {mkdirSync, writeFileSync} from 'node:fs'
import {dirname} from 'node:path'

const tiers = ['copper','iron','gold','diamond','emerald','netherite','allthemodium','vibranium','unobtainium']
const widths = [10.5,11,11.5,12,12.5,13,14,14.5,15]
const dyes = ['white','light_gray','gray','black','lime','yellow','orange','brown',
  'red','pink','magenta','purple','blue','light_blue','cyan','green']
const mod = 'ae2compression:'
const models = 'src/main/resources/assets/ae2compression/models/item/'
const recipes = 'src/main/resources/data/ae2compression/recipe/'

function save(path, json) {
  mkdirSync(dirname(path), {recursive:true})
  writeFileSync(path, JSON.stringify(json, null, 2)+'\n')
}

// Share geometry across dyes. Keep the insulation and indicator artwork on the active pack's native UVs.
// The four metallic rails use the corresponding material block's texture without recoloring the network.
function cableModel(type, i) {
  const pole = widths[i]*.375
  const lo = 8-pole, hi = 8+pole
  const smart = type === 'smart'
  const elements = []
  function cuboid(from, to, tex, uv) {
    const faces = {}
    for (const [face, coords] of Object.entries(uv)) faces[face] = {uv:coords,texture:tex}
    elements.push({from,to,faces})
  }
  for (const channel of smart?[false,true]:[false]) {
    const end = channel?4:3
    cuboid([lo,lo,1.25],[hi,hi,14.75],channel?'#indicator':'#base',{
      north:[4,4,12,12], south:[12,4,4,12], up:[4,0,12,end], down:[4,16-end,12,16],
      east:[0,4,end,12], west:[16,4,16-end,12]
    })
  }
  for (const x of [lo,hi]) for (const y of [lo,hi]) {
    const a = x===lo?x-.2:x-1.1, b = y===lo?y-.2:y-1.1
    cuboid([a,b,1.2],[a+1.3,b+1.3,14.8],'#metal',{
      north:[2,2,6,6], south:[2,2,6,6], up:[1,1,5,15], down:[1,1,5,15],
      east:[1,1,15,5], west:[1,1,15,5]
    })
  }
  const metal = (i<6?'minecraft:':'allthemodium:')+'block/'+tiers[i]+'_block'
  return {parent:'ae2:item/part_base', textures:{metal, particle:'#base',
    ...smart && {indicator:'ae2:part/cable/dense_smart/0'}}, elements}
}

function batch(cable, middle, result) {
  return {
    type:'minecraft:crafting_shaped',category:'redstone',pattern:['CCC','CMC','CCC'],
    key:{C:{item:cable},M:middle}, result:{id:result,count:8}
  }
}

for (const [i,tier] of tiers.entries()) {
  const material = (i<6?'minecraft:':'allthemodium:')+tier+'_block'
  const conditions = [{type:mod+'crafting_enabled',tier:tier+'_dense_cables'}]
  if (i>=6) conditions.unshift({type:'neoforge:mod_loaded',modid:'allthemodium'})
  const recipe = (id, value) => save(recipes+id+'.json', {...value,'neoforge:conditions':conditions})

  for (const type of ['covered','smart']) {
    const suffix = '_'+type+'_dense_cable'
    const id = color => tier+'_'+color+suffix
    const fluix = mod+id('fluix')
    const template = 'cable/'+tier+suffix
    save(models+template+'.json', cableModel(type, i))

    for (const color of ['fluix',...dyes]) {
      const current = id(color)
      const sprite = color==='fluix'?'transparent':color
      save(models+current+'.json',{parent:mod+'item/'+template,
        textures:{base:'ae2:part/cable/dense_'+type+'/'+sprite}})
      const previous = i===0 ? 'ae2:'+color+suffix : mod+tiers[i-1]+'_'+color+suffix
      recipe(current, batch(previous,{item:material},mod+current))
      if (color!=='fluix') recipe('dye/'+current, batch(fluix,{tag:'c:dyes/'+color},mod+current))
    }
    // Keep cleaning ingredients local to the same material and cable type.
    recipe('clean/'+id('fluix'),{
      type:'minecraft:crafting_shapeless',category:'redstone',
      ingredients:[dyes.map(color=>({item:mod+id(color)})),{tag:'ae2:can_remove_color'}],
      result:{id:fluix,count:1}
    })
  }
}
