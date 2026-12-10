ClientEvents.lang('en_us', event => {
  event.renameItem('minecraft:diamond', 'Shiny Rock');
  event.renameBlock('minecraft:stone', 'Plain Rock');
  event.renameEntity('minecraft:zombie', 'Shambler');
});
ItemEvents.tooltip(event => {
  event.add('minecraft:diamond', 'Worth a fortune');
  event.add('minecraft:apple', 'Crunchy');
});
