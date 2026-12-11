// The content the wiki screenshots show: items, blocks, fluids, tools, armor, tabs and entities, as the wiki pages define them.
StartupEvents.registry('creative_tab', event => {
  event.create('gems').displayName('Gems').icon('modjs:ruby');
  event.create('ruby_stuff').displayName('Ruby').icon('modjs:ruby');
});
StartupEvents.registry('tool_tier', e => e.create('ruby').uses(900).speed(8).attackDamage(3).level('diamond').enchantability(15).repair('minecraft:diamond'));
StartupEvents.registry('armor_material', e => e.create('ruby').durability(30).defense(3, 8, 6, 3).toughness(1).repair('minecraft:diamond').color(0xD81E3C));
StartupEvents.registry('item', event => {
  event.create('ruby').displayName('Ruby').tooltip('Shiny').rarity('epic').glow(true).maxStackSize(16).tab('modjs:gems');
  event.create('sapphire').displayName('Sapphire').tab('modjs:gems');
  event.create('flint_pickaxe').tool('pickaxe', 'stone').displayName('Flint Pickaxe');
  event.create('iron_cap').armor('helmet', 'iron').displayName('Iron Cap');
  event.create('ruby_pickaxe').tool('pickaxe', 'modjs:ruby').displayName('Ruby Pickaxe').tab('modjs:ruby_stuff');
  event.create('ruby_sword').tool('sword', 'modjs:ruby').displayName('Ruby Sword').tab('modjs:ruby_stuff');
  event.create('ruby_helmet').armor('helmet', 'ruby').displayName('Ruby Helmet');
  event.create('ruby_chestplate').armor('chestplate', 'ruby').displayName('Ruby Chestplate');
  event.create('ruby_leggings').armor('leggings', 'ruby').displayName('Ruby Leggings');
  event.create('ruby_boots').armor('boots', 'ruby').displayName('Ruby Boots');
  event.create('raw_zircon').displayName('Raw Zircon');
});
StartupEvents.modifyCreativeTab('minecraft:ingredients', event => event.add('modjs:ruby', 'modjs:sapphire'));
StartupEvents.modifyCreativeTab('minecraft:tools_and_utilities', event => {
  event.remove('minecraft:wooden_pickaxe', 'minecraft:stone_pickaxe');
});
StartupEvents.modifyCreativeTab('minecraft:redstone_blocks', event => {
  event.removeAll();
  event.add('modjs:ruby', 'modjs:sapphire');
});
StartupEvents.registry('block', event => {
  event.create('ruby_block').displayName('Block of Ruby').hardness(5).resistance(6).requiresTool(true).lightLevel(7).tab('modjs:ruby_stuff');
  event.create('ruby_slab').type('slab').hardness(3).displayName('Ruby Slab');
  event.create('ruby_stairs').type('stairs').hardness(3).displayName('Ruby Stairs');
  event.create('ruby_wall').type('wall').hardness(3).displayName('Ruby Wall');
  event.create('ruby_fence').type('fence').hardness(3).displayName('Ruby Fence');
  event.create('ruby_lamp').lightLevel(15);
  event.create('crate').displayName('Crate').hardness(2).container(3);
  event.create('ruby_ore_block').displayName('Ruby Ore').hardness(3).requiresTool(true).drops('modjs:ruby');
  event.create('zircon_ore').displayName('Zircon Ore').hardness(3).requiresTool(true).drops('modjs:raw_zircon');
  event.create('ruby_plate').shape([0, 0, 0, 16, 2, 16]);
  event.create('ruby_post').shape([[6, 0, 6, 10, 16, 10], [0, 10, 6, 16, 14, 10]]);
  event.create('state_lamp').texture('modjs:block/state_lamp_off').property('lit', false).stateTexture({ lit: true }, 'modjs:block/state_lamp_on');
  event.create('state_crop').texture('modjs:block/state_crop_young').shape([[2, 0, 2, 14, 5, 14]]).property('age', 0, 3)
    .stateModel({ age: 3 }, 'modjs:block/state_crop_ripe');
  event.create('ruby_glass').noOcclusion().renderType('translucent');
  event.create('clear_pane').noOcclusion().renderType('cutout');
  event.create('crusher').displayName('Crusher').hardness(3)
    .inventory({ slots: [{ x: 44, y: 35, accepts: ['minecraft:cobblestone'] }, { x: 116, y: 35, output: true }] })
    .onTick(5, be => {
      if (be.getData('filled') === true) return;
      be.setData('filled', true);
      console.log('WIKI-TOUR crusher: insert dirt into the cobblestone slot -> ' + be.insert('minecraft:dirt', 1) + ', insert gravel -> ' + be.insert('minecraft:gravel', 1) + ' (slots now ' + be.getItemId(0) + ', ' + be.getItemId(1) + ')');
      be.setItem(0, 'minecraft:cobblestone', 16);
      be.setItem(1, 'minecraft:gravel', 8);
    })
    .screen(screen => screen.text('Crusher', { x: 8, y: 6, left: true, color: 0x404040 }));
});
StartupEvents.registry('fluid', event => event.create('goo').color(0x44FF44).luminosity(15).density(1500));
BlockEvents.modification(event => {
  event.modify('minecraft:stone', block => { block.lightEmission = 5; });
  event.modify('minecraft:dirt', block => { block.lightEmission = 4; });
});
ItemEvents.modification(event => event.modify('minecraft:ender_pearl', item => { item.rarity = 'epic'; }));
Unify.materials({ materials: ['tin'], kinds: ['ingot', 'raw', 'ore'] });

StartupEvents.registry('entity_type', event => {
  event.create('ruby_golem').name('Ruby Golem').ai('hostile').model('humanoid').size(0.8, 2.0).health(40).spawnEgg(0xa31621, 0xf2c14e);
  event.create('ruby_pig').name('Ruby Pig').ai('passive').model('pig').category('creature').size(0.9, 0.9).health(10).spawnEgg('#ff5577', '#ffd0d8');
  event.create('crystal_beast').name('Crystal Beast').ai('none').clearGoals().size(1.4, 1.6).health(30).noSpawnEgg()
    .geometry('modjs:models/entity/crystal_beast.geo.json').texture('modjs:textures/entity/crystal_beast.png')
    .animations('modjs:animations/crystal_beast.animation.json').animation('attack', 'animation.crystal_beast.bite')
    .goal(1, { canUse: mob => global.wikiWalk === true, tick: mob => { mob.moveTo(mob.x + 8, mob.y, mob.z, 1.0); } });
  event.create('glow_moth').name('Glow Moth').movement('fly').ai('none').size(0.6, 0.5).health(4).speed(0.3).noSpawnEgg()
    .geometry('modjs:models/entity/glow_moth.geo.json').texture('modjs:textures/entity/glow_moth.png').animations('modjs:animations/glow_moth.animation.json');
  event.create('reef_shark').name('Reef Shark').movement('swim').ai('none').size(1.3, 0.7).health(24).speed(0.2).noSpawnEgg()
    .geometry('modjs:models/entity/reef_shark.geo.json').texture('modjs:textures/entity/reef_shark.png').animations('modjs:animations/reef_shark.animation.json');
});
