// Crop Trample Prevention: prevents players and mobs from trampling farmland into dirt.

(function () {
  const cfg = Config.register('no_crop_trample', {
    enabled: Config.bool(true, { comment: 'Prevent farmland from being trampled' }),
    playersOnly: Config.bool(false, { comment: 'If true, only prevent players from trampling (mobs still can)' })
  });

  BlockEvents.farmlandTrampled(event => {
    if (!cfg.enabled) return;
    if (cfg.playersOnly && !event.player) return;
    event.cancel();
  });
})();
