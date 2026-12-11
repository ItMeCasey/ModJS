// Chunk Bounds Viewer: press F9 to outline the corners of your current 16x16 chunk.

(function () {
  const J = name => Java.loadClass(name);

  let enabled = false;
  let lastKey = '';

  ClientEvents.keyBindings(e => {
    e.register('chunk_bounds:toggle', 'f9', 'Chunk Bounds: Toggle');
  });

  ClientEvents.keyBindingPressed('chunk_bounds:toggle', () => {
    enabled = !enabled;
    if (!enabled) {
      Overlay.removeOutline('chunk_bounds');
      lastKey = '';
    }
  });

  ClientEvents.loggedOut(() => {
    enabled = false;
    Overlay.removeOutline('chunk_bounds');
    lastKey = '';
  });

  let cachedMc = null;
  let tickCount = 0;

  ClientEvents.tick(() => {
    if (!enabled) return;
    let mc = null;
    try {
      if (!cachedMc) cachedMc = J('net.minecraft.client.Minecraft');
      mc = cachedMc.getInstance();
    } catch (e) {
      return;
    }
    if (!mc || mc.level == null || mc.player == null) return;

    tickCount++;
    if (tickCount % 5 !== 0) return;

    const px = Math.floor(mc.player.getX());
    const py = Math.floor(mc.player.getY());
    const pz = Math.floor(mc.player.getZ());
    const cx = Math.floor(px / 16) * 16;
    const cz = Math.floor(pz / 16) * 16;
    const key = cx + ',' + py + ',' + cz;
    if (key === lastKey) return;
    lastKey = key;

    const corners = [
      [cx, cz],
      [cx + 15, cz],
      [cx, cz + 15],
      [cx + 15, cz + 15]
    ];
    const blocks = [];
    for (let i = 0; i < corners.length; i++) {
      for (let dy = -2; dy <= 6; dy++) {
        blocks.push({ x: corners[i][0], y: py + dy, z: corners[i][1] });
      }
    }
    Overlay.outline('chunk_bounds', blocks, {
      color: '#44CCFF',
      fill: '#44CCFF22',
      connected: false,
      width: 2,
      throughWalls: true
    });
  });
})();
