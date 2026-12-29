// Optional maintenance tool. Run with Node from the project root after changing tier resources.
// No dependency JAR or external artwork is read. Geometry comes from installed AE2 model parents.
import { readFileSync, writeFileSync } from 'node:fs'

const assets = 'src/main/resources/assets/ae2compression/'
const data = 'src/main/resources/data/'
const read = file => JSON.parse(readFileSync(file, 'utf8'))
const write = (file, obj) => writeFileSync(file, JSON.stringify(obj, null, 2) + '\n')
const language = assets + 'lang/en_us.json'
const pickaxe = data + 'minecraft/tags/block/mineable/pickaxe.json'
const names = read(language)
const mining = read(pickaxe)
const families = [
  [
    "drive",
    "ME Drive"
  ],
  [
    "molecular_assembler",
    "Molecular Assembler"
  ],
  [
    "io_port",
    "ME IO Port"
  ],
  [
    "growth_accelerator",
    "Growth Accelerator"
  ],
  [
    "charger",
    "Charger"
  ],
  [
    "wireless_access_point",
    "Wireless Access Point"
  ],
  ['crafting_accelerator', 'Crafting Co-Processing Unit'],
  ['dense_energy_cell', 'Energy Cell'],
  ['vibration_chamber', 'Vibration Chamber'],
  ['crystal_resonance_generator', 'Crystal Resonance Generator']
]
const tiers = ['copper','iron','gold','diamond','emerald','netherite','allthemodium','vibranium','unobtainium']
const directions = { north: 0, east: 90, south: 180, west: 270, down: 0, up: 0 }
const mod = 'ae2compression:'

function states(kind, model) {
  if (kind === 'molecular_assembler') return {variants: {'': {model}}}
  const variants = {}, multipart = []
  if (kind === 'dense_energy_cell') {
    for (let fill=0; fill<=4; fill++) variants['fullness='+fill] = {model:model+(fill?'_'+fill:'')}
    return {variants}
  }
  if (kind === 'crafting_accelerator') return {variants: {'': {model}}} // AE2's connected model is installed at bake time.
  for (const [facing,y] of Object.entries(directions)) {
    const x = facing === 'down' ? 90 : facing === 'up' ? 270 : 0
    const rotation = (x,y,z=0) => ({...x && {x}, ...y && {y}, ...z && {'ae2:z':z}})
    const key = 'facing=' + facing
    if (kind === 'crystal_resonance_generator') {
      variants[key] = {model,...rotation(facing==='up'?0:facing==='down'?180:90,y)}
    } else if (kind === 'wireless_access_point') {
      const add = (when,model) => multipart.push({when,apply:{model,...rotation(x,y)}})
      add({facing},model)
      const part = 'ae2:block/wireless_access_point_'
      add({facing,state:'off|on'},part+'off')
      add({facing,state:'has_channel'},part+'on')
      add({facing,state:'off'},part+'status_off')
      add({facing,state:'on|has_channel'},part+'status_has_channel')
    } else if (kind === 'growth_accelerator') {
      for (const powered of [false,true]) variants[key+',powered='+powered] = {
        model:model+(powered?'_on':''),...rotation(facing==='up'?0:facing==='down'?180:90,y)}
    } else {
      for (let spin=0; spin<4; spin++) {
        const z = ((facing==='up'?180:0) + spin*(facing==='south'?90:270))%360
        const property = kind==='io_port'?'powered':kind==='vibration_chamber'?'active':null
        for (const power of property?['false','true']:['']) {
          const powered = power?','+property+'='+power:''
          variants[key+powered+',spin='+spin] = {model:model+(power==='true'?'_on':''), ...rotation(x,y,z)}
        }
      }
    }
  }
  return multipart.length ? {multipart} : {variants}
}

// Keep every new upgrade and the ME Interface on the same strict two-machine recipe.
for (const [kind] of [...families, ['interface']]) {
  for (const tier of tiers) {
    const path = data+'ae2compression/recipe/'+tier+'_'
    const recipe = readFileSync(path+'pattern_provider.json','utf8').replaceAll('pattern_provider',kind)
    write(path+kind+'.json', JSON.parse(recipe))
  }
}

for (const [kind,label] of families) {
  for (const [index,tier] of tiers.entries()) {
    const id = tier+'_'+kind
    const block = mod+'block/'+id
    names['block.ae2compression.'+id] = tier[0].toUpperCase()+tier.slice(1)+' '+label
    const pos = mining.values.findIndex(value => (value.id ?? value) === mod+id)
    const tag = index < 6 ? mod+id : {id:mod+id, required:false}
    if (pos < 0) mining.values.push(tag)
    else mining.values[pos] = tag
    const template = file => JSON.parse(readFileSync(file,'utf8').replaceAll('_interface','_'+kind))
    const loot = data+'ae2compression/loot_table/blocks/'
    write(loot+id+'.json',template(loot+tier+'_interface.json'))
    write(assets+'blockstates/'+id+'.json',states(kind,block))
    const wireless = kind==='wireless_access_point'
    const simple = {base:block,particle:block}
    const item = wireless ? {parent:'ae2:item/'+kind,textures:simple} : {parent:block}
    if (kind==='dense_energy_cell') item.overrides = [1,2,3,4].map(fill => ({
      model:block+'_'+fill, predicate:{'ae2:fill_level':fill/5}
    }))
    write(assets+'models/item/'+id+'.json', item)
    const model = (parent,textures,suffix='',cutout=false) => write(assets+'models/block/'+id+suffix+'.json',
      {parent:'ae2:block/'+parent, textures, ...cutout && {render_type:'minecraft:cutout'}})
    if (kind==='dense_energy_cell') {
      for (let fill=0; fill<=4; fill++) {
        const suffix = fill?'_'+fill:''
        model(kind+'_'+fill,{all:block+suffix,particle:block+suffix},suffix)
      }
    } else if (kind==='crafting_accelerator') {
      model('crafting/accelerator',{all:block,particle:block})
    } else if (kind==='crystal_resonance_generator') {
      model(kind,simple,'',true)
    } else if (kind==='vibration_chamber') {
      for (const suffix of ['','_on']) model(kind+suffix,{
        north:block+suffix,particle:block+suffix,up:block+'_top'+suffix,south:block+'_back'+suffix,
        west:block+'_side',east:block+'_side'
      },suffix)
    } else if (kind==='drive') {
      model('drive/drive_base',{front:block,particle:block,side:block+'_side',top:block+'_top'})
    } else if (kind==='io_port' || kind==='growth_accelerator') {
      for (const suffix of ['','_on']) {
        const texture = block+suffix
        model(kind+suffix,kind==='io_port' ?
          {front:texture,particle:texture,top:texture+'_top',side:block+'_side'} :
          {side:texture,particle:texture,top:texture+'_top'},suffix)
      }
    } else model(kind+(wireless?'_chassis':''),simple,'',wireless || kind==='molecular_assembler')
  }
}
// Keep the full set of cable names available even if Allthemodium is absent from the dev client.
const colors = ['fluix','white','light_gray','gray','black','lime','yellow','orange','brown','red','pink',
  'magenta','purple','blue','light_blue','cyan','green']
const title = s => s.split('_').map(word => word[0].toUpperCase()+word.slice(1)).join(' ')
names['itemGroup.ae2compression.cables'] = 'AE2 Machine Compression • Cables'
for (const [i,tier] of tiers.entries()) {
  const id = tier+'_controller'
  names['block.ae2compression.'+id] = title(tier)+' ME Controller'
  if (!mining.values.some(tag => (tag.id ?? tag) === mod+id))
    mining.values.push(i < 6 ? mod+id : {id:mod+id, required:false})
  for (const kind of ['smart','covered']) for (const color of colors)
    names['item.ae2compression.'+tier+'_'+color+'_'+kind+'_dense_cable'] =
      title(tier)+' '+title(color)+' ME Dense '+title(kind)+' Cable'
}
write(language,names)
write(pickaxe,mining)
