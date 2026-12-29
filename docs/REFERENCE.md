# ModJS scripting reference

Scripts live in the `modjs/` folder of the game directory. ModJS writes `probe/modjs.d.ts` and a `jsconfig.json` there
on every launch, so editors such as VS Code complete every name below.

| Folder | Runs | Reload |
|---|---|---|
| `startup_scripts` | once while the game loads (registers items, blocks, creative tabs) | restart |
| `server_scripts` | when a world loads | `/modjs reload` or `/reload` |
| `client_scripts` | when resources load on the client | F3+T |
| `assets/<namespace>/...` | copied into a generated resource pack | F3+T |
| `data/<namespace>/...` | copied into a generated data pack | `/reload` |

Load order: scripts in a folder run in path order. Put `// priority: 10` in the leading comment lines of a script (before any code) to make it load earlier; higher numbers load first, the default is 0, negative numbers load last, and scripts with the same priority keep path order. A value that is not a whole number is reported and the script loads at 0. Handlers keep their own priority (`.priority(n, handler)`).

Modules: `require('./lib/util')` (relative to the requiring file) or `require('lib/util')` (relative to the script folder) loads another file and returns its `module.exports`
(or `exports`). `.js` can be left off, a folder loads its `index.js`, a `.json` file gives its parsed content, each file runs once per reload, and cycles get the exports made so far.
A file that is only meant to be required is not run on its own when it sits in a folder named `lib` or starts with the comment line `// module` (it can be combined with `// priority: N`).
A file you require runs in the same scope as the script type's other scripts, so `ServerEvents...` and the other globals work inside it. Errors show the module's own file and line.

Handlers: `ServerEvents.recipes(event => ...)`. With an id filter: `BlockEvents.broken('minecraft:stone', event => ...)`.
Extras: `ServerEvents.recipes.once(handler)`, `.priority(10, handler)` (higher runs first), `.off(handler)`.
Call `event.cancel()` in a cancellable event to stop the action. A script error is logged, shown by `/modjs errors`,
and never stops other scripts.

A file in `modjs/data` (or written by a script) that would stop the world from loading is left out instead: one that does not parse or validate (for example it names an item that is not registered), or one that refers to an id or tag that does not exist. Files that depend on a file left out go with it, and advancement children go with their parent. The log and the script errors name each one. Other packs are not touched, so a broken file from another pack still stops the load.

## Commands

| Command | Who | What |
|---|---|---|
| `/modjs hand` | everyone | item id in your main hand |
| `/modjs toolbar` | everyone | item ids in your toolbar slots |
| `/modjs inventory` | everyone | item ids in every slot, including armor and off hand |
| `/modjs reload` | operators | reload data packs and server scripts |
| `/modjs errors` | operators | list script errors |
| `/modjs status` | operators | script counts and recipe change counts |
| `/modjs features` | everyone | every ModJS feature as supported or not supported on this build, with a note where a loader or version differs |
| `/modjs library` | operators | open the in-game Script Library browser (`list`, `enable <id>`, `disable <id>`, `update <id>`) |
| `/modjs trace on` / `off` | operators | prints every script event (name, player, block, item, entity) to your chat and the log as it fires; `trace on ticks` includes tick events |

## Startup scripts

Entities: `StartupEvents.registry('entity_type', event => event.create('mypack:ruby_golem').ai('hostile').model('humanoid').size(0.8, 2).health(40).speed(0.28).attackDamage(6).spawnEgg(0xa31621, 0xf2c14e))`
registers a mob with a spawn egg (`mypack:ruby_golem_spawn_egg`, in the spawn eggs tab) and a name (`entity.mypack.ruby_golem`). It is one generic scripted mob whose behavior comes from the builder: `ai` is `hostile`
(a monster that attacks players on sight, hostile spawn rules), `neutral` (fights back when hurt), `passive` (wanders and runs from damage) or `none` (stands still, for your scripts to drive). It is drawn with one of the game's
models, `model('humanoid')` (the zombie model with armor and held items, 64x64 skin) or `model('pig')` (the four-legged pig model, 64x32 skin), using `modjs/assets/<namespace>/textures/entity/<id>.png` or `texture('ns:textures/entity/x.png')`;
when the file is missing ModJS writes a plain placeholder skin so the mob is visible. Other builder calls: `name`, `category` (`monster`, `creature`, `ambient`, `water_creature`, `water_ambient`, `misc`), `size(width, height)`,
`health`, `speed`, `attackDamage`, `followRange`, `knockbackResistance`, `armor`, `fireImmune()`, `spawnEgg(primary, secondary)` (numbers or `'#rrggbb'`), `noSpawnEgg()`, `trackingRange(chunks)`. Everything else uses the
normal APIs: drops with `ServerEvents.entityLootTables`, spawning with the worldgen spawn calls, reactions with `EntityEvents.*` (filtered by the entity id), data with `Utils.readNbt`. Custom models, animations, custom goals and
spawn placement rules are not part of this; a restart is needed after changing a registration. `examples/entities`.

Mob effects and potions: `StartupEvents.registry('mob_effect', event => event.create('frost').displayName('Frost').category('harmful').color(0x88CCFF).attribute('minecraft:movement_speed', -0.15, 'multiply_base').onTick(20, (entity, amplifier) => { ... }))`
registers `modjs:frost` (a plain id goes to `modjs`, `mypack:frost` to `mypack`) with the name `effect.modjs.frost`. `category` is `beneficial`, `harmful` or `neutral`; `color` is 0xRRGGBB; `instant(true)` makes an instant effect, which runs `onTick` once;
`attribute(id, amount, operation)` can be repeated for other attributes, `operation` is `add` (the default), `multiply_base` or `multiply_total`, and the amount grows with the amplifier (amount times level). The callbacks `onTick(interval, fn)` (every `interval` ticks while the effect is on a living entity, on the server),
`onApplied(fn)` (when it is first put on an entity, not when refreshed) and `onRemoved(fn)` (when it expires or is taken off) get `(entity, amplifier)`; `entity` is the real living entity or player and `amplifier` is 0 for level I. The icon is `modjs/assets/<namespace>/textures/mob_effect/<id>.png`; without one ModJS draws a round badge in the effect color.
`StartupEvents.registry('potion', event => event.create('frost_brew').displayName('Potion of Frost').effect('modjs:frost', 1800, 0).brewedFrom('minecraft:awkward', 'minecraft:snowball'))` registers a potion with its effects (`effect(id, duration, amplifier)`, repeatable; vanilla ids such as `minecraft:speed` work, a plain id means `minecraft:`)
and a vanilla-style brewing recipe (`brewedFrom(inputPotion, ingredientItem)`, repeatable). The potion, splash, lingering and tipped arrow items are named from `displayName` (`Potion of Frost` gives `Splash Potion of Frost`, `Lingering Potion of Frost` and `Arrow of Frost`); without a name `frost_brew` becomes `Potion of Frost Brew`.
Server scripts can put effects on any living entity or player with `Utils.addEffect(entity, id, duration, amplifier)`, and `Utils.removeEffect(entity, id)`, `Utils.hasEffect(entity, id)` and `Utils.getEffectAmplifier(entity, id)` (-1 when absent). A restart is needed after changing a registration.

Sounds, particles, damage types and enchantments: `StartupEvents.registry('sound_event', event => event.create('chime').subtitle('Chime').volume(0.8))` registers `modjs:chime` and writes `assets/modjs/sounds.json`
(a `sounds.json` the assets folder already has is kept and the new entries added). The audio is `modjs/assets/<namespace>/sounds/<id>.ogg`; `variants('chime_a', 'chime_b')` picks one of several files, `stream(true)` streams a long file, `volume` (0 to 2) and `pitch` (0.5 to 2) change how the file plays,
`subtitle(text)` adds the subtitle line. `Utils.playSound` and `Utils.playSoundTo` accept the id (`'modjs:chime'`). `StartupEvents.registry('particle_type', event => event.create('spark').alwaysShow(false).lifetime(30).gravity(0.02).scale(0.15))` registers a particle without extra data;
the picture is `modjs/assets/<namespace>/textures/particle/<id>.png` or numbered frames `<id>_0.png`, `<id>_1.png` (they play over the lifetime), and ModJS writes `particles/<id>.json` (a plain white spark is written when the pack has no picture). `Utils.spawnParticles(dimension, 'modjs:spark', x, y, z, count, dx, dy, dz, speed)` spawns it.
`StartupEvents.registry('damage_type', event => event.create('frostbite').exhaustion(0.1).scaling('never').effects('freezing').messageId('frostbite').deathMessage('%1$s froze solid'))` writes `data/<namespace>/damage_type/frostbite.json`
(the same folder and fields on every version since 1.19.4) and the lang lines `death.attack.frostbite`, `.player` and `.item`; `scaling` is `never`, `when_caused_by_living_non_player` or `always`, `effects` picks the hurt sound (`hurt`, `thorns`, `drowning`, `burning`, `poking`, `freezing`).
`Utils.hurt(entity, 'modjs:frostbite', 4[, attacker])` hurts an entity or player with any damage type in the registry (`'minecraft:magic'` too); the amount is in health points and armor, effects and invulnerability apply as usual.

Recipe types for scripted machines: `StartupEvents.registry('recipe_type', event => event.create('crushing').maxInputs(3).maxOutputs(2))` registers `modjs:crushing` as a recipe type with a data-driven serializer, so there is no code per recipe. `maxInputs` and `maxOutputs` (1 to 256) are limits checked when a recipe loads. Any datapack, or `ServerEvents.recipes`, then adds recipes of the type: `{"type": "modjs:crushing", "ingredients": [{"item": "minecraft:cobblestone", "count": 1}], "results": [{"id": "minecraft:gravel", "count": 2, "chance": 0.5}], "time": 100, "data": {}}`
(an ingredient is `{"item": id}` or `{"tag": "minecraft:logs"}` with a `count`, or the string `"id"`, `"#tag"`, `"id*4"`; `chance` is 0 to 1; `data` is a free-form object the machine reads) or `event.custom('modjs:crushing', { ingredients: [...], results: [...], time: 100 })`. A recipe that breaks a rule is reported when it loads (script recipes at the `event.custom` call). They can be removed and replaced like any recipe: `event.remove({ type: 'modjs:crushing' })`, `{ output: ... }`, `{ input: ... }`, `replaceInput` and `replaceOutput` work on the `ingredients` and `results` lists.
Server scripts read them with `Utils.findRecipe('modjs:crushing', ['minecraft:cobblestone*4', 'minecraft:stick'])`, which returns `{ id, type, time, ingredients: [{ id | tag, count }], results: [{ id, count, chance }], data }` for the first recipe by id that every ingredient of is covered by the items (item or tag, enough count, one item never counts for two ingredients; extra items do not matter), or `null`; and `Utils.recipesOfType('modjs:crushing')` returns every recipe of the type in id order as a real array. Empty entries in the item list are skipped, so a machine can pass all its slots. A scripted machine asks `Utils.findRecipe` with its slot contents and uses `time`, `results` and `data`; ModJS adds no recipe viewer pages for these types.
`StartupEvents.registry('enchantment', event => event.create('frostbite_touch').displayName('Frostbite Touch').maxLevel(3).weight(5).slots('mainhand').supportedItems('#minecraft:enchantable/weapon').damageBonus(1.0, 0.5).attribute('minecraft:attack_speed', 0.1, 0.05, 'multiply_base'))`
writes `data/<namespace>/enchantment/<id>.json` (Minecraft 1.21 and newer; on 1.20.1 it reports an error naming the version) with `supported_items` (`supportedItems` takes one item tag or item ids and is required), `primary_items`, `exclusive_set` (`exclusiveWith`), `min_cost` and `max_cost` (`minCost(base, perLevelAboveFirst)`),
`slots`, `anvil_cost`, and effects: `damageBonus(base, perLevelAboveFirst)` adds melee damage and `attribute(id, base, perLevelAboveFirst, operation)` changes an attribute while the item is in a slot (write the attribute id in full for the running version, `minecraft:generic.attack_damage` on 1.21.1 and `minecraft:attack_damage` on 26.x).
The enchantment is added to the `in_enchanting_table` and `tradeable` tags unless `inEnchantingTable(false)` or `tradeable(false)`. A restart is needed after changing a registration.

Flying and swimming: `.movement('fly')` makes a mob that hovers and flies around (the game's flying navigation and move control, a flying speed taken from `speed`, no fall damage, flying wander instead of walking and no float goal),
`.movement('swim')` makes a water animal (water navigation, smooth swimming controls, swims around instead of walking, breathes under water and suffocates on land; its category is `water_creature` unless you pick another with `category`).
The `ai` presets, `goal` and `target` work with both: `wander` picks the flying or swimming wander for the mob, and `melee_attack` and the `nearest` target work as for a walker. A hostile swimmer is a water animal, not a monster.
A script goal can steer a flyer with `mob.moveTo(x, y, z, speed)`.

Natural spawning: `.spawn({ biomes: ['minecraft:plains', '#minecraft:is_forest'], weight: 10, minCount: 1, maxCount: 3, rule: 'monster' })` adds the entity to those biomes (`weight` is how often, a zombie is 100, a cow 8; `minCount` and `maxCount` the size of a group)
and registers the placement rule the game checks before spawning. The rules are the game's own: `monster` (dark places, not on peaceful; the default for the `monster` category), `animal` (grass in enough light; the default for `creature`), `water` (in water near the surface; the default for swimmers and the water categories)
and `any` (any solid ground; the default for `ambient` and `misc`, and the one to use for flyers). Biomes default to `#minecraft:is_overworld` (`#minecraft:is_ocean` for swimmers); call `spawn` again for another list of biomes, and a `rule` given in any call is used. The spawn list is data (a biome modifier per call), so `/modjs reload`
or `/reload` changes it; the placement rule needs a restart. The category (`monster`, `creature`, `ambient`, `water_creature`, `water_ambient`) decides which spawn cap and which spawn cycle counts it. `WorldgenEvents` `addSpawn` and `removeSpawn` work for these entities as for any other.

Your own model and animations: export a model from Blockbench as **Bedrock Entity** (Project: Box UV, not per-face UV) and put it in `modjs/assets/<namespace>/models/entity/golem.geo.json`,
then `.geometry('mypack:models/entity/golem.geo.json')` (and `.geometryName('geometry.golem')` if the file holds several). The skin is your texture file; it must match the model's texture size, and
a plain placeholder of that size is written when it is missing. Bones become the game's model parts, boxes keep their rotation, and a bone called `head` follows where the mob looks. Animations: export from Blockbench's Animate tab as
**Bedrock Animation** to `modjs/assets/<namespace>/animations/golem.animation.json` and add `.animations('mypack:animations/golem.animation.json')`. Three states are played: `idle` (always; fades out while walking when there is a `walk`
animation), `walk` (blended in by how fast it walks) and `attack` (plays through each swing). Animations whose names end in `.idle`, `.walk` or `.attack` are found by their names; `.animation('attack', 'animation.golem.bite')` picks one by name.
Rotation, position and scale keyframes are supported with linear and smooth (`catmullrom`) blending, loops, one-shots and hold-on-last-frame; keyframes must be plain numbers (Molang expressions are reported and not used).
A model or animation file that is missing or wrong is logged with the reason and the mob keeps the game's model. Models are drawn without armor or held items.

AI: `.ai(...)` picks a preset; `.goal(priority, name, options)` and `.target(priority, name, options)` add to it and `.clearGoals()` drops the preset's goals first (lower numbers run first).
Goals: `float`, `melee_attack` (`speed`, `followUnseen`), `wander` (`speed`), `look_at_player` (`range`), `look_around`, `panic` (`speed`), `avoid` (`type`, `distance`, `walkSpeed`, `sprintSpeed`), `leap_at_target` (`height`).
Targets: `hurt_by`, `nearest` (`type` such as `minecraft:villager`, default the player, `mustSee`, `interval`). A goal you write: `.goal(4, { canUse: mob => mob.target != null, start: mob => {}, tick: mob => { mob.moveToEntity(mob.target, 1.2); if (mob.distanceTo(mob.target) < 2) mob.attack(mob.target); }, stop: mob => {} })`
with optional `canContinue` and `flags` (`move`, `look`, `jump`, `target`). `mob` offers `entity` (the real mob), `x`, `y`, `z`, `age`, `health`, `type`, `target` (read and write), `distanceTo`, `canSee`, `lookAt`, `moveTo`, `moveToEntity`, `stopMoving`, `isMoving`, `attack`, `randomInt`, `random`.
A goal that throws is switched off and its error is listed in `/modjs errors`.

```js
StartupEvents.registry('item', event => {
  event.create('ruby').displayName('Ruby').maxStackSize(16).food(4, 0.6).tooltip('Shiny').tab('modjs:gems');
});
StartupEvents.registry('block', event => {
  event.create('ruby_block').hardness(5).resistance(6).requiresTool(true).lightLevel(7);
});
StartupEvents.registry('creative_tab', event => {
  event.create('gems').displayName('Gems').icon('modjs:ruby');
});
```

Custom tool tiers and armor materials:
```js
StartupEvents.registry('tool_tier', e => e.create('ruby').uses(900).speed(8).attackDamage(3).level('diamond').enchantability(15).repair('minecraft:diamond'));
StartupEvents.registry('armor_material', e => e.create('ruby').durability(30).defense(3, 8, 6, 3).toughness(1).repair('minecraft:diamond').color(0xD81E3C));
StartupEvents.registry('item', e => { e.create('ruby_pickaxe').tool('pickaxe', 'modjs:ruby'); e.create('ruby_helmet').armor('helmet', 'ruby'); });
```
Worn armor art is the vanilla iron armor recolored with `color`; put your own textures in `assets/modjs/textures/models/armor/` (1.21.1) or `.../entity/equipment/humanoid/` (26.1.2) to replace it.
Change existing blocks from a startup script: `BlockEvents.modification(e => e.modify('minecraft:stone', b => { b.destroySpeed = 9; b.explosionResistance = 77; b.lightEmission = 5; }))`
(also `friction`, `speedFactor`, `jumpFactor`, `requiresTool`).

Storage blocks: `event.create('crate').container(3)` makes a chest-like block with 3 rows of 9 slots (opens on right-click, drops its items, readable with `event.blockEntity`).

Scripted blocks: `.textures({ top, bottom, side, north, south, east, west })` puts a different texture on each face (`all`, `front` = `north`, `end` = top and bottom; the most specific key wins), `.model('cube_all' | 'cube' | 'cube_column' | 'cube_bottom_top' | 'orientable' | 'mymod:block/thing')` picks the model (`orientable` turns the block to face the player); a `models/block/<id>.json` or `blockstates/<id>.json` in your assets replaces the generated file, so an `orientable` block can have your own model and still turn, and `.inventory({ slots, stackLimit, values })` / `.entity()` give the block a block entity with slots, a saved and synced data map and synced numbers. `.onTick(interval, be => {...})` runs on the server, `.onButton((id, be, player) => {...})` when a screen button with an `id` is pressed, and `.screen(screen => {...})` describes the screen with `text`, `button`, `background`, `size(w, h)` and `bar({ value, max, x, y, width, height, color })`; all positions count from the panel's top left. `be` has `getItemId(slot)`, `getCount(slot)`, `setItem(slot, id, count)`, `clearSlot(slot)`, `shrink(slot, n)`, `insert(id, count)`, `getData(key)`, `setData(key, value)`, `getValue(name)`, `setValue(name, n)`, `markChanged()` and `sync()`. A full machine is in `examples/world-overlay`; the wiki page is "Scripted blocks: inventories and screens".

Sided item access: `.inventory({ slots: [{ x: 44, y: 35, accepts: ['minecraft:cobblestone'] }, { x: 116, y: 35, output: true }], sides: { top: [0], bottom: [1], north: [0, 1], south: [], east: [0], west: [1] } })` decides which slots hoppers and other mods' pipes reach from each face. The keys are `down` (or `bottom`), `up` (or `top`), `north`, `south`, `east` and `west`, and each value lists slot indices. A face you leave out exposes no slots; without `sides`, every face exposes every slot. Faces are absolute world directions (not relative to the block's facing), the same as hoppers use: a hopper above the block is on the `top` face whichever way the block turns. Insertion follows the slot rules (`accepts`, and nothing goes into an `output` slot); automation can take items out of any exposed slot except one marked `noExtract: true`, which players can still empty through the screen. Unknown face names, slot indices out of range and a face listed twice (`top` and `up`) are errors that name the option and the slot. This works on

Scripted block extras (NeoForge 26.2 unless noted): `be.getDimension()` and `be.neighbor(dx, dy, dz)` reach the scripted block entity next to it, so a tick handler can pass items on (`be.neighbor(1, 0, 0).insert('pack:ore', 1)`); `.stagger(true)` spreads `onTick` over the interval by block position (all builds); `.noOcclusion()`, `.noCollision()`, `.shape([[x1, y1, z1, x2, y2, z2], ...])` (pixels, 0 to 16) and `.renderType('cutout' | 'translucent' | ...)` change how the block looks and collides. `Utils.blockEntity` and `event.blockEntity` also have `insert`, `getData`, `setData`, `getValue`, `setValue` and `isScripted()`. Server scripts get `level.fill(x1, y1, z1, x2, y2, z2, block)` (up to 262,144 blocks) and `level.forceLoad(chunkX, chunkZ, on)`. `StartupEvents.modifyCreativeTab` events have `remove(...ids)` and `removeAll()`. A mod can ship its own scripts, assets and data with `ScriptManager.addRoot(path)`. Slots can have rules (`{ x, y, output: true }` or `{ x, y, accepts: ['mod:item'] }`), and `be.getFacing()` gives the direction of an `orientable` block.

Block state properties: `.property('age', 0, 3)` (integer, inclusive, at most 16 values, the minimum is the default), `.property('lit', false)` (boolean with its default) and `.property('mode', ['idle', 'active', 'broken'])` (names, the first is the default) give a basic block properties; names use `a-z` and `_`, and `facing` stays reserved for `model('orientable')`. A block may have up to 1024 states (an `orientable` block counts its four facings). `.stateModel({ age: 3 }, 'modjs:block/ruby_crop_ripe')` draws the states that match with another model and `.stateTexture({ lit: true }, 'modjs:block/lamp_on')` draws the generated model with other textures (a texture id for every face, or an object such as `{ side: '...' }` that changes only those faces); a property may list values (`{ age: [2, 3] }`), states no entry matches use the block's normal model, and when several entries match the later one wins (`stateTexture` entries that match together add up face by face). The generated blockstate has one variant per state, merged with the `orientable` rotations, and extra models are written as `<id>_state_<n>`; a blockstate or model file in your assets still replaces the generated one. `property` needs a basic block (not a slab, stairs, wall, fence or `container`) and `stateTexture` cannot be used with `.model('mymod:block/thing')`. Scripts read the state with `world.getBlock(x, y, z).properties` (values as text), write it with `world.setBlock(x, y, z, 'modjs:ruby_crop[age=2,lit=true]')` or `world.setBlockProperty(x, y, z, 'age', 2)`, which keeps the other properties and throws an error naming the choices for an unknown property or value.

Structure placement: `world.placeStructure(id, x, y, z, options?)` places a structure template with its minimum corner at the position and returns `true` when it was placed; `world.structureSize(id)` returns `{ x, y, z }`. The id is a structure NBT file the game reads: `modjs:ruins` is `data/modjs/structure/ruins.nbt` (the folder is `structures` on 1.20.1; ModJS renames a `structure` or `structures` folder in `modjs/data` to the one the build reads, and binary files are copied as they are), from `modjs/data`, a data pack or a mod, and vanilla ids such as `minecraft:igloo/top` work. Options: `rotation` (0, 90, 180 or 270 degrees clockwise), `mirror` (`'none'`, `'left_right'`, `'front_back'`), `integrity` (0 to 1, the chance each block is kept), `seed` (the same seed gives the same result), `ignoreEntities` (default false) and `replaceAir` (default true; false keeps the blocks where the template has air). Every chunk the rotated structure covers must be loaded, or the call throws an error naming the chunk (`world.forceLoad(chunkX, chunkZ, true)` loads it); an unknown id, an unknown option or an invalid value is an error with a clear message. Registering structures for world generation is not part of this.

Block shapes: `.type('slab' | 'stairs' | 'wall' | 'fence')` (the texture is used on every face). Tools: `.tool('pickaxe' | 'axe' | 'shovel' | 'hoe' | 'sword', 'wood' | 'stone' | 'iron' | 'gold' | 'diamond' | 'netherite')` uses a vanilla tier. Armor: `.armor('helmet' | 'chestplate' | 'leggings' | 'boots', 'leather' | 'chainmail' | 'iron' | 'gold' | 'diamond' | 'netherite')` uses a vanilla material. Add items to existing tabs: `StartupEvents.modifyCreativeTab('minecraft:tools_and_utilities', e => e.add('modjs:ruby'))`.

One example script with every kind of registration is in `examples/registry` (tab, item, tool tier and tool, armor material and armor, blocks, slab, stairs, crate and a fluid).

Fluids: `StartupEvents.registry('fluid', e => e.create('goo').color(0x44FF44).luminosity(6).density(1500).noBucket())` registers `modjs:goo`, `modjs:goo_flowing`, a liquid block and `modjs:goo_bucket`; it uses the vanilla water textures tinted by `color`.

Everything is registered as `modjs:<id>` unless the id has a namespace: `event.create('mypack:ruby')` registers `mypack:ruby` (assets and data go to `assets/mypack` and `data/mypack`; the namespace is lowercase letters, digits, `_ . -` and not `minecraft`), and `event.namespace('mypack')` sends the plain ids of one handler there. Put textures at `modjs/assets/modjs/textures/item/<id>.png` and
`.../block/<id>.png`. Models, blockstates, lang entries and block loot tables are generated for you.
`StartupEvents.init` and `StartupEvents.postInit` fire at common setup and load complete.

Change existing items from a startup script: `ItemEvents.modification(event => event.modify('minecraft:ender_pearl', item => { item.maxStackSize = 64; item.maxDamage = 100; item.rarity = 'epic'; }))`.
The change applies on the server and in single player; a remote client does not receive it.

## Server scripts
### In-world crafting

`ServerEvents.worldRecipes(event => {...})` defines recipes that happen in the world (like the Lychee mod); see `examples/world-recipes`.

| Method | Starts when |
|---|---|
| `itemOnBlock(block, item)` | a player right-clicks the block holding the item |
| `leftClickBlock(block, item)` | a player left-clicks the block holding the item |
| `itemsInBlock(block, [items])` | dropped items are inside the block (water, lava, a cauldron...) |
| `itemsOnBlock(block, [items])` | dropped items rest on top of the block |
| `anvil(block)` | a falling anvil lands on the block |
| `lightning(block)` | lightning strikes the block (`.item(...)` also needs items within three blocks) |
| `randomTick(block)` | random blocks near players (about 100 checks per player per tick); set `.chance()` low |
| `blockBreak(block)` | a survival player breaks the block (`.tool(item)`) |

Blocks and items are ids or `#tags`; a block may carry state values (`'minecraft:cauldron[level=3]'`); items may be `'minecraft:coal x2'` or `{ item, count }`. Options: `sneaking(bool)`, `hand('main'|'off'|'any')`, `consume(n)` (0 keeps), `damage(n)`, `chance(p)`, `id(name)`. Results: `turnInto(block)`, `breakBlock()`, `drop(item, n)`, `give(item, n)`, `command(text)`, and for `blockBreak` `replaceDrops()`. Dropped items are checked every 10 ticks; an anvil counts when it lands on a block; recipes are in effect on the server that runs the script, and the recipe viewer pages (JEI, EMI, REI, BEI) show them in single player.


Recipes: `shaped(result, pattern, key)`, `shapeless`, `smelting`, `blasting`, `smoking`, `campfireCooking`,
`stonecutting`, `smithing(result, template, base, addition)`, `custom(json)`. Builders accept `.id()`, `.group()`,
`.xp()`, `.cookingTime()`. Results take `'3x minecraft:stone'`, `Item.of('minecraft:stone', 3)` or `{item, count}`.
Ingredients take ids, `#tags`, arrays, `{item}` or `{tag}`.

Changing existing recipes: `remove(filter)`, `replaceInput(filter, from, to)`, `replaceOutput(filter, from, to)`.
A filter is a recipe id string, an array (any of), or an object with `id`, `mod`, `type`, `group`, `output`, `input`,
`not` and `or`.

Tags: `ServerEvents.tags('item', event => { event.add('c:gems/ruby', 'modjs:ruby'); event.remove('minecraft:planks', 'minecraft:oak_planks'); event.removeAll('mymod:old'); })`.
Removal rewrites the tag from the copies inside the game and mod jars.

Loot: `blockLootTables`, `entityLootTables`, `chestLootTables`, `genericLootTables` events with `add(id, table => ...)`,
`addSimpleBlock(block, drop)`, `addSimple(id, drop)`, `clear(id)`, `modify(id, table => ...)` (tables in jars only).
Tables offer `addPool(pool => pool.rolls(2).addItem(item, count, weight).randomChance(0.5))`, `removeItem`,
`replaceItem`, `clearPools`.

Worldgen: `WorldgenEvents.add(event => event.addOre({id, block, size, count, minY, maxY, biomes}))`, `addFeature`,
`removeFeature`, `addSpawn`, `removeSpawn`. These write Forge biome modifiers.

Dimensions (server scripts; applied when a world loads, so restart rather than `/reload`):
```js
DimensionEvents.add(event => {
  event.addType('mymod:bright', { base: 'minecraft:overworld', set: { ambient_light: 0.5, coordinate_scale: 4 } });
  event.add('mymod:void', { generator: 'void' });                          // void, flat, overworld, nether, end or a JSON object
  event.add('mymod:flat', { generator: 'flat', layers: [{ block: 'minecraft:stone', height: 3 }], biome: 'minecraft:plains', type: 'mymod:bright' });
  event.edit('minecraft:the_nether', { generator: 'nether', type: 'mymod:bright' }); // replace an existing dimension
  event.duplicate('minecraft:the_nether', 'mymod:nether_two');             // copy a script-made, data pack or vanilla dimension
  event.duplicateType('minecraft:overworld', 'mymod:dark', { ambient_light: 0 });
  event.drop('mymod:old');                                                 // removes script-made and modjs/data dimensions
});
```
`addRaw(id, json)` and `addTypeRaw(id, json)` take full JSON. Dimensions from the game or other mods cannot be removed, only replaced with `edit`.
Reach one with `/execute in mymod:void run tp @s 0 100 0`.

Dimensions at run time (no restart): the `Dimensions` global builds, moves into and removes dimensions while the server runs. Options are the same as `DimensionEvents.add`.
Created dimensions are remembered in `modjs_dimensions.json` in the world folder and come back on the next start with their chunks.
```js
// A hub plus one private void dimension per player
ServerEvents.loaded(() => {
  Dimensions.create('mymod:hub', { generator: 'flat', layers: [{ block: 'minecraft:stone', height: 4 }] });
});
PlayerEvents.loggedIn(event => {
  const id = 'mymod:player_' + event.player.getStringUUID().replace(/-/g, '');
  if (Dimensions.create(id, { generator: 'void' })) {
    event.runCommand('execute in ' + id + ' run setblock 0 63 0 minecraft:stone');   // first visit: build a platform
  }
  Dimensions.teleport(event.player, id, 0.5, 64, 0.5);
});
```
`Dimensions.create(id, options)` (false if it exists), `exists(id)`, `list()`, `created()`, `teleport(player, id, x, y, z)` and `delete(id)`.
`delete` sends players inside to the overworld spawn, unloads the level and deletes its folder; it only works on dimensions made with `create`.

World types (the Create World screen's World Type button; a startup script, restart to change):
```js
StartupEvents.worldTypes(event => {
  event.add('mypack:skyblock', { name: 'Skyblock', overworld: 'void' });                   // nether and end stay vanilla; base defaults to minecraft:normal
  event.add('mypack:hollow', { overworld: 'void', nether: 'void', dimensions: { 'mypack:sky': { generator: 'void' } }, visible: false });
  event.edit('minecraft:large_biomes', { nether: 'void' });                                // keeps the dimensions you do not mention
  event.duplicate('minecraft:amplified', 'mypack:tall', { name: 'Tall' });
  event.hide('minecraft:single_biome_surface');  event.rename('minecraft:flat', 'Flatland');  event.drop('mypack:old');
});
```
Dimension options are those of `DimensionEvents.add`. Presets are written to `worldgen/world_preset/<id>.json`, the list is the tag `minecraft:normal`, labels are language keys `generator.<ns>.<id>`. A dedicated server picks one with `level-type=mypack:skyblock`.

Raw data: `ServerEvents.generateData(event => event.addJson('mymod:loot_table/x', {...}))`.

Commands: `ServerEvents.commandRegistry` runs each time the command tree is built (world load and `/reload`), after every other mod has registered.
```js
ServerEvents.commandRegistry(event => {
  event.add('warp <place:word>', { permission: 2, run: ctx => { ctx.reply('Warping to ' + ctx.arg('place')); return 1; } });
  event.add('home set', ctx => 1);                   // words that share a first word share one command
  event.remove('gamemode');                          // also removes aliases such as /tp for /teleport
  event.remove('time query');                        // a sub-command
  event.edit('list', { permission: 2 });             // who may use it; `requires: player => ...` also works
  event.edit('help', { run: ctx => { ctx.reply('Ask in Discord'); return 1; } });
  event.alias('teleport', 'warpto');  event.rename('gamemode', 'gm');
  // event.exists('time set'), event.list(), and event.register(brigadierLiteral) for raw Brigadier
});
```
Argument types in a usage string: `word`, `string`, `text` (rest of line), `integer`, `long`, `float`, `double` (with limits, `<n:integer:1:100>`), `bool`, `player`, `players`, `entity`, `entities`. A handler gets `ctx.player`, `ctx.source`, `ctx.input`, `ctx.arg(name)`, `ctx.has(name)`, `ctx.reply(text)` and `ctx.fail(text)`; its number is the command result. Brigadier cannot remove or change nodes, so `remove` and `edit` reach into its command tree by reflection.

`ServerEvents.command("gamemode", e => e.cancel())` runs for every command typed, filtered by command name (`e.message` is the full line).

Gameplay events (`BlockEvents`, `ItemEvents`, `PlayerEvents`, `EntityEvents`, `LevelEvents`) hand you a `GameEvent` with
`player`, `playerName`, `level`, `entity`, `entityId`, `item`, `itemId`, `blockId`, `x`, `y`, `z`, `message`, `amount` (read only; change it with `setAmount`),
`tell(text)`, `runCommand(command)` (runs as the server console, not as the player: write `give ' + event.playerName + ' minecraft:apple`, not `give @s ...`) and `blockEntity` (the chest, furnace or sign at the event's block, or null). Chat can be rewritten with `event.message = '...'`; hurt damage with
`event.setAmount(n)`.

`dimension` is the event's dimension id, `sneaking` whether its player is crouching, and `world` (null on the client) reads and changes blocks around the event: `getBlock(x, y, z)` (`{id, properties, x, y, z}` or null when unloaded), `getBlockId`, `matches(x, y, z, matcher)`, `isLoaded`, `findBlocks(x1, y1, z1, x2, y2, z2, matcher)`, `findBlocksAround(x, y, z, radius, matcher)`, `connected(x, y, z, matcher, diagonal, limit)` and `connectedSame(x, y, z, diagonal, limit)` (flood fill; positions come back as `{x, y, z}`), `destroyBlock(x, y, z, drop)`, `setBlock(x, y, z, 'id[state=value]')` and `bonemeal(x, y, z)`. A matcher is an id, a `#tag`, or either with state values (`minecraft:wheat[age=7]`). Searches are capped at 262,144 blocks per box and 4,096 results.
Block events take a tag as well as an id: `BlockEvents.broken('#minecraft:logs', e => ...)`. `PlayerEvents.sneakStarted` and `PlayerEvents.sneakStopped` run when a player starts and stops crouching.
`event.breakBlock(x, y, z)` and `event.breakBlocks(positions)` break blocks as the event's player (tool durability and enchantments, hunger, drops, game mode and protection mods; loaded, not air, within 64 blocks); they skip `BlockEvents.broken` unless a last argument `true` asks for it (nesting stops at 3 levels), `event.fromScript` marks such events, and `breakBlocks` goes nearest first and stops when the tool breaks. Client scripts: `Client.lookingAt()` (`{x, y, z, id, face, distance}` or null), `Client.world` (the read calls of `event.world` on loaded blocks; changing calls are errors), `Client.getBlock(x, y, z)` and `Client.isKeyHeld(id)` for keys from `ClientEvents.keyBindings`. `examples/vein-miner`; wiki page "Vein miner".

A block entity gives `id`, `blockId`, `x/y/z`, `hasInventory`, `size`, `getItemId(slot)`, `getCount(slot)`, `items` (list of `{slot, id, count}`),
`setItem(slot, id, count)`, `clearSlot(slot)` and `nbt` (SNBT text). Example:
`BlockEvents.rightClicked('minecraft:chest', e => { const be = e.blockEntity; if (be) e.tell(be.items.length + ' stacks'); })`.

Saved data (NBT): `Utils.readNbt(target)` returns the saved data of an entity, a player or a block entity (`Utils.blockEntity(dim, x, y, z)`) as a plain object, and
`Utils.mergeNbt(target, { Invulnerable: true })` merges an object into it, like `/data merge`; players cannot be merged. `Utils.persistentData(entity)` and
`Utils.mergePersistentData(entity, { quest: 3 })` read and write the custom data kept on an entity or player, which also works for players. Numbers you write
become ints or doubles; the game accepts either for byte and short fields. `blockEntity.nbt` is still the SNBT text.

Sounds and particles (server scripts, the game's own commands underneath): `Utils.playSound(dimension, 'minecraft:entity.player.levelup', x, y, z[, volume, pitch, source])`
plays for the players near that spot (volume above 1 carries further), `Utils.playSoundTo(playerName, sound[, volume, pitch, source])` plays for one player, and
`Utils.spawnParticles(dimension, 'minecraft:flame', x, y, z[, count, dx, dy, dz, speed[, force]])` spawns particles. The particle is the game's own text, so options follow the
Minecraft version: `'minecraft:dust{color:[1.0,0.0,0.0],scale:1.0}'` on 1.20.5 and newer, `'minecraft:dust 1 0 0 1'` on 1.20.1. A sound can be any id in a `sounds.json`, including your own:
put `assets/<namespace>/sounds.json` and the `.ogg` files under `assets/<namespace>/sounds/` in the `modjs/assets` folder.
`Utils.grantAdvancement(playerName, 'mypack:story/ruby'[, criterion])` and `Utils.revokeAdvancement(...)` give and take advancements.

Advancements: `ServerEvents.advancements(event => event.add('mypack:story/ruby', { parent: 'minecraft:story/mine_stone', icon: 'minecraft:diamond', title: 'Ruby!',
description: 'Find a ruby', frame: 'goal', criteria: { got: { trigger: 'minecraft:inventory_changed', conditions: { items: [{ items: ['mypack:ruby'] }] } } }, rewards: { experience: 50, recipes: ['mypack:ruby_block'] } }))`.
Fields: `parent`, `icon` (an item id), `title`, `description` (text or a JSON text component), `frame` (`task`, `goal`, `challenge`), `background`, `toast`, `announce`, `hidden`, `criteria`
(`name: 'minecraft:impossible'` or `{ trigger, conditions }`; a trigger without a namespace is `minecraft:`), `requirements`, `rewards` (`experience`, `recipes`, `loot`, `function`). An advancement with a display and no `parent` starts a new tab and needs a `background` texture (the game refuses it otherwise); give it a `parent` to join an existing tab. Leave out `icon` and `title` for a helper advancement
that has no display (grant it with `Utils.grantAdvancement`). `event.addJson(id, json)` writes advancement JSON as it is. The JSON follows the running Minecraft version (`item` or `id` for the icon, `advancements` or `advancement` folder).

Loot for every table: `ServerEvents.lootDrops(event => ...)` runs each time the game rolls loot (blocks, mobs, chests, fishing, other mods' tables) and may change the result:
`event.table`, `event.block`, `event.entity`, `event.tool` (ids, empty when they do not apply), `event.tableMatches('minecraft:blocks/*')`, `event.drops` (`{id, count}`), `event.count(id)`, `event.has(id)`,
`event.add(id[, count])`, `event.remove(idOrPattern)`, `event.replace(idOrPattern, newId)`, `event.multiply(idOrPattern, factor)` and `event.clear()`; `*` in an id matches any text
(`'minecraft:*_ore'`). It runs after item unification and only when a script has a handler, so unscripted loot is untouched. It uses the same global loot modifier as unification, so it
needs no data pack. To change one table's file instead, use `ServerEvents.blockLootTables` and `event.modify(...)`.

More events: `ItemEvents.firstRightClicked` / `firstLeftClicked` / `canPickUp` (cancellable), `PlayerEvents.inventoryChanged` (`event.slot`, `event.item`),
`PlayerEvents.decorateChat` (runs before `chat`; set `event.message`), `ServerEvents.basicCommand` (every command; only `event.message` is set, there is no `event.player`; cancellable; use `ServerEvents.command(name, ...)` when you need `event.player`),
`ServerEvents.compostableRecipes(event => event.add(0.3, 'minecraft:stone'))` (0 removes), `EntityEvents.checkSpawn` (cancel to deny a spawn).
Script errors are also shown in chat to operators when they join (server and startup scripts) and to every player for their own client scripts.
On 26.x blocks and block states reach scripts as stand-ins: `Blocks.STONE.id`, `.defaultState.properties`. `StateFacade` implements Rhino's `Wrapper` so passing it to Java methods that expect `BlockState` (such as `ServerLevel.sendBlockUpdated`) unwraps it back to the underlying `BlockState`, while property and method reads stay on the stand-in (and `state.equals(...)` / `state.hashCode()` delegate to the underlying `BlockState`). Because Rhino's `Wrapper.unwrap()` has no target type parameter, Java methods accepting `Object` or `String` (such as `console.log(state)`) receive the unwrapped `BlockState` (`Block{minecraft:stone}[]`), whereas `String(state)` and `state + ''` call `StateFacade.toString()` (`minecraft:stone{}`).

## Client scripts

`ClientEvents.lang('en_us', event => event.add('key', 'Value'))`; rename existing things with `event.renameItem('minecraft:diamond', 'Shiny Rock')`, `renameBlock`, `renameEntity` (display names only; F3+T to apply), `ItemEvents.tooltip(event => event.add('minecraft:apple', 'Crunchy'))`,
`ClientEvents.keyPressed(event => ...)`, `ItemEvents.dynamicTooltips('minecraft:apple', e => ...)` (per item id), `ClientEvents.leftDebugInfo` / `rightDebugInfo` (`event.add('text')` adds lines to F3), `ClientEvents.init`, `ClientEvents.tick`, `loggedIn`, `loggedOut`.

### Rebindable keys

Register keys in `client_scripts`; Minecraft lists them under Controls > Key Binds > ModJS.
The default is a GLFW key code (`71` is G; `-1` starts unbound). Players can change it in Controls.
The namespaced id is stable across display-name edits, so saved bindings survive a label change.
Restart the client after adding or removing registrations or changing their defaults.

```js
ClientEvents.keyBindings(event => {
  event.register('pack:open_menu', 71, 'Open pack menu');
});
ClientEvents.keyBindingPressed('pack:open_menu', event => {
  Client.openScreen('hub');
});
```

Key combinations: write the modifiers and the key joined with `+`, `'ctrl+t'`, `'ctrl+shift+f5'`, `'alt+1'`, in `event.register` and in
`ClientEvents.keyPressed('ctrl+t', e => ...)`. Modifiers are `ctrl`, `shift`, `alt` and `super` (either side). A combo fires only with exactly those
modifiers held, so `'ctrl+t'` does not fire for Ctrl+Shift+T. A plain `'t'` handler still fires for every T press, with or without modifiers.
A registered combo shows only its key (`T`) in Controls; the modifiers are part of the script's binding, so a player can rebind the key but not the
modifiers. A `keyPressed` event has `e.key`, `e.action`, `e.ctrl`, `e.shift`, `e.alt`, `e.super` and `e.modifiers` (shift 1, ctrl 2, alt 4, super 8),
so `ClientEvents.keyPressed(e => { if (e.ctrl && e.key === Keys.code('t') && e.action === 1) ... })` works as well. `Keys.combo('ctrl+t')` returns
`{ key, ctrl, shift, alt, super, modifiers }`. `Client.isKeyHeld(id)` only checks the key, not the modifiers.

Anywhere a key is expected you can write a name instead of a number: `event.register('pack:open_menu', 'g', 'Open pack menu')`,
`ClientEvents.keyPressed('f6', e => ...)`. `Keys.code(name)` returns the key code (`Keys.code('g')` is 71) and `Keys.name(code)` the name
(`Keys.name(32)` is `'space'`). Names are a letter, a digit or punctuation character (`'g'`, `'5'`, `'-'`), or `space`, `enter`, `escape`, `tab`,
`backspace`, `insert`, `delete`, `home`, `end`, `page up`, `page down`, `up`, `down`, `left`, `right`, `caps lock`, `f1` to `f25`, `keypad 0` to
`keypad 9`, `keypad enter`, `shift`, `ctrl`, `alt`, `super` (with `left` or `right` in front for one side; plain `shift`, `ctrl` and `alt` mean the
left key), and so on; case, spaces, `_` and `-` do not matter. An unknown name is an error that names the key, so a typo shows up at once.

`keyBindingPressed` fires once per queued press while a player is in a world; holding a key follows
Minecraft's normal key mapping behavior. `ClientEvents.keyPressed` remains available for raw key codes.

### Scripted HUD

`ClientEvents.hud` draws once per HUD frame while a player is in a world and the HUD is visible.
Coordinates and `event.width` / `event.height` use scaled GUI pixels. Colors are ARGB numbers
(`0xAARRGGBB`). Filled rectangles draw behind text; `event.cancel()` skips the scripted HUD for that frame.

```js
ClientEvents.hud(event => {
  event.fill(8, 8, 160, 22, 0xCC182432);
  event.text('Welcome to the pack', 14, 15, 0xFFFFCC44);
});
```

`event.text(text, x, y)` defaults to opaque white. `event.fill(x, y, width, height, color)` ignores
rectangles with zero or negative dimensions. Keep handlers short: they run every rendered frame.

### Overlay: bars, text, pictures and animation

`Overlay` (client scripts) keeps elements that you create once and change later; the game draws them every frame.

```js
const hp = Overlay.bar('hp', { x: 10, y: 10, width: 120, height: 10, value: 80, max: 100, color: '#cc2222', color2: '#ff8844', label: '{value} / {max}', smooth: 300 });
Overlay.text('score', { x: 10, y: 26, text: 'Score: 0', color: '#ffcc44', scale: 1.5, outline: '#000000' });
Overlay.rect('panel', { anchor: 'left', x: 6, width: 90, height: 28, color: '#cc3a5ca8', color2: '#cc101840' });
Overlay.image('logo', { anchor: 'topright', x: -10, y: 10, width: 32, height: 32, texture: 'mypack:textures/gui/logo.png' });
Overlay.item('sword', { x: 10, y: 50, item: 'minecraft:diamond_sword', scale: 2 });
hp.value = 35;                                       // the bar glides to the new value
hp.animate({ x: 100, alpha: 0.5 }, 500, 'easeOut');  // linear, easeIn, easeOut, easeInOut, easeOutBack, bounce
hp.fadeIn(300); hp.fadeOut(300); hp.pulse(900, 0.25, 1.0); hp.stop();
```

Common options: `x`, `y` (a number of GUI pixels, or a percent of the screen such as `'-33.33%'`, which follows the window size), `anchor` (`topleft`, `top`, `topright`, `left`, `center`, `right`, `bottomleft`, `bottom`, `bottomright`), `visible`, `alpha`, `scale`, `layer`, `surface` (`hud` or `screen`). Colors are numbers (`0xAARRGGBB`, `0xRRGGBB` is opaque) or strings (`"#RRGGBB"`, `"#AARRGGBB"`).
Bars: `width`, `height`, `value`, `min`, `max`, `smooth`, `direction`, `color`, `color2`, `background`, `border`, `borderSize`, `label` (`{value}`, `{max}`, `{percent}`), `labelColor`, `labelShadow`, `labelScale`.
Text: `text`, `color`, `shadow`, `outline`, `background`, `padding`, `align`, `width`. Rectangles: `width`, `height`, `color`, `color2`, `horizontal`, `border`, `borderSize`. Images: `texture`, `width`, `height`, `tint`, and for a part of a sheet `texWidth`, `texHeight`, `u`, `v`, `regionWidth`, `regionHeight`.
`Overlay.get(id)`, `has`, `remove`, `clear`. A mistyped option is an error. Client scripts clear the overlay when they reload. Elements with `surface: 'screen'` draw on your own screens and the title screen.
Buttons there accept `icon` (an item id or a texture), `iconSize` and `iconSide` (`left`, `right`, `center`).

### World overlays

`Overlay.at(x, y, z)` (client scripts) draws text, item icons, bars and textures in the world over a block position; sizes and offsets are in blocks.

```js
const at = Overlay.at(100, 64, -20);                 // also Overlay.at({ x, y, z })
at.text('title', { text: 'Generator', y: 0.45, color: '#ffd27a', background: '#80000000' });
at.bar('progress', { value: 40, max: 100, width: 1, height: 0.14, y: 0.2 });
at.item('icon', { item: 'minecraft:diamond', y: 0.95 });
at.texture('badge', { texture: 'mymod:textures/gui/badge.png', face: 'up', width: 0.5, height: 0.5 });
Overlay.world.maxDistance = 16; Overlay.world.maxElements = 64;
Overlay.forBlock('modjs:demo_smelter', (at, data, pos) => { /* describes the block from its synced data; runs again when it changes */ });
```

Every element takes `x`, `y`, `z`, `face` (`billboard`, `up`, `down`, `north`, `south`, `east`, `west`), `scale`, `visible`, `alpha`, `layer` and `distance`, and animates like the screen overlay. Elements farther than their distance, in unloaded chunks, facing away, or beyond the element cap (nearest blocks win) are not drawn. `Overlay.at(...).data` and `Overlay.data(x, y, z)` read the data a scripted block syncs. Forge 26.x has no level-wide drawing hook, so there overlays draw over ModJS's own block entities only. `examples/world-overlay`; wiki page "World overlays".
`Overlay.outline(id, positions, { color, fill, connected, width, throughWalls, alpha, visible })` (the id is optional) outlines (and with `fill` tints) any block; `connected: true` draws one merged silhouette around the group instead of a box per block, up to 4096 blocks per set and 8192 boxes per frame, farther than 128 blocks skipped; `Overlay.getOutline(id)` and `Overlay.removeOutline(id)`. `throughWalls` works on 1.20.1 and 1.21.1, `width` on 26.x. Forge 26.x draws outlines only while the crosshair is on a block (the block highlight callback), every other build always.

### Unifying items (Ore Dictionary style)

One canonical item per material: every recipe, drop and inventory that holds another mod's version ends up with it.
```js
// startup_scripts: register ModJS items for materials (placeholder textures are generated; your own in assets/modjs/textures/ win)
Unify.materials({ materials: ['tin', 'zinc', 'ruby'] });          // omit materials for the built-in list; kinds default per material
StartupEvents.registry('item', event => {
  event.create('steel_gear').unify('c:gears/steel');               // any item you build can be the canonical one for a tag
});

// server_scripts
Unify.auto('all');                                                  // every c:<kind>/* tag; or Unify.auto(['ingots', 'dusts'])
Unify.group('c:ingots/lead', { canonical: 'thermal:lead_ingot' });  // pick an existing item instead of ours
Unify.prefer(['modjs', 'create', 'thermal']);                       // who wins when no ModJS item exists
Unify.inputs('tag');                                                // inputs become #c:... so every member still works (default: 'canonical')
Unify.skipRecipes({ mod: 'create' });                               // leave some recipes alone
Unify.skipItems(['@mekanism', 'thermal:tin_ingot']);                // never replace these
Unify.swapInventories(true);  Unify.convertRecipes(true);           // defaults
```
Kinds registered by `Unify.materials`: ingot, nugget, dust, plate, gear, rod, wire, coin, gem, raw, storage_block by default (tags `c:ingots/<m>`,
`c:raw_materials/<m>`, and so on). Opt-in kinds, listed in `kinds`: `ore` (a `<m>_ore` block that drops the raw item or gem and joins `c:ores/<m>`; it
is not generated in the world, place it with `WorldgenEvents.addOre`), `crushed` (`c:crushed_raw_materials`), `clump`, `shard` and `dirty_dust`.
Generated art is the game's own textures recolored (so it keeps vanilla's outline and shading): ingots from the iron ingot, ores from iron ore (only the ore
specks change), dust from gunpowder, shards from amethyst, and so on; plates, gears and coins are drawn sprites in the same style. Colors are found automatically: for tin, ModJS looks for `tin_ingot`, `tin_dust`, `tin_nugget`, `raw_tin`, `tin_ore` and similar textures in every loaded
mod and the game, and uses the base tone of the first one it finds (so a material another mod already has matches that mod's look). Only when nothing is found does it
use a small built-in fallback, then a color derived from the name. Override any material with
`Unify.colors({ tin: 0xC9D3D9, mythril: 0x7FD6F5 })` (startup) or `colors` in `config/modjs-common.toml`. Without the game's textures (a dedicated server) simple drawn sprites are used, and any PNG
you put in `assets/modjs/textures/item/` wins.
Items Minecraft already has (iron, gold, copper ingots, diamond and so on) are skipped unless you pass `includeVanilla: true`.
Order of choice for the canonical item: `Unify.group(..., {canonical})`, then a ModJS item built with `.unify(tag)`, then the first match in `Unify.prefer`.
Ores in the world: `Unify.ores()` (server script, or `oreWorldgen` / `oreChunks` in `modjs-common.toml`) forces the canonical ore block. `worldgen` (default true)
swaps the ore features of every biome, so new chunks place the canonical block (the same vein size, count and height; every stone and deepslate variant becomes the one
canonical block). `chunks` (default true) converts ore blocks already in chunks as they load. Both only touch ores in unified `c:ores/*` groups.
`Unify.ores({ chunks: false })` leaves existing chunks alone. Worldgen swaps apply when the world or server starts, not on `/reload`.
Not covered: ores a mod places with custom code or as part of structures, and mod ore blocks that carry block state properties (they become the canonical default state).

Fluids: `Unify.fluid('c:oil', {canonical: 'modjs:oil'})`, `Unify.autoFluids(true)` (every `c:` fluid tag) and `event.create('oil').unify('c:oil')` on a fluid builder.
Fluid ids stored under `fluid`, `fluid_id` or `fluidId` keys in recipe JSON are rewritten, so mods that name fluids differently are not covered.
No script needed: ModJS's own settings are in `config/modjs-common.toml` (the game's config folder; a real NeoForge `ModConfigSpec` / Forge `ForgeConfigSpec` file with a comment per setting, on the config screen of NeoForge 1.21.1 and newer), created on first run, `[unify]` table (`registerMaterials`, `materials`, `kinds`, `includeVanilla`, `prefer`, `auto`,
`autoFluids`, `inputs`, `skipMods`, `skipItems`, `skipRecipes`, `swapInventories`, `convertRecipes`; `colors` is a list of `"name=#rrggbb"`). Scripts run after it and override it. Earlier versions kept these in `modjs/config/unify.json`: when the toml does not exist and that file does, every value in it is imported once (once the toml reads back with every value and the old file was read cleanly, the old file is moved to `unify.json.back` with a header line and its exact content; a corrupt or partly readable file stays in place and its bad values use the default and are logged; nothing is imported once the toml exists).
What it changes: recipe outputs and item inputs (any recipe stored as JSON), loot from blocks, mobs, chests and fishing, and items already in
player inventories (checked every two seconds). Each replaced item also gets a 1:1 crafting recipe into the canonical one, and JEI hides the
replaced items on 1.21.1. `/modjs unify` lists every group and the totals.
Not changed: recipe types whose ingredients are not plain item or tag values (some mod machines), items on the ground, world generation (ores keep
coming from the mods that generate them, but they drop the canonical item).

### Splash text and the main menu

```js
ClientEvents.splashes(event => {
  event.add('Made with ModJS!', 'Welcome back');   // add lines
  event.remove('creeper');                          // remove any splash containing the text
  // event.set('Only this one');  event.clear();    // replace or empty the list
});

ClientEvents.titleScreen(event => {
  event.background('panorama');            // or 'dirt', 'mymod:textures/gui/bg.png', or a color like 0x101018
  // event.rotateBackground(['mymod:textures/gui/a.png', 'mymod:textures/gui/b.png'], 12, 1.5);   // crossfade through textures: seconds each, fade seconds; random order every time the menu opens
  event.logo('vanilla');                   // or 'none', or a texture id
  event.showSplash(true);
  event.button('Singleplayer', 'singleplayer');
  event.button('Multiplayer', 'multiplayer');
  event.button('Join the Hub', 'connect:play.example.com');
  event.button('Our Discord', 'url:https://discord.gg/example', { width: 120 });
  event.button('Say hi', () => console.log('hi'), { x: 130, y: 60, width: 60 });   // x: from center, y: from top
  event.button('Quit', 'quit');
  event.text('Welcome to the server', { y: 8, color: 0xFFD700 });
});
```
Button actions: `singleplayer`, `multiplayer`, `options`, `mods`, `languages`, `quit`, `connect:host`, `url:https://...`, or a function.
Buttons without `x`/`y`/`anchor` stack down the middle. `button`, `text` and `input` take `anchor` (`topleft`, `top`, `topright`, `left`, `center`, `right`, `bottomleft`, `bottom`, `bottomright`, as in `Overlay`): `x` and `y` are then offsets from the anchor point and the widget's matching edge or corner aligns to it (`{ anchor: 'left', x: 12, y: -36 }`), recomputed on every resize. `x` and `y` also take `'25%'` of the screen's width or height. If no `titleScreen` handler exists the vanilla menu stays. F3+T applies changes.
The `panorama` background draws the vanilla one on 1.21.1; on 26.1.2 it uses the game's default menu background.
`Client.setWindowTitle(title)` and `Client.setWindowIcon('namespace:textures/gui/icon.png')` change the game window's title and icon (in `startup_scripts` from launch, or immediately in `client_scripts`; pass `null` to restore the default).

### Pause screen

```js
ClientEvents.pauseScreen(event => {
  event.background('default');             // the game dimmed behind it (the usual pause look); or 'dirt', a texture id, or a color like 0x101018
  event.button('Back to Game', 'resume');
  event.button('Options', 'options');
  event.button('Our Discord', 'url:https://discord.gg/example', { width: 120 });
  event.button('Say hi', () => console.log('hi'), { x: 130, y: 60, width: 60 });   // x: from center, y: from top
  event.button('Quit to Title', 'quit');
  event.text('Paused', { y: 8, anchor: 'top', color: 0xFFD700 });
});
```
Edits the in-game Pause menu exactly the way `ClientEvents.titleScreen` edits the main menu: the same `button`, `text`, `input`, `buttonSprites`, `background`, `rotateBackground` and anchor options, and a button callback receives the screen (`getValue`, `setValue`, `close`, `open`). Button actions: `resume` (back to the game; `back` and `backToGame` do the same), `options`, `mods`, `languages`, `quit`, `connect:host`, `url:https://...`, `open:<name>`, `close`, or a function. Buttons without `x`/`y`/`anchor` stack down the middle. Escape resumes the game (`closeOnEsc(false)` to keep it open). If no `pauseScreen` handler exists the vanilla pause menu stays. F3+T applies changes.

### Your own screens

```js
ClientEvents.screens(event => {
  event.create('hub', screen => {
    screen.text('Pick a name', { y: 30 });
    screen.input('name', { placeholder: 'Your name', y: 60, width: 160 });
    screen.button('Go', s => { console.log('hello ' + s.getValue('name')); s.close(); }, { y: 90, width: 80 });
    screen.button('More', 'open:settings', { y: 115, width: 80 });
    screen.button('Close', 'close', { y: 140, width: 80 });
  });
  event.create('settings', screen => screen.button('Back', 'close', { y: 60 }));
});
ClientEvents.keyPressed(e => { if (e.key === 72 && e.action === 1) Client.openScreen('hub'); });   // H
```
A screen config has the same methods as `ClientEvents.titleScreen` plus `input(id, options)` and `closeOnEsc(bool)`; a button callback receives the screen
(`getValue(id)`, `setValue(id, text)`, `close()`, `open(name)`). Button actions also include `close` and `open:<name>`. `Client.openScreen(name)` and `Client.closeScreen()` work from any client script.

### Toasts, tutorial and warnings

```js
Client.hideToasts('tutorial', 'recipe');                 // also system, advancement, all, or a system toast id
ClientEvents.toast(e => { if (e.id === 'unsecure_server_warning') e.setMessage('Chat is not signed here'); });  // e.type, e.id, e.title, e.message, e.hide()
Client.showToast('Title', 'Message');  Client.clearToasts();
Client.disableTutorial();                                // sets the game's tutorial option to none
Client.skipExperimentalWarning();                        // answers "proceed" on the experimental settings warning
```
All of this reaches the game by reflection and class names, so a version that renamed something logs a warning and does nothing. Showing, reading and hiding toasts is checked in a client on every build.

### Block and entity info (Show Me What This Is and Jade)
`InfoEvents` decides what the look-at overlays say. Handlers go in startup scripts (they run on both sides) or client scripts.
```js
InfoEvents.block('mymod:lamp', e => { e.add('Lit', { color: '#ffd24a' }); e.bar('Power', 0.4, '#ffd24a'); e.item('minecraft:coal', 'Fuel', 8); });
InfoEvents.entity('minecraft:cow', e => e.bar('Health', e.entity.getHealth() / e.entity.getMaxHealth(), '#ff5555'));
InfoEvents.block(e => e.hideTag('jade:energy_storage'));   // no id: every block; hideTag is Jade only
```
Event fields: `id`, `kind`, `side`, `detailed`, `x`, `y`, `z`, `state`, `blockEntity`, `entity`, `nbt`. Calls: `add(text, {color, position, item, count})`, `bar(text, fraction, color)`, `item(id, text, count)`, `hideTag(tag)`.
Handlers in startup and server scripts run on the server for blocks with a block entity and for entities, and on the client for plain blocks; client script handlers always run on the client.
`Client.screenshot(name)` (client scripts) saves the current frame, overlays included, to `screenshots/<name>.png` in the game folder; `scripts/info_tour.py` uses it for docs/frames.
Works with SMWTI on every build and Jade on NeoForge 26.x, NeoForge 1.21.1 and 1.20.1 (Jade has no Forge 26.x or Forge 1.21.1 build). Example: `examples/block-info`.

### Recipe viewers (JEI, EMI and REI)

```js
// client_scripts/viewer.js
RecipeViewerEvents.hideItems(event => event.hide('minecraft:dirt', '#minecraft:wool', '@create'));   // id, #tag or @mod
RecipeViewerEvents.addInformation(event => event.add('minecraft:diamond', 'Found deep underground.', 'Needs an iron pickaxe.'));
RecipeViewerEvents.hideCategories(event => event.hide('minecraft:campfire_cooking'));
RecipeViewerEvents.groupItems(event => event.group('Gems', ['minecraft:diamond', '#c:gems'], { icon: 'minecraft:diamond' }));   // viewers with grouping (Barely Enough Items)
```
`groupItems` is read only by viewers that can group items (Barely Enough Items); JEI, EMI and REI ignore it.
Native adapters provide item hiding, information pages and category hiding on the supported targets below.

| Viewer | Supported ModJS targets |
|---|---|
| JEI | Forge and NeoForge 1.20.1 and 1.21.1; NeoForge 26.1.2, 26.2 and 26.3 |
| EMI | Forge and NeoForge 1.20.1; NeoForge 1.21.1 |
| REI | Forge and NeoForge 1.20.1; NeoForge 1.21.1, 26.1.2, 26.2 and 26.3 |

Selectors accept an item id, `#tag`, or `@mod`. Category ids use the viewer's own ids; REI's vanilla
`minecraft:plugins/` prefix and JEI 1.20.1's furnace/campfire/compostable names also accept their
modern vanilla aliases. EMI category hiding removes that category's recipes from its viewer.
Barely Enough Items reads all four events through its own optional bridge; its `hideCategories` can
only hide plugin categories unless BEI is installed on the server too. Viewer hiding does not remove
items or recipes from the game (use `ServerEvents.recipes` for that).


## Helpers

`Item.of`, `Ingredient.of`, `Text.of/red/green/...`, `Utils.runAfter(ticks, fn)`, `Utils.runEvery(ticks, fn)`,
`Utils.server`, `Utils.randomInt`, `Utils.rollChance`, `Utils.runCommand`, `Utils.blockEntity(dimension, x, y, z)`, `JsonIO.read/write/exists` (inside `modjs/`),
`Villagers.addTrade(profession, level, trade)`, `addTrades`, `replaceTrades(profession, level, trades)`, `removeTrades(profession, [level,] filter)` and `clearTrades(profession)` (startup and server scripts) change the trade pools of professions and of `minecraft:wandering_trader`; a trade is `{ give, want (one or two costs), maxUses, xp, priceMultiplier, demand, villagerType, biome, when }`; 26.x writes `villager_trade` files and `<profession>/level_N` tags (conditions are data there, `when` and `demand` are 1.20.1/1.21.1 only), 1.20.1 and 1.21.1 change the trade lists when a world starts. `Villagers.profession(id, { jobSite, secondarySite, requests, workSound, name, texture, trades: { 1: [...], ... } })` (or `StartupEvents.registry('villager_profession', e => e.create(id)...)`) registers a profession and its job site point of interest (startup scripts); the skin is a copy of a vanilla profession skin unless the assets folder has one. `examples/villagers`; wiki page "Villager trades".
`Config.register(name, schema, { side })` declares typed settings kept in `modjs/config/<name>.toml` (`<name>-client.toml`, `<name>-server.toml` for the other sides; TOML with a `#` comment per entry and a `[table]` per group; a config that already has a `<name>.json5` keeps using that JSON file, which is never converted, and a toml wins when both exist): builders `Config.number/integer/bool/string/choice/list/group` (or plain values and nested objects), values as properties (`cfg.speed`, `cfg.nested.limit`), `cfg.get/set/save/reload/onChange`, `Config.get/reload/names/file`. A new file is written with the defaults and a comment per entry; an existing file is never rewritten by a reload (missing entries and wrong or out-of-range values use their defaults with a log line, an unreadable file is left alone); `cfg.save()` writes the whole file, keeping a `.bak` copy of a file edited by hand. The file is polled about once a second and `onChange` runs after edits; `/modjs reload config [name]` reads server and common configs. Not synced to clients. A config is shared by every script of every type: `Config.get(name)` is the same object (null before it is registered, `Config.has(name)` tells), writes are visible at once and reach every `onChange` (server-side callbacks on the server tick, client ones on the client tick); registering a name again keeps the same config object and the values in memory, the latest entries win with one log line, another side is refused with a log line; a script reload keeps configs and other scripts' references. `examples/config`; wiki page "Config files".
`Scoreboard` (server scripts: `addObjective(name[, displayName[, criteria]])`, `removeObjective`, `objectives()`, `get/set/add/reset(holder, objective)`, `has`, `scores(objective)`, `holders()`, `setDisplay(slot, objective)`, teams with `addTeam`, `removeTeam`, `joinTeam`, `leaveTeam`, `teamOf`, `teamMembers`, `setTeamColor`, `setTeamPrefix`, `setTeamSuffix`, `setFriendlyFire`; a holder is a name or a player),
`GameRule.get(name)`, `GameRule.set(name, value)`, `GameRule.list()` (names match with or without underscores and case, so `keepInventory` and `keep_inventory` both work; server scripts only, once a world is loaded),
`Persistent.get/set/has/remove`, `Persistent.store(name)`, `Persistent.player(uuid)`, `Persistent.entity(uuid)`,
`Network.sendToServer/sendToPlayer/sendToAll` with `NetworkEvents.dataReceived('channel', event => event.data)`,
`Platform.mcVersion/isClient()/isLoaded(modId)`, `Platform.supports(id)` (whether this build supports a ModJS feature such as `'enchantment'`; an unknown id is an error that names the id and the nearest ids) and `Platform.features()` (a script array of `{ id, supported, note }`, one per feature: `mob_effect`, `potion`, `brewing`, `sound_event`, `particle_type`, `damage_type`, `enchantment` (Minecraft 1.21 and newer), `block_states`, `recipe_types`, `shape_model`, `block_look`, `block_model_files`, `button_sprites`, `script_packs`, `scripted_block_neighbors`, `slot_rules`, `force_load`, `structure_placement`, `sided_item_access`, `world_fill`, `creative_tab_removal`, `dirt_background`, `fluid_properties` (Forge and NeoForge); the notes say where Forge, Fabric or 1.20.1 differs), the same list `/modjs features` prints; a feature a build lacks reports an error built from the same data, `global` (shared between script types), `console`, `Java.loadClass`.

## Sandbox

ModJS uses a trusted-author model, like KubeJS: scripts run with full Java access and are not sandboxed. Only install
script packs from sources you trust. The class filter blocks a few obvious footguns by default, but it is a convenience
guard, not a security boundary — it does not prevent file, network, reflection, process or thread access, and it can be
bypassed. Treat a script pack as you would any other mod.

There is one availability guard, aimed at bugs rather than malice: each script call (an event handler, a scheduled task,
a loading script) has a wall-clock budget, so a buggy `while (true) {}` is aborted as a script error instead of freezing
the server. The limit is `[script] timeoutSeconds` in `config/modjs-common.toml` (default 5 seconds; set it to 0 or less to
turn the guard off). The default is generous — a normal heavy script is never hit. This is not a sandbox: a trusted script
can still do slow work by raising the limit.

## Script Library

`/modjs library` opens the in-game Script Library browser (and exposes `list`, `enable <id>`, `disable <id>`, and `update <id>` subcommands for operators and server consoles).

- **Storage:** Packages live under `modjs/library/<id>/` with enable/version state in `modjs/library/state.json`. User-configured settings stay in `modjs/config/` so package updates never overwrite your config.
- **Bundled packages:** ModJS ships 25 built-in packages (including `ingame-info`, `vein-miner`, `light-overlay`, `durability-hud`, `death-marker`, `easy-harvest`, `fast-leaf-decay`, `waypoints`, `target-health`, `welcome-kit`, `chunk-bounds`, `inventory-qol`, `auto-equip`, `no-crop-trample`, `sign-editor`, `twerk-grow`, and all wiki/repo examples).
- **Custom `.zip` or folder packages:** Drop a `.zip` or folder containing a `modjs-pack.json` manifest (`id`, `name`, `version`, `description`, `author`, `tags`, `sides`, `requires_restart`, optional `settings_screen`, `files`) plus `startup_scripts/`, `server_scripts/`, `client_scripts/`, `assets/`, or `data/` into `modjs/library/`. Enabled packages are registered as `ScriptManager` roots before startup scripts run.
- **Reload vs. Restart:** Packages with `requires_restart: false` apply immediately with **Apply & Reload** (`/modjs reload` + client resource reload). Packages that register `startup_scripts` or `ClientEvents.keyBindings` note when a game restart is needed.

## Developing ModJS

Each version is its own Gradle build: `cd forge-26.1.2 && ./gradlew build` (Gradle 9.3+, Java 25) or
`cd forge-1.21.1 && ./gradlew build` (Gradle 8.14, Java 21). `common/` is shared. `./gradlew runGameTestServer` starts a
headless server with `-Dmodjs.selftest=true`, which posts real Forge events for a test player and prints
`SELFTEST PASS/FAIL` lines (scripts in `smoke-test/server_scripts/selftest.js`).

### Block- and loop-local variables in Rhino

ModJS currently embeds Rhino 1.9.3 in interpreted ES6 mode. Because of an upstream limitation in Rhino 1.9.3's parser (`Parser.defineSymbol` scopes `const` to the enclosing function or script instead of the block), even under `Context.VERSION_ES6` and `Context.VERSION_ECMASCRIPT`:

- A `const` declared inside sibling `if` or `{ ... }` blocks throws `redeclaration of const <name>.`.
- A `const` declared inside a repeated `for` or `while` loop block retains its first value on later iterations.

Use `let` (which is properly block-scoped in Rhino 1.9.3) or distinct variable names for values declared inside sibling blocks and loops. Top-level constants and constants in separately invoked functions are unaffected.

## Dump and editor support

`/modjs dump` writes the game's registries, tags, block states, recipes, command tree, game rules, mods and (from a client) language keys and resource pack file ids to `modjs/probe/data/*.json`, and typings built from them to `modjs/probe/*.d.ts` (`ids.d.ts`, `tags.d.ts`, `states.d.ts`, `recipes.d.ts`, `overloads.d.ts`, `api.d.ts`). Operators can run it, and anyone in single player. `vscode-modjs/` holds a VS Code extension that reads these files for completion, hover, go to definition and warnings for unknown ids and event names. The wiki page [[folder-layout]] has the file list.

