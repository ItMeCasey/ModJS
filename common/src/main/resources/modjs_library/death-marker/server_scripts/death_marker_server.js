// Death Waypoint (Server): sends death coordinates to the player on death.

(function () {
  PlayerEvents.death(event => {
    if (!event.player) return;
    Network.sendToPlayer(event.player, 'death_marker:set', {
      x: Math.floor(event.x),
      y: Math.floor(event.y),
      z: Math.floor(event.z),
      dim: String(event.dimension || 'minecraft:overworld')
    });
  });
})();
