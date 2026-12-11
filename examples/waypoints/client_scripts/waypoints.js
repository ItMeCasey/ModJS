// Personal Waypoints: save named coordinates and show floating in-world markers + HUD list.
// Press M to open the Waypoints screen (or open via /modjs library -> Settings).

(function () {
  const J = name => Java.loadClass(name);

  const cfg = Config.register('waypoints', {
    showMarkers: Config.bool(true, { comment: 'Show floating in-world waypoint markers' }),
    entries: Config.list('string', [], { comment: 'Saved waypoints in Name|x|y|z|dimension format' })
  }, { side: 'client' });

  const hud = Overlay.text('waypoints_hud', {
    anchor: 'topright',
    x: -8,
    y: 8,
    align: 'right',
    text: '',
    color: '#FFFFFF',
    background: '#8810141C',
    padding: 4,
    visible: false
  });

  const worldMarkers = [];
  let cachedMc = null;

  function getMc() {
    try {
      if (!cachedMc) cachedMc = J('net.minecraft.client.Minecraft');
      return cachedMc.getInstance();
    } catch (e) {
      return null;
    }
  }

  function parseWaypoints() {
    const out = [];
    const list = cfg.entries || [];
    for (let i = 0; i < list.length; i++) {
      const parts = String(list[i]).split('|');
      if (parts.length >= 4) {
        out.push({
          name: parts[0],
          x: Number(parts[1]),
          y: Number(parts[2]),
          z: Number(parts[3]),
          dim: parts[4] || 'minecraft:overworld'
        });
      }
    }
    return out;
  }

  function rebuildWorldMarkers() {
    while (worldMarkers.length > 0) {
      const at = worldMarkers.pop();
      try { at.remove('wp_label'); } catch (e) {}
    }
    if (!cfg.showMarkers) return;
    const wps = parseWaypoints();
    wps.forEach(wp => {
      const at = Overlay.at(wp.x, wp.y + 1, wp.z);
      at.text('wp_label', {
        text: wp.name,
        y: 0.5,
        color: '#66EEFF',
        background: '#88000000',
        distance: 128
      });
      worldMarkers.push(at);
    });
  }

  ClientEvents.screens(event => {
    event.create('waypoints_menu', screen => {
      screen.text('Personal Waypoints', { y: 18, color: 0x66EEFF });
      screen.text('Enter a name to save your current position', { y: 32, color: 0xAAAAAA });
      screen.input('wp_name', { placeholder: 'Waypoint name (e.g. Home)', y: 54, width: 180 });
      screen.button('Save Current Location', s => {
        const mc = getMc();
        if (!mc || !mc.player) return;
        const rawName = String(s.getValue('wp_name') || '').trim().replace(/\|/g, '');
        const name = rawName || ('Waypoint ' + ((cfg.entries || []).length + 1));
        const x = Math.floor(mc.player.getX());
        const y = Math.floor(mc.player.getY());
        const z = Math.floor(mc.player.getZ());
        const world = Client.getWorld();
        const dim = world ? String(world.getDimension()) : 'minecraft:overworld';
        const next = (cfg.entries || []).slice();
        next.push(name + '|' + x + '|' + y + '|' + z + '|' + dim);
        cfg.entries = next;
        cfg.save();
        rebuildWorldMarkers();
        s.setValue('wp_name', '');
      }, { y: 82, width: 180 });

      screen.button('Toggle Markers', () => {
        cfg.showMarkers = !cfg.showMarkers;
        cfg.save();
        rebuildWorldMarkers();
      }, { y: 108, width: 180 });

      screen.button('Clear All Waypoints', () => {
        cfg.entries = [];
        cfg.save();
        rebuildWorldMarkers();
      }, { y: 134, width: 180 });

      screen.button('Done', 'close', { y: 168, width: 120 });
    });
  });

  ClientEvents.keyBindings(e => {
    e.register('waypoints:menu', 'm', 'Waypoints: Open Menu');
  });

  ClientEvents.keyBindingPressed('waypoints:menu', () => {
    Client.openScreen('waypoints_menu');
  });

  ClientEvents.loggedIn(rebuildWorldMarkers);
  ClientEvents.loggedOut(() => { hud.visible = false; });

  let tickCount = 0;
  ClientEvents.tick(() => {
    const mc = getMc();
    if (!mc || mc.level == null || mc.player == null || !cfg.showMarkers) {
      hud.visible = false;
      return;
    }
    tickCount++;
    if (tickCount % 5 !== 0) return;

    const wps = parseWaypoints();
    if (wps.length === 0) {
      hud.visible = false;
      return;
    }
    const world = Client.getWorld();
    const dim = world ? String(world.getDimension()) : '';
    const lines = [];
    wps.slice(0, 6).forEach(wp => {
      if (wp.dim && dim && wp.dim !== dim) return;
      const dx = mc.player.getX() - wp.x;
      const dz = mc.player.getZ() - wp.z;
      const dist = Math.round(Math.sqrt(dx * dx + dz * dz));
      lines.push('\u00A7b' + wp.name + '\u00A77: ' + dist + 'm');
    });
    if (lines.length === 0) {
      hud.visible = false;
      return;
    }
    hud.text = lines.join('\n');
    hud.visible = true;
  });
})();
