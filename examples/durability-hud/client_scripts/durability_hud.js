// Armor & Durability HUD: shows equipped armor and held items with low-durability pulsing warnings.

(function () {
  const J = name => Java.loadClass(name);
  const anchorLabels = {
    topleft: 'Top Left', topright: 'Top Right',
    left: 'Middle Left', right: 'Middle Right',
    bottomleft: 'Bottom Left', bottomright: 'Bottom Right'
  };
  const offsetLimit = 128;

  const cfg = Config.register('durability_hud', {
    enabled: Config.bool(true, { comment: 'Show equipped gear durability HUD' }),
    anchor: Config.choice('bottomright', Object.keys(anchorLabels), { comment: 'HUD screen anchor' }),
    offsetX: Config.integer(0, { min: -offsetLimit, max: offsetLimit, comment: 'HUD horizontal offset in GUI pixels' }),
    offsetY: Config.integer(0, { min: -offsetLimit, max: offsetLimit, comment: 'HUD vertical offset in GUI pixels' }),
    warnPercent: Config.integer(15, { min: 5, max: 50, comment: 'Pulse warning threshold percentage' })
  }, { side: 'client' });

  const slots = ['head', 'chest', 'legs', 'feet', 'main'];
  const icons = {};
  const labels = {};

  slots.forEach(slot => {
    icons[slot] = Overlay.item('dur_icon_' + slot, {
      item: 'minecraft:air',
      scale: 1.0,
      visible: false
    });
    labels[slot] = Overlay.text('dur_lbl_' + slot, {
      text: '',
      color: '#FFFFFF',
      shadow: true,
      visible: false
    });
  });

  function applyLayout() {
    const anchor = String(cfg.anchor);
    const right = anchor.endsWith('right');
    const bottom = anchor.startsWith('bottom');
    const top = anchor.startsWith('top');
    const x = Number(cfg.offsetX);
    const y = Number(cfg.offsetY);
    slots.forEach((slot, i) => {
      const row = top ? 8 + i * 18 : bottom ? -8 - (slots.length - 1 - i) * 18 : (i - 2) * 18;
      icons[slot].anchor = anchor;
      icons[slot].x = x + (right ? -8 : 8);
      icons[slot].y = y + row;
      labels[slot].anchor = anchor;
      labels[slot].align = right ? 'right' : 'left';
      labels[slot].x = x + (right ? -28 : 28);
      labels[slot].y = y + row + (top ? 4 : bottom ? -3 : 0);
    });
  }

  const positionLabel = Overlay.text('durability_hud_position', {
    surface: 'screen', anchor: 'top', y: 28, text: '', color: '#FFFFFF', visible: false
  });

  function saveLayout() {
    cfg.save();
    refreshLayout();
  }

  function refreshLayout() {
    applyLayout();
    positionLabel.text = anchorLabels[cfg.anchor] + '  |  Offset: ' + cfg.offsetX + ', ' + cfg.offsetY;
  }

  function nudge(dx, dy) {
    cfg.offsetX = Math.max(-offsetLimit, Math.min(offsetLimit, Number(cfg.offsetX) + dx));
    cfg.offsetY = Math.max(-offsetLimit, Math.min(offsetLimit, Number(cfg.offsetY) + dy));
    saveLayout();
  }

  ClientEvents.screens(event => {
    event.create('durability_hud_settings', screen => {
      screen.onOpen(() => { refreshLayout(); positionLabel.visible = true; });
      screen.onClose(() => { positionLabel.visible = false; });
      screen.text('Armor & Durability HUD Position', { y: 14, color: 0xFFD27A });
      Object.keys(anchorLabels).forEach((anchor, i) => {
        screen.button(anchorLabels[anchor], () => {
          cfg.anchor = anchor;
          cfg.offsetX = 0;
          cfg.offsetY = 0;
          saveLayout();
        }, { x: i % 2 === 0 ? -50 : 50, y: 48 + Math.floor(i / 2) * 24, width: 94 });
      });
      screen.button('Move Left', () => nudge(-4, 0), { x: -50, y: 124, width: 94 });
      screen.button('Move Right', () => nudge(4, 0), { x: 50, y: 124, width: 94 });
      screen.button('Move Up', () => nudge(0, -4), { x: -50, y: 148, width: 94 });
      screen.button('Move Down', () => nudge(0, 4), { x: 50, y: 148, width: 94 });
      screen.button('Done', s => s.close(), { y: 176, width: 110 });
    });
  });

  applyLayout();

  function hideAll() {
    slots.forEach(s => {
      icons[s].visible = false;
      labels[s].visible = false;
    });
  }

  let cachedMc = null;
  let cachedEqSlot = null;
  let tickCount = 0;

  ClientEvents.loggedOut(hideAll);

  ClientEvents.tick(() => {
    let mc = null;
    try {
      if (!cachedMc) cachedMc = J('net.minecraft.client.Minecraft');
      mc = cachedMc.getInstance();
    } catch (e) {
      return;
    }
    if (!mc || mc.level == null || mc.player == null || !cfg.enabled) {
      hideAll();
      return;
    }
    tickCount++;
    if (tickCount % 4 !== 0) return;

    try {
      if (!cachedEqSlot) cachedEqSlot = J('net.minecraft.world.entity.EquipmentSlot');
      const eqMap = {
        head: cachedEqSlot.HEAD,
        chest: cachedEqSlot.CHEST,
        legs: cachedEqSlot.LEGS,
        feet: cachedEqSlot.FEET,
        main: cachedEqSlot.MAINHAND
      };
      const warnPct = Number(cfg.warnPercent) || 15;

      slots.forEach(slot => {
        const stack = mc.player.getItemBySlot(eqMap[slot]);
        if (!stack || stack.isEmpty()) {
          icons[slot].visible = false;
          labels[slot].visible = false;
          return;
        }
        const itemId = String(stack.getItem().toString());
        icons[slot].item = itemId.indexOf(':') >= 0 ? itemId : 'minecraft:' + itemId;
        icons[slot].visible = true;

        if (stack.isDamageableItem()) {
          const maxDmg = stack.getMaxDamage();
          const rem = maxDmg - stack.getDamageValue();
          const pct = Math.max(0, Math.round((rem * 100) / maxDmg));
          labels[slot].text = pct + '%';
          labels[slot].color = pct <= warnPct ? '#FF5555' : pct <= 40 ? '#FFCC44' : '#66EE77';
          if (pct <= warnPct) {
            labels[slot].pulse(700, 0.4, 1.0);
          } else {
            labels[slot].stop();
            labels[slot].alpha = 1.0;
          }
        } else {
          labels[slot].stop();
          labels[slot].alpha = 1.0;
          labels[slot].text = 'x' + stack.getCount();
          labels[slot].color = '#DDDDDD';
        }
        labels[slot].visible = true;
      });
    } catch (e) {}
  });
})();
