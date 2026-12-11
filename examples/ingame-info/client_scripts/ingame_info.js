// InGame Info XML-style HUD + Settings Screen for ModJS.
// Copy into modjs/client_scripts/ingame_info.js.
//
// Default keybindings (rebindable in Controls > Key Binds > Miscellaneous):
//   O  - Open the InGame Info settings page
//   F8 - Toggle the HUD on/off
//
// Settings are saved to modjs/config/ingame_info-client.toml and update live.

(function () {
  const J = name => Java.loadClass(name);

  // ---------------------------------------------------------------------------
  // 1. Persistent client config (modjs/config/ingame_info-client.toml)
  // ---------------------------------------------------------------------------
  const cfg = Config.register('ingame_info', {
    enabled: Config.bool(true, { comment: 'Show or hide the InGame Info HUD' }),
    anchor: Config.choice('topleft', ['topleft', 'topright', 'bottomleft', 'bottomright'], {
      comment: 'Screen corner for the HUD'
    }),
    scale: Config.number(1.0, { min: 0.5, max: 2.0, comment: 'HUD text scale multiplier' }),
    background: Config.bool(true, { comment: 'Draw a translucent dark panel behind the HUD' }),
    shadow: Config.bool(true, { comment: 'Draw drop shadow behind HUD text' }),
    clock24h: Config.bool(false, { comment: 'Use 24-hour clock instead of 12-hour AM/PM' }),
    sections: {
      coords: Config.bool(true, { comment: 'Show XYZ coordinates and compass facing' }),
      world: Config.bool(true, { comment: 'Show biome, light level, day/time, and weather' }),
      performance: Config.bool(true, { comment: 'Show FPS and current dimension' }),
      gear: Config.bool(true, { comment: 'Show health, hunger, armor, and held item' }),
      target: Config.bool(true, { comment: 'Show the block currently under the crosshair' })
    }
  }, { side: 'client' });

  const ANCHORS = ['topleft', 'topright', 'bottomright', 'bottomleft'];
  const SCALES = [0.75, 1.0, 1.25, 1.5];

  // ---------------------------------------------------------------------------
  // 2. HUD overlay element (retained mode via Overlay.text)
  // ---------------------------------------------------------------------------
  const hud = Overlay.text('igi_hud', {
    x: 8,
    y: 8,
    anchor: 'topleft',
    text: '',
    color: '#FFFFFF',
    shadow: true,
    background: '#9910141C',
    padding: 5,
    scale: 1.0,
    visible: true
  });

  function applyHudLayout() {
    const anchor = cfg.anchor || 'topleft';
    const isRight = anchor.indexOf('right') >= 0;
    const isBottom = anchor.indexOf('bottom') >= 0;
    hud.anchor = anchor;
    hud.x = isRight ? -8 : 8;
    hud.y = isBottom ? -8 : 8;
    hud.align = isRight ? 'right' : 'left';
    hud.scale = cfg.scale;
    hud.shadow = cfg.shadow;
    hud.background = cfg.background ? '#9910141C' : null;
    hud.visible = Boolean(cfg.enabled);
  }

  // ---------------------------------------------------------------------------
  // 3. Settings screen & live status badges (surface: 'screen')
  // ---------------------------------------------------------------------------
  let settingsOpen = false;
  const badges = {};

  function makeBadge(id, x, y) {
    badges[id] = Overlay.text('igi_badge_' + id, {
      surface: 'screen',
      anchor: 'top',
      x: x,
      y: y,
      text: '',
      color: '#FFFFFF',
      background: '#AA141A24',
      padding: 3,
      visible: false
    });
  }

  // Left column badges (next to x: -135, width: 135 buttons)
  makeBadge('enabled', -42, 53);
  makeBadge('coords', -42, 77);
  makeBadge('world', -42, 101);
  makeBadge('performance', -42, 125);
  makeBadge('gear', -42, 149);
  makeBadge('target', -42, 173);

  // Right column badges (next to x: 75, width: 135 buttons)
  makeBadge('anchor', 168, 53);
  makeBadge('scale', 168, 77);
  makeBadge('background', 168, 101);
  makeBadge('shadow', 168, 125);
  makeBadge('clock24h', 168, 149);

  function setToggleBadge(badge, on) {
    badge.text = on ? ' ON ' : 'OFF ';
    badge.color = on ? '#66EE77' : '#FF7777';
  }

  function syncSettingsBadges() {
    setToggleBadge(badges.enabled, cfg.enabled);
    setToggleBadge(badges.coords, cfg.sections.coords);
    setToggleBadge(badges.world, cfg.sections.world);
    setToggleBadge(badges.performance, cfg.sections.performance);
    setToggleBadge(badges.gear, cfg.sections.gear);
    setToggleBadge(badges.target, cfg.sections.target);

    badges.anchor.text = String(cfg.anchor);
    badges.anchor.color = '#FFD27A';
    badges.scale.text = Number(cfg.scale).toFixed(2).replace(/0$/, '') + 'x';
    badges.scale.color = '#88DDFF';
    setToggleBadge(badges.background, cfg.background);
    setToggleBadge(badges.shadow, cfg.shadow);
    setToggleBadge(badges.clock24h, cfg.clock24h);
  }

  function setSettingsVisible(visible) {
    settingsOpen = visible;
    Object.keys(badges).forEach(key => {
      badges[key].visible = visible;
    });
    if (visible) {
      syncSettingsBadges();
    }
  }

  function toggleAndRefresh(getter, setter) {
    setter(!getter());
    cfg.save();
    applyHudLayout();
    syncSettingsBadges();
  }

  function cycleChoice(current, list) {
    const idx = list.indexOf(current);
    return list[(idx + 1) % list.length];
  }

  function resetDefaults() {
    cfg.enabled = true;
    cfg.anchor = 'topleft';
    cfg.scale = 1.0;
    cfg.background = true;
    cfg.shadow = true;
    cfg.clock24h = false;
    cfg.sections.coords = true;
    cfg.sections.world = true;
    cfg.sections.performance = true;
    cfg.sections.gear = true;
    cfg.sections.target = true;
    cfg.save();
    applyHudLayout();
    syncSettingsBadges();
  }

  ClientEvents.screens(event => {
    event.create('ingame_info_settings', screen => {
      screen.onOpen(() => setSettingsVisible(true));
      screen.onClose(() => setSettingsVisible(false));
      screen.text('InGame Info Settings', { y: 14, color: 0xFFD27A });
      screen.text('Toggle HUD modules, corner anchor, and formatting', { y: 27, color: 0xAAAAAA });

      // Left column: HUD & sections
      screen.button('HUD Overlay', () => toggleAndRefresh(() => cfg.enabled, v => { cfg.enabled = v; }), { x: -135, y: 50, width: 135 });
      screen.button('Coordinates', () => toggleAndRefresh(() => cfg.sections.coords, v => { cfg.sections.coords = v; }), { x: -135, y: 74, width: 135 });
      screen.button('World & Time', () => toggleAndRefresh(() => cfg.sections.world, v => { cfg.sections.world = v; }), { x: -135, y: 98, width: 135 });
      screen.button('FPS & Dim', () => toggleAndRefresh(() => cfg.sections.performance, v => { cfg.sections.performance = v; }), { x: -135, y: 122, width: 135 });
      screen.button('Gear & Stats', () => toggleAndRefresh(() => cfg.sections.gear, v => { cfg.sections.gear = v; }), { x: -135, y: 146, width: 135 });
      screen.button('Target Block', () => toggleAndRefresh(() => cfg.sections.target, v => { cfg.sections.target = v; }), { x: -135, y: 170, width: 135 });

      // Right column: Layout & formatting
      screen.button('Corner Anchor', () => {
        cfg.anchor = cycleChoice(cfg.anchor, ANCHORS);
        cfg.save();
        applyHudLayout();
        syncSettingsBadges();
      }, { x: 75, y: 50, width: 135 });

      screen.button('Text Scale', () => {
        cfg.scale = cycleChoice(Number(cfg.scale), SCALES);
        cfg.save();
        applyHudLayout();
        syncSettingsBadges();
      }, { x: 75, y: 74, width: 135 });

      screen.button('Background Box', () => toggleAndRefresh(() => cfg.background, v => { cfg.background = v; }), { x: 75, y: 98, width: 135 });
      screen.button('Text Shadow', () => toggleAndRefresh(() => cfg.shadow, v => { cfg.shadow = v; }), { x: 75, y: 122, width: 135 });
      screen.button('24-Hour Clock', () => toggleAndRefresh(() => cfg.clock24h, v => { cfg.clock24h = v; }), { x: 75, y: 146, width: 135 });
      screen.button('Reset Defaults', () => resetDefaults(), { x: 75, y: 170, width: 135 });

      screen.button('Done', s => {
        cfg.save();
        setSettingsVisible(false);
        s.close();
      }, { y: 202, width: 120 });
    });
  });

  // ---------------------------------------------------------------------------
  // 4. Keybindings
  // ---------------------------------------------------------------------------
  ClientEvents.keyBindings(event => {
    event.register('ingame_info:settings', 'o', 'InGame Info: Open Settings');
    event.register('ingame_info:toggle', 'f8', 'InGame Info: Toggle HUD');
  });

  ClientEvents.keyBindingPressed('ingame_info:settings', () => {
    setSettingsVisible(true);
    Client.openScreen('ingame_info_settings');
  });

  ClientEvents.keyBindingPressed('ingame_info:toggle', () => {
    cfg.enabled = !cfg.enabled;
    cfg.save();
    applyHudLayout();
    if (settingsOpen) syncSettingsBadges();
  });

  cfg.onChange(() => {
    applyHudLayout();
    if (settingsOpen) syncSettingsBadges();
  });

  // ---------------------------------------------------------------------------
  // 5. Game-state readers (wrapped safely for cross-version compatibility)
  // ---------------------------------------------------------------------------
  let cachedMcClass = null;
  let cachedLightLayer = null;

  function getMc() {
    try {
      if (!cachedMcClass) cachedMcClass = J('net.minecraft.client.Minecraft');
      return cachedMcClass.getInstance();
    } catch (e) {
      return null;
    }
  }

  function currentScreen(mc) {
    try {
      const s = mc.gui.screen();
      if (s !== undefined) return s;
    } catch (e) {}
    try {
      return mc.screen;
    } catch (e) {}
    return null;
  }

  function compassDirection(yaw) {
    const norm = ((yaw % 360) + 360) % 360;
    const dirs = ['South', 'South-West', 'West', 'North-West', 'North', 'North-East', 'East', 'South-East'];
    return dirs[Math.round(norm / 45) % 8];
  }

  function formatId(raw) {
    const clean = String(raw || '').replace(/^.*:/, '').replace(/_/g, ' ');
    return clean.replace(/\b\w/g, c => c.toUpperCase());
  }

  function formatTime(dayTime, use24h) {
    const day = Math.floor(dayTime / 24000) + 1;
    const ticks = ((dayTime % 24000) + 24000) % 24000;
    const totalMinutes = Math.floor(((ticks + 6000) % 24000) * 1440 / 24000);
    const hour24 = Math.floor(totalMinutes / 60) % 24;
    const minute = totalMinutes % 60;
    const minStr = minute < 10 ? '0' + minute : String(minute);
    if (use24h) {
      const hrStr = hour24 < 10 ? '0' + hour24 : String(hour24);
      return 'Day ' + day + '  ' + hrStr + ':' + minStr;
    }
    const suffix = hour24 >= 12 ? 'PM' : 'AM';
    const hour12 = hour24 % 12 === 0 ? 12 : hour24 % 12;
    return 'Day ' + day + '  ' + hour12 + ':' + minStr + ' ' + suffix;
  }

  function readFps(mc) {
    try {
      return mc.getFps();
    } catch (e) {
      return null;
    }
  }

  function readBiome(level, pos) {
    try {
      const holder = level.getBiome(pos);
      const key = holder.unwrapKey();
      if (key && key.isPresent && key.isPresent()) {
        return formatId(key.get().location().toString());
      }
    } catch (e) {}
    return null;
  }

  function readLight(level, pos) {
    try {
      if (!cachedLightLayer) cachedLightLayer = J('net.minecraft.world.level.LightLayer');
      const sky = level.getBrightness(cachedLightLayer.SKY, pos);
      const block = level.getBrightness(cachedLightLayer.BLOCK, pos);
      return { sky: sky, block: block, max: Math.max(sky, block) };
    } catch (e) {
      return null;
    }
  }

  function buildHudLines(mc) {
    const player = mc.player;
    const level = mc.level;
    const lines = [];

    if (cfg.sections.coords) {
      const x = Math.floor(player.getX());
      const y = Math.floor(player.getY());
      const z = Math.floor(player.getZ());
      const yaw = Math.round(((player.getYRot() % 360) + 360) % 360);
      lines.push('\u00A76XYZ:\u00A7f ' + x + ', ' + y + ', ' + z);
      lines.push('\u00A77Facing:\u00A7f ' + compassDirection(yaw) + ' (' + yaw + '\u00B0)');
    }

    if (cfg.sections.world) {
      const pos = player.blockPosition();
      const biome = readBiome(level, pos);
      if (biome) lines.push('\u00A77Biome:\u00A7a ' + biome);

      const light = readLight(level, pos);
      if (light) {
        const lc = light.max >= 8 ? '\u00A7e' : '\u00A7c';
        lines.push('\u00A77Light:\u00A7f ' + lc + light.max + ' \u00A77(Sky ' + light.sky + ', Block ' + light.block + ')');
      }

      const weather = level.isThundering() ? '\u00A7cThunder' : level.isRaining() ? '\u00A79Rain' : '\u00A7eClear';
      lines.push('\u00A77Time:\u00A7f ' + formatTime(level.getDayTime(), cfg.clock24h) + '  ' + weather);
    }

    if (cfg.sections.performance) {
      const fps = readFps(mc);
      const world = Client.getWorld();
      const dim = world ? formatId(world.getDimension()) : 'Unknown';
      const fpsColor = fps == null ? '\u00A77' : fps >= 60 ? '\u00A7a' : fps >= 30 ? '\u00A7e' : '\u00A7c';
      const fpsText = fps == null ? '?' : String(fps);
      lines.push('\u00A77FPS:\u00A7f ' + fpsColor + fpsText + ' \u00A78| \u00A7b' + dim);
    }

    if (cfg.sections.gear) {
      const hp = Math.ceil(player.getHealth());
      const maxHp = Math.ceil(player.getMaxHealth());
      const food = player.getFoodData().getFoodLevel();
      const armor = player.getArmorValue();
      lines.push('\u00A7cHP:\u00A7f ' + hp + '/' + maxHp + '  \u00A76Food:\u00A7f ' + food + '  \u00A79Armor:\u00A7f ' + armor);

      const stack = player.getMainHandItem();
      if (stack && !stack.isEmpty()) {
        const name = String(stack.getHoverName().getString());
        if (stack.isDamageableItem()) {
          const maxDmg = stack.getMaxDamage();
          const rem = maxDmg - stack.getDamageValue();
          const durColor = rem / maxDmg > 0.25 ? '\u00A7a' : '\u00A7c';
          lines.push('\u00A77Hand:\u00A7f ' + name + ' ' + durColor + '(' + rem + '/' + maxDmg + ')');
        } else {
          lines.push('\u00A77Hand:\u00A7f ' + name + ' \u00A77x' + stack.getCount());
        }
      } else {
        lines.push('\u00A77Hand:\u00A78 Empty');
      }
    }

    if (cfg.sections.target) {
      const hit = Client.lookingAt();
      if (hit) {
        lines.push('\u00A77Target:\u00A7e ' + formatId(hit.id) + ' \u00A78(' + hit.x + ', ' + hit.y + ', ' + hit.z + ')');
      }
    }

    return lines.join('\n');
  }

  // ---------------------------------------------------------------------------
  // 6. Client lifecycle
  // ---------------------------------------------------------------------------
  let tickCount = 0;

  ClientEvents.loggedIn(() => {
    applyHudLayout();
  });

  ClientEvents.loggedOut(() => {
    hud.visible = false;
    setSettingsVisible(false);
  });

  ClientEvents.tick(() => {
    const mc = getMc();
    if (!mc) return;

    if (settingsOpen && currentScreen(mc) == null) {
      setSettingsVisible(false);
    }

    if (mc.level == null || mc.player == null) {
      hud.visible = false;
      return;
    }

    hud.visible = Boolean(cfg.enabled);
    if (!cfg.enabled) return;

    tickCount++;
    if (tickCount % 2 === 0) {
      hud.text = buildHudLines(mc);
    }
  });
})();
