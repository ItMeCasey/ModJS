// Armor & Durability HUD: shows equipped armor and held items with low-durability pulsing warnings.

(function () {
  const J = name => Java.loadClass(name);

  const cfg = Config.register('durability_hud', {
    enabled: Config.bool(true, { comment: 'Show equipped gear durability HUD' }),
    warnPercent: Config.integer(15, { min: 5, max: 50, comment: 'Pulse warning threshold percentage' })
  }, { side: 'client' });

  const slots = ['head', 'chest', 'legs', 'feet', 'main'];
  const icons = {};
  const labels = {};

  slots.forEach((slot, i) => {
    const y = -88 + i * 18;
    icons[slot] = Overlay.item('dur_icon_' + slot, {
      anchor: 'bottomright',
      x: -44,
      y: y,
      item: 'minecraft:air',
      scale: 1.0,
      visible: false
    });
    labels[slot] = Overlay.text('dur_lbl_' + slot, {
      anchor: 'bottomright',
      x: -8,
      y: y + 4,
      text: '',
      color: '#FFFFFF',
      align: 'right',
      shadow: true,
      visible: false
    });
  });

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
