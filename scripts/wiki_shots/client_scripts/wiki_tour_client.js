// Takes the screenshots the server-side tour asks for (global.wikiReq), then answers with global.wikiDone.
(function () {
  const J = n => Java.loadClass(n);
  let closing = 0, mc = null, handled = 0, job = null, t = 0, ticks = 0, saved = null;
  const log = m => console.log('WIKI-TOUR-CLIENT ' + m);
  Client.skipExperimentalWarning();
  Client.hideToasts('all');
  const key = code => J('com.mojang.blaze3d.platform.InputConstants$Type').KEYSYM.getOrCreate(code);
  const screenOf = () => { let s; try { s = mc.screen; } catch (e) { s = undefined; } if (s !== undefined) return s; try { return mc.gui.screen(); } catch (e) { return null; } };
  const closeScreen = () => { try { mc.setScreen(null); } catch (e) { try { mc.gui.setScreen(null); } catch (e2) { log('close failed ' + e + ' / ' + e2); } } if (screenOf() != null) log('screen still open after close: ' + screenOf()); };
  function hoverItem(screen, id) {
    const menu = screen.getMenu();
    const count = menu.slots.size();
    log('menu ' + menu + ' slots ' + count + ' slot36 ' + menu.getSlot(36).getItem() + ' slot0 ' + menu.getSlot(0).getItem());
    const scale = mc.getWindow().getGuiScale();
    const seen = [];
    var slot, stack, name, i;
    for (i = 0; i < count; i++) {
      slot = menu.getSlot(i);
      stack = slot.getItem();
      if (stack.getCount() <= 0) continue;
      name = String(J('net.minecraft.core.registries.BuiltInRegistries').ITEM.getKey(stack.getItem()));
      seen.push(name);
      if (name === id) {
        var x = (screen.getGuiLeft() + slot.x + 8) * scale;
        var y = (screen.getGuiTop() + slot.y + 8) * scale;
        J('com.itmecasey.modjs.client.ClientTweaks').moveMouse(x, y);
        return true;
      }
    }
    log('slots hold ' + seen.join(', '));
    return false;
  }
  function getHide() { try { return mc.gui.hud.isHidden(); } catch (e) { /* before 26.2: an option */ } try { return mc.options.hideGui; } catch (e2) { return false; } }
  function setHide(v) { try { const hud = mc.gui.hud; if (hud !== undefined && hud !== null) { if (hud.isHidden() !== v) hud.toggle(); return; } } catch (e) { /* before 26.2: an option */ } try { mc.options.hideGui = v; } catch (e2) { log('hide failed ' + e2); } }
  function chatOf() {
    try { return mc.gui.hud.getChat(); } catch (e) { /* before 26.2 the chat hangs off the Gui */ }
    return mc.gui.getChat();
  }
  function clearChat() {
    try { chatOf().clearMessages(true); } catch (e) { log('clear chat failed ' + e); }
  }
  function begin(request) {
    job = request; t = 0; saved = { hide: getHide(), camera: mc.options.getCameraType() };
    setHide(request.hide === true);
    if (request.third) mc.options.setCameraType(request.third === 'back' ? J('net.minecraft.client.CameraType').THIRD_PERSON_BACK : J('net.minecraft.client.CameraType').THIRD_PERSON_FRONT);
    if (!request.keep) clearChat();
    if (request.toasts) J('com.itmecasey.modjs.client.ClientTweaks').clearHiddenToasts();
    if (request.gui === 'inventory' || request.gui === 'creative') J('net.minecraft.client.KeyMapping').click(key(69));
    if (request.gui === 'advancements') J('net.minecraft.client.KeyMapping').click(key(76));
    if (request.gui === 'block') {
      // right click the block in front: the player is looking at it
      try { J('net.minecraft.client.KeyMapping').click(key(-1)); } catch (e) {}
      mc.gameMode.useItemOn(mc.player, J('net.minecraft.world.InteractionHand').MAIN_HAND, mc.hitResult);
    }
    try { log('head ' + mc.player.getItemBySlot(J('net.minecraft.world.entity.EquipmentSlot').HEAD) + ' chest ' + mc.player.getItemBySlot(J('net.minecraft.world.entity.EquipmentSlot').CHEST)); } catch (e) { log('head probe failed ' + e); }
    log('start ' + request.name);
  }
  function finish() {
    setHide(saved.hide);
    Client.hideToasts('all');
    mc.options.setCameraType(saved.camera);
    if (screenOf() != null) closeScreen();
    global.wikiDone = job.id;
    log('done ' + job.name);
    job = null;
  }
  ClientEvents.tick(() => {
    ticks++;
    if (mc == null) { mc = J('net.minecraft.client.Minecraft').getInstance(); }
    if (mc.player == null) {
      // loading and confirmation screens (a copied world, mods that changed since it was saved, ...): answer them
      if (ticks % 60 === 0) {
        const waiting = screenOf();
        if (waiting != null) {
          log('screen ' + waiting);
          try { J('com.itmecasey.modjs.client.ClientTweaks').autoConfirmExperimental(waiting); } catch (e) {}
          try {
            const children = waiting.children();
            const buttons = [];
            for (let i = 0; i < children.size(); i++) {
              const button = children.get(i);
              let text = '';
              try { text = String(button.getMessage().getString()); } catch (e) { continue; }
              buttons.push(text);
              if (text === 'Proceed' || text === 'Yes' || text === 'Create Backup & Load' || text === 'Load Anyway' || text === 'Proceed to main menu' || text === "I know what I'm doing!") {
                try { button.onPress(); } catch (e) { button.onPress(null); }
                break;
              }
            }
            if (String(waiting).indexOf('BackupConfirmScreen') >= 0) {
              // a copied test world: the second button loads without a backup (the same choice the restart tour makes)
              const list = [];
              for (let i = 0; i < children.size(); i++) { const b = children.get(i); if (String(b).indexOf('Button') >= 0) list.push(b); }
              if (list.length > 1) { try { list[1].onPress(); } catch (e) { list[1].onPress(null); } log('accepted the backup prompt'); }
            }
            log('buttons ' + buttons.join(' | '));
          } catch (e) { log('screen handling failed ' + e); }
        }
      }
      return;
    }
    if (job == null) {
      if (global.wikiFinished === true && ++closing === 60) { log('closing the client'); mc.stop(); }
      const raw = global.wikiReq;
      if (raw != null) {
        const request = JSON.parse(String(raw));
        if (request.id !== handled) { handled = request.id; begin(request); }
      }
      return;
    }
    t++;
    const screen = screenOf();
    if (job.gui === 'creative' && screen != null && String(screen).indexOf('Creative') >= 0) {
      if (job.tab && t === 4) log('tab ' + job.tab + ' ' + J('com.itmecasey.modjs.client.ClientTweaks').selectCreativeTab(screen, job.tab));
      if (job.scroll && t === 8) { for (let i = 0; i < job.scroll; i++) screen.mouseScrolled(100, 100, 0, -1); }
    }
    if (!job.hover && screen != null && t === 3) J('com.itmecasey.modjs.client.ClientTweaks').moveMouse(4, 4);
    if (job.hover && screen != null && t === Math.max(6, job.wait - 5)) {
      if (!hoverItem(screen, job.hover)) log('hover target not found ' + job.hover);
    }
    if (job.cmd && t === 2) { try { mc.player.connection.sendCommand(job.cmd); } catch (e) { log('command failed ' + e); } }
    if (job.chat && t === 2) { try { chatOf().scrollChat(0); } catch (e) {} }
    if (t === job.wait) Client.screenshot('wiki_' + job.name + '.png');
    if (t === job.wait + 6) finish();
  });
})();
