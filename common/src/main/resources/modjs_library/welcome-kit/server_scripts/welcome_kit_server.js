// Welcome & Starter Kit (Server): prompts first-time players to choose a starter kit.

(function () {
  const KITS = {
    miner: ['minecraft:stone_pickaxe', '16x minecraft:torch', '8x minecraft:bread'],
    builder: ['minecraft:stone_axe', '64x minecraft:oak_planks', '16x minecraft:glass', '8x minecraft:bread'],
    explorer: ['minecraft:stone_sword', 'minecraft:oak_boat', 'minecraft:compass', '12x minecraft:cooked_beef']
  };

  PlayerEvents.loggedIn(event => {
    if (!event.player) return;
    const store = Persistent.player(event.player.getStringUUID());
    if (!store.get('welcomed')) {
      Utils.runAfter(20, () => {
        Network.sendToPlayer(event.player, 'welcome_kit:open', {});
      });
    }
  });

  NetworkEvents.dataReceived('welcome_kit:claim', event => {
    if (!event.player || !event.data) return;
    const store = Persistent.player(event.player.getStringUUID());
    if (store.get('welcomed')) return;
    const kitId = String(event.data.kit || 'miner');
    const items = KITS[kitId] || KITS.miner;
    items.forEach(spec => {
      const parts = spec.split('x ');
      const count = parts.length === 2 ? parts[0] : '1';
      const id = parts.length === 2 ? parts[1] : parts[0];
      event.runCommand('give ' + event.player.getName().getString() + ' ' + id + ' ' + count);
    });
    store.set('welcomed', true);
    event.player.sendSystemMessage(Text.green('Starter kit "' + kitId + '" claimed!'));
  });
})();
