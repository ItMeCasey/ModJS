// Light Level Overlay: highlights nearby spawnable blocks using Overlay.outline.
// Press F7 to toggle, or open settings via /modjs library -> Settings.

(function () {
  const J = name => Java.loadClass(name);

  const cfg = Config.register('light_overlay', {
    enabled: Config.bool(true, { comment: 'Show light markers on nearby spawnable blocks' }),
    markerStyle: Config.choice('number', ['number', 'x'], { comment: 'Show the block light number or an X' }),
    radius: Config.integer(6, { min: 3, max: 10, comment: 'Scan radius in blocks' }),
    onlyWhenHoldingTorch: Config.bool(false, { comment: 'Only show when holding a torch or lantern' })
  }, { side: 'client' });

  const maxLight = 7;
  let settingsOpen = false;
  const statusBadge = Overlay.text('light_overlay_status', {
    surface: 'screen',
    anchor: 'top',
    x: 0,
    y: 54,
    text: '',
    color: '#FFFFFF',
    background: '#AA141A24',
    padding: 4,
    visible: false
  });

  function syncBadge() {
    statusBadge.text = (cfg.enabled ? 'ON' : 'OFF') + ' | Radius: ' + cfg.radius
      + ' | Marker: ' + (cfg.markerStyle === 'x' ? 'X' : 'Number')
      + ' | Torch Only: ' + (cfg.onlyWhenHoldingTorch ? 'Yes' : 'No');
    statusBadge.color = cfg.enabled ? '#66EE77' : '#FFD27A';
  }

  ClientEvents.screens(event => {
    event.create('light_overlay_settings', screen => {
      screen.onOpen(() => { settingsOpen = true; statusBadge.visible = true; syncBadge(); });
      screen.onClose(() => { settingsOpen = false; statusBadge.visible = false; });
      screen.text('Light Level Overlay Settings', { y: 18, color: 0xFFD27A });
      screen.button('Toggle Overlay', () => {
        cfg.enabled = !cfg.enabled;
        cfg.save();
        syncBadge();
        if (!cfg.enabled) clearOutlines();
      }, { y: 78, width: 170 });
      screen.button('Cycle Radius (4 / 6 / 8 / 10)', () => {
        const choices = [4, 6, 8, 10];
        const idx = choices.indexOf(Number(cfg.radius));
        cfg.radius = choices[(idx + 1) % choices.length];
        cfg.save();
        syncBadge();
      }, { y: 104, width: 170 });
      screen.button('Toggle Torch-Only Mode', () => {
        cfg.onlyWhenHoldingTorch = !cfg.onlyWhenHoldingTorch;
        cfg.save();
        syncBadge();
      }, { y: 130, width: 170 });
      screen.button('Switch Number / X', () => {
        cfg.markerStyle = cfg.markerStyle === 'x' ? 'number' : 'x';
        cfg.save();
        syncBadge();
      }, { y: 156, width: 170 });
      screen.button('Done', s => {
        cfg.save();
        settingsOpen = false;
        statusBadge.visible = false;
        s.close();
      }, { y: 192, width: 110 });
    });
  });

  ClientEvents.keyBindings(e => {
    e.register('light_overlay:toggle', 'f7', 'Light Overlay: Toggle');
  });

  ClientEvents.keyBindingPressed('light_overlay:toggle', () => {
    cfg.enabled = !cfg.enabled;
    cfg.save();
    if (!cfg.enabled) clearOutlines();
  });

  function clearOutlines() {
    for (let light = 0; light <= maxLight; light++) {
      Overlay.removeOutline('light_level_' + light);
    }
  }

  let cachedMc = null;
  let cachedLightLayer = null;
  let cachedBlockPos = null;
  let cachedEntityType = null;
  let tickCount = 0;

  function isHoldingTorch(player) {
    try {
      const stack = player.getMainHandItem();
      if (!stack || stack.isEmpty()) return false;
      const id = String(stack.getItem().toString());
      return id.indexOf('torch') >= 0 || id.indexOf('lantern') >= 0;
    } catch (e) {
      return false;
    }
  }

  ClientEvents.loggedOut(() => {
    clearOutlines();
    settingsOpen = false;
    statusBadge.visible = false;
  });

  ClientEvents.tick(() => {
    let mc = null;
    try {
      if (!cachedMc) cachedMc = J('net.minecraft.client.Minecraft');
      mc = cachedMc.getInstance();
    } catch (e) {
      return;
    }
    if (!mc) return;
    if (settingsOpen && mc.screen == null) {
      settingsOpen = false;
      statusBadge.visible = false;
    }
    if (mc.level == null || mc.player == null) {
      clearOutlines();
      return;
    }
    if (!cfg.enabled || (cfg.onlyWhenHoldingTorch && !isHoldingTorch(mc.player))) {
      clearOutlines();
      return;
    }

    tickCount++;
    if (tickCount % 6 !== 0) return;

    try {
      if (!cachedLightLayer) cachedLightLayer = J('net.minecraft.world.level.LightLayer');
      if (!cachedBlockPos) cachedBlockPos = J('net.minecraft.core.BlockPos');
      if (!cachedEntityType) cachedEntityType = J('net.minecraft.world.entity.EntityType');
      const level = mc.level;
      const px = Math.floor(mc.player.getX());
      const py = Math.floor(mc.player.getY());
      const pz = Math.floor(mc.player.getZ());
      const r = Math.min(10, Math.max(3, Number(cfg.radius) || 6));

      const positionsByLight = Array.from({ length: maxLight + 1 }, () => []);
      for (let dx = -r; dx <= r; dx++) {
        for (let dz = -r; dz <= r; dz++) {
          for (let dy = -2; dy <= 2; dy++) {
            const x = px + dx;
            const y = py + dy;
            const z = pz + dz;
            const pos = new cachedBlockPos(x, y, z);
            const blockLight = level.getBrightness(cachedLightLayer.BLOCK, pos);
            if (blockLight > maxLight) continue;
            const below = pos.below();
            if (!level.getBlockState(below).isValidSpawn(level, below, cachedEntityType.ZOMBIE)) continue;
            const feet = level.getBlockState(pos);
            if (!feet.getFluidState().isEmpty() || !feet.getCollisionShape(level, pos).isEmpty()) continue;
            const above = pos.above();
            const head = level.getBlockState(above);
            if (!head.getFluidState().isEmpty() || !head.getCollisionShape(level, above).isEmpty()) continue;
            positionsByLight[blockLight].push({ x: x, y: y, z: z });
          }
        }
      }
      const showX = cfg.markerStyle === 'x';
      positionsByLight.forEach((positions, light) => {
        const id = 'light_level_' + light;
        if (positions.length === 0) {
          Overlay.removeOutline(id);
          return;
        }
        Overlay.outline(id, positions, {
          marker: showX ? 'X' : String(light),
          color: light === 0 ? '#ff4444' : '#ffcc33',
          width: 2
        });
      });
    } catch (e) {
      console.log('light_overlay error: ' + e);
    }
  });
})();
