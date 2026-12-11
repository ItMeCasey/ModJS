// Drives the wiki screenshot tour: builds each scene with commands, asks the client for a screenshot, waits for it, goes on.
// The client side is client_scripts/wiki_tour_client.js. Requests and answers travel through `global`.
(function () {
  const CX = 5000, CY = 100, CZ = 5000;
  let player = null, started = false, index = -1, sceneTicks = 0, requested = null, requestId = 0;
  const run = c => Utils.runCommand(c);
  const log = m => console.log('WIKI-TOUR ' + m);
  const tp = (x, y, z, yaw, pitch) => run('tp ' + player + ' ' + x + ' ' + y + ' ' + z + ' ' + (yaw || 0) + ' ' + (pitch || 0));
  const give = s => run('give ' + player + ' ' + s);
  const at = (x, y, z, c) => run('execute positioned ' + x + ' ' + y + ' ' + z + ' run ' + c);
  const summon = (id, x, y, z, nbt) => run('summon ' + id + ' ' + x + ' ' + y + ' ' + z + ' {NoAI:1b,Silent:1b,PersistenceRequired:1b' + (nbt ? ',' + nbt : '') + '}');
  const stage = () => {
    run('forceload add ' + (CX - 24) + ' ' + (CZ - 24) + ' ' + (CX + 24) + ' ' + (CZ + 24));
    run('fill ' + (CX - 20) + ' ' + (CY - 3) + ' ' + (CZ - 20) + ' ' + (CX + 20) + ' ' + (CY - 1) + ' ' + (CZ + 20) + ' minecraft:dirt');
    run('fill ' + (CX - 20) + ' ' + (CY - 1) + ' ' + (CZ - 20) + ' ' + (CX + 20) + ' ' + (CY - 1) + ' ' + (CZ + 20) + ' minecraft:grass_block');
    run('fill ' + (CX - 20) + ' ' + CY + ' ' + (CZ - 20) + ' ' + (CX + 20) + ' ' + (CY + 14) + ' ' + (CZ + 20) + ' minecraft:air');
  };
  const reset = (mode, time) => {
    run('gamerule sendCommandFeedback false'); run('gamerule logAdminCommands false');
    run('gamemode ' + (mode || 'creative') + ' ' + player);
    run('clear ' + player);
    run('kill @e[type=!player,type=!minecraft:item_display,distance=..200]');
    run('time set ' + (time === undefined ? 'noon' : time));
    run('weather clear');
    run('effect clear ' + player);
    stage();
  };
  // the player stands 4 blocks south of the center looking north (yaw 180)
  const look = (dist, height, yaw, pitch) => tp(CX + 0.5, CY + (height || 0), CZ + 0.5 + (dist === undefined ? 4 : dist), yaw === undefined ? 180 : yaw, pitch || 0);
  const view = (opts) => Object.assign({ hide: true, wait: 10 }, opts);

  const scenes = [
    // ---- inventories and tooltips
    { name: 'gui-ruby', setup: () => { reset('survival'); give('modjs:ruby 16'); }, shot: { gui: 'inventory', hover: 'modjs:ruby', wait: 15 } },
    { name: 'gui-flint-pickaxe', setup: () => { reset('survival'); give('modjs:flint_pickaxe'); }, shot: { gui: 'inventory', hover: 'modjs:flint_pickaxe', wait: 15 } },
    { name: 'gui-diamond', setup: () => { reset('survival'); give('minecraft:diamond'); }, shot: { gui: 'inventory', hover: 'minecraft:diamond', wait: 15 } },
    { name: 'gui-apple', setup: () => { reset('survival'); give('minecraft:apple'); }, shot: { gui: 'inventory', hover: 'minecraft:apple', wait: 15 } },
    { name: 'gui-stone', setup: () => { reset('survival'); give('minecraft:stone'); }, shot: { gui: 'inventory', hover: 'minecraft:stone', wait: 15 } },
    { name: 'gui-ender-pearl', setup: () => { reset('survival'); give('minecraft:ender_pearl'); }, shot: { gui: 'inventory', hover: 'minecraft:ender_pearl', wait: 15 } },
    { name: 'gui-golem-egg', setup: () => { reset('survival'); give('modjs:ruby_golem_spawn_egg'); }, shot: { gui: 'inventory', hover: 'modjs:ruby_golem_spawn_egg', wait: 15 } },
    { name: 'creative-gems', setup: () => reset('creative'), shot: { gui: 'creative', tab: 'Gems', wait: 15 } },
    { name: 'creative-ruby', setup: () => reset('creative'), shot: { gui: 'creative', tab: 'Ruby', wait: 15 } },
    { name: 'creative-ingredients', setup: () => reset('creative'), shot: { gui: 'creative', tab: 'Ingredients', scroll: 40, wait: 15 } },
    { name: 'creative-zombie-egg', setup: () => reset('creative'), shot: { gui: 'creative', tab: 'Spawn Eggs', scroll: 80, hover: 'minecraft:zombie_spawn_egg', wait: 18 } },
    // ---- creative tabs, world access, block look and shape, slot rules (the new wiki entries)
    { name: 'creative-tools', setup: () => reset('creative'), shot: { gui: 'creative', tab: 'Tools & Utilities', wait: 15 } },
    { name: 'creative-removeall', setup: () => reset('creative'), shot: { gui: 'creative', tab: 'Redstone Blocks', wait: 15 } },
    { name: 'world-fill', setup: () => { reset('creative'); global.wikiFillView = true; run('fill ' + (CX - 1) + ' ' + CY + ' ' + (CZ + 6) + ' ' + (CX + 1) + ' ' + (CY + 3) + ' ' + (CZ + 7) + ' minecraft:stone');
      run('setblock ' + CX + ' ' + CY + ' ' + CZ + ' minecraft:gold_block'); look(4, 0, 180, 16); }, shot: { gui: 'block', hide: true, wait: 30 } },
    { name: 'block-shape', setup: () => { reset('creative'); run('setblock ' + (CX - 2) + ' ' + CY + ' ' + CZ + ' modjs:ruby_plate'); run('setblock ' + CX + ' ' + CY + ' ' + CZ + ' modjs:ruby_post');
      run('setblock ' + (CX + 2) + ' ' + CY + ' ' + CZ + ' modjs:ruby_block'); look(4, 0, 180, 12); }, shot: view({ wait: 20 }) },
    { name: 'block-glass', setup: () => { reset('creative');
      for (let x = -2; x <= 2; x++) for (let y = 0; y <= 1; y++) run('setblock ' + (CX + x) + ' ' + (CY + y) + ' ' + (CZ - 2) + ' minecraft:stone_bricks');
      run('setblock ' + (CX - 1) + ' ' + CY + ' ' + (CZ - 2) + ' minecraft:gold_block'); run('setblock ' + (CX + 1) + ' ' + CY + ' ' + (CZ - 2) + ' minecraft:emerald_block');
      run('setblock ' + (CX - 1) + ' ' + CY + ' ' + CZ + ' modjs:ruby_glass'); run('setblock ' + (CX + 1) + ' ' + CY + ' ' + CZ + ' modjs:clear_pane'); look(4, 0, 180, 14); }, shot: view({ wait: 20 }) },
    { name: 'block-states', setup: () => { reset('creative', 18000);
      run('setblock ' + (CX - 3) + ' ' + CY + ' ' + CZ + ' modjs:state_lamp[lit=false]'); run('setblock ' + (CX - 1) + ' ' + CY + ' ' + CZ + ' modjs:state_lamp[lit=true]');
      run('setblock ' + (CX + 1) + ' ' + CY + ' ' + CZ + ' modjs:state_crop[age=1]'); run('setblock ' + (CX + 3) + ' ' + CY + ' ' + CZ + ' modjs:state_crop[age=3]');
      look(5, 0, 180, 18); }, shot: view({ wait: 20 }) },
    { name: 'crusher-slots', setup: () => { reset('creative'); run('setblock ' + CX + ' ' + CY + ' ' + CZ + ' modjs:crusher'); look(2, 0, 180, 20); }, shot: { gui: 'block', wait: 20 } },
    // ---- blocks and fluids
    { name: 'block-ruby', setup: () => { reset('creative', 18000); run('setblock ' + CX + ' ' + CY + ' ' + CZ + ' modjs:ruby_block'); look(3, 0, 180, 25); }, shot: view({ wait: 20 }) },
    { name: 'block-shapes', setup: () => { reset('creative'); ['ruby_slab', 'ruby_stairs[facing=south]', 'ruby_wall', 'ruby_fence'].forEach((b, i) => run('setblock ' + (CX - 3 + i * 2) + ' ' + CY + ' ' + CZ + ' modjs:' + b)); look(5, 1, 160, 32); }, shot: view({ wait: 20 }) },
    { name: 'block-lamp', setup: () => { reset('creative', 18000); run('setblock ' + CX + ' ' + CY + ' ' + CZ + ' modjs:ruby_lamp'); look(4, 0, 180, 20); }, shot: view({ wait: 20 }) },
    { name: 'block-crate', setup: () => { reset('survival'); run('setblock ' + CX + ' ' + CY + ' ' + CZ + ' modjs:crate'); run('data merge block ' + CX + ' ' + CY + ' ' + CZ + ' {}'); look(2, 0, 180, 20); },
      shot: { gui: 'block', wait: 20 } },
    { name: 'fluid-goo', setup: () => { reset('creative'); run('fill ' + (CX - 2) + ' ' + (CY - 1) + ' ' + (CZ - 2) + ' ' + (CX) + ' ' + (CY - 1) + ' ' + CZ + ' modjs:goo'); give('modjs:goo_bucket'); look(5, 0, 180, 35); }, shot: view({ hide: false, wait: 40 }) },
    { name: 'fluid-glow', setup: () => { reset('creative', 18000); run('fill ' + (CX - 2) + ' ' + (CY - 1) + ' ' + (CZ - 2) + ' ' + (CX) + ' ' + (CY - 1) + ' ' + CZ + ' modjs:goo'); look(5, 0, 180, 30); }, shot: view({ wait: 40 }) },
    { name: 'stone-light', setup: () => { reset('creative', 18000); for (let i = 0; i < 3; i++) run('setblock ' + (CX - 1 + i) + ' ' + CY + ' ' + CZ + ' minecraft:stone'); look(3, 0, 180, 25); }, shot: view({ wait: 20 }) },
    { name: 'dirt-light', setup: () => { reset('creative', 18000); for (let i = 0; i < 3; i++) run('setblock ' + (CX - 1 + i) + ' ' + CY + ' ' + CZ + ' minecraft:dirt'); look(3, 0, 180, 25); }, shot: view({ wait: 20 }) },
    { name: 'loot-drop', setup: () => { reset('creative'); run('setblock ' + CX + ' ' + CY + ' ' + (CZ - 1) + ' minecraft:stone'); give('minecraft:stone_pickaxe'); look(2, 0, 180, 10); run('setblock ' + CX + ' ' + CY + ' ' + (CZ - 1) + ' minecraft:air destroy'); },
      shot: view({ hide: false, wait: 15 }) },
    // ---- worn gear
    { name: 'armor-cap', setup: () => { reset('creative'); run('item replace entity ' + player + ' armor.head with modjs:iron_cap'); look(3, 0, 0, 5); }, shot: view({ third: 'front', wait: 25 }) },
    { name: 'armor-ruby', setup: () => { reset('creative'); [['head', 'helmet'], ['chest', 'chestplate'], ['legs', 'leggings'], ['feet', 'boots']].forEach(p => run('item replace entity ' + player + ' armor.' + p[0] + ' with modjs:ruby_' + p[1]));
      give('modjs:ruby_pickaxe'); give('modjs:ruby_sword'); look(3, 0, 0, 5); }, shot: view({ third: 'front', wait: 25 }) },
    // ---- entities
    { name: 'ent-golem', setup: () => { reset('creative'); summon('modjs:ruby_golem', CX + 0.5, CY, CZ - 1, 'Rotation:[0f,0f]'); look(4, 0, 180, 3); }, shot: view({ wait: 20 }) },
    { name: 'ent-pigs', setup: () => { reset('creative'); summon('modjs:ruby_pig', CX - 1, CY, CZ - 1, 'Rotation:[20f,0f]'); summon('minecraft:pig', CX + 1.2, CY, CZ - 1, 'Rotation:[-20f,0f]'); look(4, 0, 180, 8); }, shot: view({ wait: 20 }) },
    { name: 'ent-beast-idle', setup: () => { reset('creative'); global.wikiWalk = false; summon('modjs:crystal_beast', CX + 0.5, CY, CZ - 1, 'Rotation:[-35f,0f]'); look(5, 0, 180, 5); }, shot: view({ wait: 30 }) },
    { name: 'ent-beast-walk', setup: () => { reset('creative'); global.wikiWalk = true; run('summon modjs:crystal_beast ' + (CX - 6) + ' ' + CY + ' ' + (CZ - 2) + ' {PersistenceRequired:1b,Silent:1b,Rotation:[-90f,0f]}'); look(5, 0, 150, 8); }, shot: view({ wait: 50 }) },
    { name: 'ent-beast-attack', setup: () => { reset('creative'); global.wikiWalk = false; summon('modjs:crystal_beast', CX + 0.5, CY, CZ - 1, 'Rotation:[-35f,0f]'); look(5, 0, 180, 5);
      Utils.runAfter(40, () => { try { global.wikiBeast.swing(Java.loadClass('net.minecraft.world.InteractionHand').MAIN_HAND); } catch (e) { log('swing failed ' + e); } }); }, shot: view({ wait: 43 }) },
    { name: 'ent-movement', setup: () => { reset('creative'); run('fill ' + (CX - 7) + ' ' + CY + ' ' + (CZ - 4) + ' ' + (CX - 1) + ' ' + (CY + 3) + ' ' + (CZ + 1) + ' minecraft:glass hollow');
      run('fill ' + (CX - 6) + ' ' + (CY + 1) + ' ' + (CZ - 3) + ' ' + (CX - 2) + ' ' + (CY + 2) + ' ' + CZ + ' minecraft:water'); summon('modjs:reef_shark', CX - 4, CY + 1, CZ - 1.5, 'Rotation:[90f,0f]');
      summon('modjs:glow_moth', CX + 3, CY + 2, CZ - 1.5, 'Rotation:[-20f,10f]'); look(9, 1, 180, 5); }, shot: view({ wait: 40 }) },
    // ---- particles
    { name: 'particles-flame', setup: () => { reset('creative'); look(4, 0, 180, 0); Utils.runAfter(8, () => Utils.spawnParticles('minecraft:overworld', 'minecraft:flame', CX + 0.5, CY + 1, CZ - 0.5, 20, 0.3, 0.3, 0.3, 0.02, true)); }, shot: view({ wait: 13 }) },
    { name: 'particles-dust', setup: () => { reset('creative'); look(4, 0, 180, 0); Utils.runAfter(8, () => Utils.spawnParticles('minecraft:overworld', 'minecraft:dust{color:[1.0,0.0,0.0],scale:1.0}', CX + 0.5, CY + 1, CZ - 0.5, 40, 0.4, 0.4, 0.4, 0.0, true)); }, shot: view({ wait: 13 }) },
    // ---- advancements
    { name: 'adv-toast', setup: () => { reset('creative'); Utils.runAfter(40, () => Utils.grantAdvancement(player, 'mypack:story/ruby')); }, shot: { hide: false, wait: 70, toasts: true } },
    { name: 'adv-screen', setup: () => { reset('creative'); }, shot: { hide: false, gui: 'advancements', wait: 30 } },
    // ---- chat
    { name: 'chat-colors', setup: () => { reset('survival'); run('tellraw ' + player + ' [{"text":"Welcome back!","color":"gold"}]'); run('tellraw ' + player + ' [{"text":"Warning","color":"red"}]'); }, shot: { hide: false, chat: true, keep: true, wait: 10 } },
    { name: 'chat-hand', setup: () => { reset('survival'); run('gamerule sendCommandFeedback true'); give('minecraft:diamond_pickaxe');  }, shot: { hide: false, chat: true, cmd: 'modjs hand', wait: 12 } },
    { name: 'chat-inventory', setup: () => { reset('survival'); run('gamerule sendCommandFeedback true'); give('minecraft:diamond_pickaxe'); run('item replace entity ' + player + ' armor.chest with minecraft:iron_chestplate'); run('item replace entity ' + player + ' weapon.offhand with minecraft:shield');
      }, shot: { hide: false, chat: true, cmd: 'modjs inventory', wait: 12 } },
    { name: 'chat-errors', setup: () => { reset('survival'); run('gamerule sendCommandFeedback true');  }, shot: { hide: false, chat: true, cmd: 'modjs errors', wait: 12 } },
    { name: 'chat-status', setup: () => { reset('survival'); run('gamerule sendCommandFeedback true');  }, shot: { hide: false, chat: true, cmd: 'modjs status', wait: 12 } },
    { name: 'chat-unify', setup: () => { reset('survival'); run('gamerule sendCommandFeedback true');  }, shot: { hide: false, chat: true, cmd: 'modjs unify', wait: 14 } },
    { name: 'chat-dump', setup: () => { reset('survival'); run('gamerule sendCommandFeedback true');  }, shot: { hide: false, chat: true, cmd: 'modjs dump', wait: 160 } },
    { name: 'chat-kit', setup: () => { reset('survival'); ['minecraft:bread 16', 'minecraft:stone_pickaxe', 'minecraft:torch 32'].forEach(s => give(s)); run('tellraw ' + player + ' [{"text":"Here is your starter kit","color":"green"}]'); }, shot: { hide: false, chat: true, keep: true, wait: 10 } },
    // ---- dimensions
    { name: 'dim-void', setup: () => { reset('creative'); run('execute in mymod:skyblock run forceload add -8 -8 8 8'); run('execute in mymod:skyblock run fill -2 99 -2 2 99 2 minecraft:stone'); run('execute in mymod:skyblock run tp ' + player + ' 0 100 0 0 20'); }, shot: { hide: false, wait: 50 } },
    { name: 'dim-flat', setup: () => { reset('creative'); run('execute in mymod:flat run forceload add -8 -8 8 8'); run('execute in mymod:flat run tp ' + player + ' 0 -58 0 0 15'); }, shot: { hide: true, wait: 50 } },
    { name: 'dim-bright', setup: () => { reset('creative', 18000); run('execute in mymod:bright_flat run forceload add -8 -8 8 8'); run('execute in mymod:bright_flat run tp ' + player + ' 0 -60 0 0 15'); }, shot: { hide: true, wait: 50 } },
    { name: 'dim-island', setup: () => { reset('creative'); const id = 'mymod:wikiisland'; Dimensions.create(id, { generator: 'void' }); run('execute in ' + id + ' run setblock 0 63 0 minecraft:stone'); Dimensions.teleport(Utils.server.getPlayerList().getPlayerByName(player), id, 0.5, 64, 0.5); }, shot: { hide: false, wait: 60 } },
    { name: 'dim-hub-island', setup: () => { reset('creative'); const id = 'mymod:wikihub'; Dimensions.create(id, { generator: 'void' }); run('execute in ' + id + ' run setblock 0 63 0 minecraft:grass_block'); run('execute in ' + id + ' run setblock 0 64 0 minecraft:oak_sapling');
      Dimensions.teleport(Utils.server.getPlayerList().getPlayerByName(player), id, 0.5, 65, 0.5); }, shot: { hide: false, third: 'back', wait: 60 } },
    // ---- ore in new chunks
    { name: 'ore-tunnel', setup: () => { reset('creative'); run('forceload add 20000 20000 20040 20040'); },
      next: 'ore-tunnel-2', shot: null },
  ];
  scenes.push({ name: 'ore-tunnel-2', setup: () => { tp(20000.5, -4, 20000.5, 90, 0); }, shot: null });
  scenes.pop(); scenes.pop();
  scenes.push({ name: 'scoreboard-sidebar', setup: () => { reset('creative'); run('scoreboard objectives remove kills'); Scoreboard.addObjective('kills', 'Kills'); Scoreboard.set(player, 'kills', 12); Scoreboard.set('Alex', 'kills', 7); Scoreboard.set('Sam', 'kills', 3); Scoreboard.setDisplay('sidebar', 'kills'); look(4, 0, 180, 5); }, shot: view({ hide: false, wait: 20 }) });
  const oreScene = (name, y, minX, block) => scenes.push({ name: name, setup: () => {
    reset('creative');
    run('execute in mymod:natural run forceload add ' + minX + ' 0 ' + (minX + 40) + ' 16');
    run('effect give ' + player + ' minecraft:night_vision infinite 0 true');
    Utils.runAfter(220, () => {
      run('execute in mymod:natural run fill ' + minX + ' ' + y + ' -1 ' + (minX + 24) + ' ' + (y + 3) + ' 1 minecraft:air');
      // custom dimensions get no generated features here, so the shot places a vein by hand
      [[5, 0, -2], [6, 1, -2], [6, 0, -2], [7, 1, -2], [9, 2, 2], [10, 2, 2], [10, 1, 2], [11, 2, 2], [13, 0, -2], [14, 1, -2], [14, 0, -2]].forEach(o =>
        run('execute in mymod:natural run setblock ' + (minX + o[0]) + ' ' + (y + o[1]) + ' ' + o[2] + ' ' + block));
      Utils.runAfter(10, () => run('execute in mymod:natural run tp ' + player + ' ' + (minX + 1.5) + ' ' + y + ' 0.5 270 0'));
    });
  }, shot: view({ hide: true, wait: 300 }) });
  scenes.push({ name: 'ore-probe', setup: () => { reset('creative'); run('execute in mymod:natural run forceload add 0 0 40 16');
    Utils.runAfter(200, () => { run('execute in mymod:natural run fill 0 -32 0 40 48 16 minecraft:air replace modjs:ruby_ore_block'); run('execute in mymod:natural run fill 0 -32 0 40 48 16 minecraft:stone replace minecraft:diamond_ore');
      run('execute in mymod:natural run fill 0 -32 0 40 48 16 minecraft:stone replace minecraft:coal_ore'); log('PROBE done'); }); }, shot: view({ wait: 260 }) });
  oreScene('ore-ruby', -12, 0, 'modjs:ruby_ore_block');
  oreScene('ore-tin', 50, 100, 'modjs:tin_ore');

  BlockEvents.rightClicked('minecraft:gold_block', e => {
    // the tour only: after the example's handler fills the glass, move the camera onto a tower so the square is seen from above
    if (global.wikiFillView) Utils.runAfter(8, () => { tp(CX + 0.5, CY + 4, CZ + 6.5, 180, 34); global.wikiFillView = false; });
  });
  const only = JsonIO.read('wiki_only.json');
  if (only) { for (let i = scenes.length - 1; i >= 0; i--) if (only.indexOf(scenes[i].name) < 0) scenes.splice(i, 1); }
  const next = () => {
    index++;
    if (index >= scenes.length) { log('DONE'); global.wikiFinished = true; return; }
    const scene = scenes[index];
    log('SCENE ' + scene.name);
    sceneTicks = 0;
    try { scene.setup(); } catch (e) { log('SETUP FAIL ' + scene.name + ' ' + e); }
    requested = null;
  };
  PlayerEvents.loggedIn(e => {
    if (started) return;
    started = true;
    player = String(e.playerName);
    log('READY ' + player);
    run('difficulty easy');
    run('gamerule doMobSpawning false');
    run('gamerule doDaylightCycle false');
    run('gamerule doWeatherCycle false');
    run('gamerule announceAdvancements false');
    run('gamerule doMobLoot true');
    Utils.runAfter(100, () => { global.wikiStart = true; next(); });
    Utils.runEvery(4, () => {
      if (index < 0 || index >= scenes.length || !global.wikiStart) return;
      const scene = scenes[index];
      sceneTicks += 4;
      if (!requested && scene.shot && sceneTicks >= 24) {
        requestId++;
        requested = requestId;
        global.wikiReq = JSON.stringify(Object.assign({ id: requestId, name: scene.name }, scene.shot));
        return;
      }
      if (requested && global.wikiDone === requested) { global.wikiDone = null; log('SHOT ' + scene.name); next(); }
      else if (requested && sceneTicks > 1600) { log('TIMEOUT ' + scene.name); next(); }
    });
  });
})();
