// Welcome & Starter Kit (Client): displays a welcome screen on first join.

(function () {
  function claim(kit, screen) {
    Network.sendToServer('welcome_kit:claim', { kit: kit });
    screen.close();
  }

  ClientEvents.screens(event => {
    event.create('welcome_kit_screen', screen => {
      screen.closeOnEsc(false);
      screen.text('Welcome to the World!', { y: 24, color: 0xFFD27A });
      screen.text('Pick a starter kit to begin your adventure:', { y: 40, color: 0xCCCCCC });
      screen.button('Miner Kit (Pickaxe, Torches, Bread)', s => claim('miner', s), { y: 72, width: 220, icon: 'minecraft:stone_pickaxe' });
      screen.button('Builder Kit (Axe, Planks, Glass)', s => claim('builder', s), { y: 98, width: 220, icon: 'minecraft:oak_planks' });
      screen.button('Explorer Kit (Sword, Boat, Compass)', s => claim('explorer', s), { y: 124, width: 220, icon: 'minecraft:compass' });
    });
  });

  NetworkEvents.dataReceived('welcome_kit:open', () => {
    Client.openScreen('welcome_kit_screen');
  });
})();
