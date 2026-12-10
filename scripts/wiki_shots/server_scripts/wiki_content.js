DimensionEvents.add(event => {
  event.add('mymod:natural', { generator: 'overworld' });
  event.add('mymod:skyblock', { generator: 'void' });
  event.add('mymod:flat', { generator: 'flat', layers: [{ block: 'minecraft:bedrock', height: 1 }, { block: 'minecraft:stone', height: 3 }, { block: 'minecraft:grass_block', height: 1 }], biome: 'minecraft:plains' });
  event.addType('mymod:bright', { base: 'minecraft:overworld', set: { ambient_light: 0.5, coordinate_scale: 4 } });
  event.add('mymod:bright_flat', { generator: 'flat', layers: [{ block: 'minecraft:stone', height: 3 }], biome: 'minecraft:plains', type: 'mymod:bright' });
});
WorldgenEvents.add(event => {
  event.addOre({ id: 'ruby_ore', block: 'modjs:ruby_ore_block', size: 12, count: 40, minY: -32, maxY: 48 });
  event.addOre({ id: 'tin_ore', block: 'modjs:tin_ore', size: 8, count: 40, minY: 40, maxY: 64 });
});
ServerEvents.blockLootTables(event => event.addSimpleBlock('minecraft:stone', 'minecraft:gravel'));
ServerEvents.advancements(event => event.add('mypack:story/ruby', { parent: 'minecraft:story/mine_stone', icon: 'minecraft:diamond', title: 'Ruby!', description: 'Found a ruby', frame: 'goal',
  criteria: { got: 'minecraft:impossible' } }));
ServerEvents.recipes(event => event.shaped('modjs:ruby', ['DD', 'DD'], { D: 'minecraft:diamond' }));
Unify.auto('all');
EntityEvents.spawned(e => {
  const id = String(e.entityId);
  if (id === 'modjs:crystal_beast') global.wikiBeast = e.entity;
});

BlockEvents.rightClicked('minecraft:gold_block', event => {
  const changed = event.world.fill(event.x - 2, event.y + 1, event.z - 2, event.x + 2, event.y + 1, event.z + 2, 'minecraft:glass');
  event.tell('Placed ' + changed + ' glass blocks');
  console.log('WIKI-TOUR world.fill changed ' + changed);
});
