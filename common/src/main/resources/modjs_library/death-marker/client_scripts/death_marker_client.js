// Death Waypoint (Client): renders an in-world beacon label and HUD distance to your last death.

(function () {
  const J = name => Java.loadClass(name);

  let marker = null;
  let worldAt = null;
  const hud = Overlay.text('death_marker_hud', {
    anchor: 'top',
    y: 10,
    text: '',
    color: '#FF6666',
    background: '#AA181014',
    padding: 4,
    visible: false
  });

  function clearMarker() {
    marker = null;
    hud.visible = false;
    if (worldAt) {
      try { worldAt.remove('death_label'); } catch (e) {}
      worldAt = null;
    }
  }

  NetworkEvents.dataReceived('death_marker:set', event => {
    const data = event.data;
    if (!data) return;
    clearMarker();
    marker = { x: Number(data.x), y: Number(data.y), z: Number(data.z), dim: String(data.dim || '') };
    worldAt = Overlay.at(marker.x, marker.y + 1, marker.z);
    worldAt.text('death_label', {
      text: 'Death Point (' + marker.x + ', ' + marker.y + ', ' + marker.z + ')',
      y: 0.6,
      color: '#FF6666',
      background: '#99000000',
      distance: 128
    });
    hud.visible = true;
  });

  ClientEvents.keyBindings(e => {
    e.register('death_marker:clear', 'k', 'Death Marker: Clear');
  });

  ClientEvents.keyBindingPressed('death_marker:clear', clearMarker);
  ClientEvents.loggedOut(clearMarker);

  let cachedMc = null;
  let tickCount = 0;

  ClientEvents.tick(() => {
    if (!marker) return;
    let mc = null;
    try {
      if (!cachedMc) cachedMc = J('net.minecraft.client.Minecraft');
      mc = cachedMc.getInstance();
    } catch (e) {
      return;
    }
    if (!mc || mc.level == null || mc.player == null) return;

    tickCount++;
    if (tickCount % 4 !== 0) return;

    const world = Client.getWorld();
    const currentDim = world ? String(world.getDimension()) : '';
    if (marker.dim && currentDim && marker.dim !== currentDim) {
      hud.text = 'Death (' + marker.dim + '): ' + marker.x + ', ' + marker.y + ', ' + marker.z;
      return;
    }

    const dx = mc.player.getX() - marker.x;
    const dy = mc.player.getY() - marker.y;
    const dz = mc.player.getZ() - marker.z;
    const dist = Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
    if (dist <= 5) {
      clearMarker();
      return;
    }
    hud.text = 'Death Point: ' + dist + 'm (' + marker.x + ', ' + marker.y + ', ' + marker.z + ') [K to clear]';
  });
})();
