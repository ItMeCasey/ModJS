// Chunk Bounds Viewer: draws a red box and yellow grid around the current chunk. Press F9 to toggle.

(function () {
  const J = name => Java.loadClass(name);

  const cfg = Config.register('chunk_bounds', {
    enabled: Config.bool(true, { comment: 'Show the current chunk box and grid' })
  }, { side: 'client' });

  const chunkSize = 16;
  const gridSpacing = 4;
  const borderId = 'chunk_bounds';
  const gridId = 'chunk_bounds_grid';
  let lastX;
  let lastZ;
  let lastDimension;

  function clearBounds() {
    Overlay.removeOutline(borderId);
    Overlay.removeOutline(gridId);
    lastDimension = null;
  }

  function showBounds(x0, y0, z0, y1) {
    const x1 = x0 + chunkSize;
    const z1 = z0 + chunkSize;
    const border = [];
    const grid = [];
    const xLine = (lines, y, z) => lines.push([x0, y, z, x1, y, z]);
    const yLine = (lines, x, z) => lines.push([x, y0, z, x, y1, z]);
    const zLine = (lines, x, y) => lines.push([x, y, z0, x, y, z1]);

    [x0, x1].forEach(x => [z0, z1].forEach(z => yLine(border, x, z)));
    [y0, y1].forEach(y => {
      [x0, x1].forEach(x => zLine(border, x, y));
      [z0, z1].forEach(z => xLine(border, y, z));
    });

    for (let offset = gridSpacing; offset < chunkSize; offset += gridSpacing) {
      const x = x0 + offset;
      const z = z0 + offset;
      [x0, x1].forEach(edge => yLine(grid, edge, z));
      [z0, z1].forEach(edge => yLine(grid, x, edge));
      [y0, y1].forEach(y => {
        xLine(grid, y, z);
        zLine(grid, x, y);
      });
    }
    for (let y = y0 + gridSpacing; y < y1; y += gridSpacing) {
      [x0, x1].forEach(x => zLine(grid, x, y));
      [z0, z1].forEach(z => xLine(grid, y, z));
    }

    Overlay.lines(borderId, border, { color: '#ff3333', width: 2.5, throughWalls: true });
    Overlay.lines(gridId, grid, { color: '#ffdd33', width: 1, throughWalls: true });
  }

  ClientEvents.keyBindings(e => {
    e.register('chunk_bounds:toggle', 'f9', 'Chunk Bounds: Toggle');
  });

  ClientEvents.keyBindingPressed('chunk_bounds:toggle', () => {
    cfg.enabled = !cfg.enabled;
    cfg.save();
    if (!cfg.enabled) clearBounds();
  });

  ClientEvents.loggedOut(clearBounds);

  let cachedMc = null;
  let tickCount = 0;

  ClientEvents.tick(() => {
    if (!cfg.enabled) return;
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

    const level = mc.level;
    const x = Math.floor(mc.player.getX() / chunkSize) * chunkSize;
    const z = Math.floor(mc.player.getZ() / chunkSize) * chunkSize;
    const dimension = String(level.dimension());
    if (dimension === lastDimension && x === lastX && z === lastZ) return;
    const minY = typeof level.getMinY === 'function' ? level.getMinY() : level.getMinBuildHeight();
    showBounds(x, minY, z, minY + level.getHeight());
    lastDimension = dimension;
    lastX = x;
    lastZ = z;
  });
})();
