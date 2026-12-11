// Sign Editor: right-click any sign (even if waxed, or shift+right-click) to open its text editor directly.

(function () {
  const BlockPos = Java.loadClass('net.minecraft.core.BlockPos');
  const SignBlockEntity = Java.loadClass('net.minecraft.world.level.block.entity.SignBlockEntity');

  const cfg = Config.register('sign_editor', {
    enabled: Config.bool(true, { comment: 'Enable direct sign editing on right-click' }),
    requireSneak: Config.bool(false, { comment: 'If true, require sneaking while right-clicking a sign' })
  });

  BlockEvents.rightClicked('#minecraft:signs', event => {
    if (!cfg.enabled || !event.player || !event.level) return;
    if (cfg.requireSneak && !event.sneaking) return;

    try {
      const pos = new BlockPos(event.x, event.y, event.z);
      const be = event.level.getBlockEntity(pos);
      if (be != null && (be instanceof SignBlockEntity)) {
        try {
          if (be.isWaxed()) be.setWaxed(false);
        } catch (e0) {}
        event.player.openTextEdit(be, true);
        event.cancel();
      }
    } catch (e) {
      console.log('sign_editor error: ' + e);
    }
  });
})();
