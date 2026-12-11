// Recipes of the self test's script recipe types, added from a script like any other recipe.
ServerEvents.recipes(e => {
  e.custom('modjs_test:crushing', {
    ingredients: [{ item: 'minecraft:cobblestone', count: 2 }],
    results: [{ id: 'minecraft:gravel', count: 2 }],
    time: 100,
    data: { xp: 3, tier: 'basic' }
  }).id('modjs_test:crush_gravel');
  e.custom('modjs_test:crushing', {
    ingredients: [{ item: 'minecraft:cobblestone', count: 5 }],
    results: [{ id: 'minecraft:gravel', count: 9 }],
    time: 300
  }).id('modjs_test:crush_big');
  e.custom('modjs_test:crushing', {
    ingredients: [{ tag: 'minecraft:logs' }, 'minecraft:stick*2'],
    results: [{ id: 'minecraft:charcoal' }, { id: 'minecraft:flint', chance: 0.5 }],
    time: 60
  }).id('modjs_test:crush_logs');
  e.custom('modjs_test:washing', { ingredients: ['minecraft:sand'], results: ['minecraft:clay_ball'] }).id('modjs_test:wash_sand');
  e.remove({ type: 'modjs_test:washing' });
  e.replaceOutput({ id: 'modjs_test:crush_logs' }, 'minecraft:flint', 'minecraft:sand');
});
