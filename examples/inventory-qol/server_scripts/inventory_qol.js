// Inventory QoL: automatically refills your hand from your inventory when a placed block stack runs out.

(function () {
  const cfg = Config.register('inventory_qol', {
    autoRefill: Config.bool(true, { comment: 'Refill hand from inventory when a placed block stack is depleted' })
  });

  BlockEvents.placed(event => {
    if (!cfg.autoRefill || !event.player) return;
    const player = event.player;
    const placedId = event.blockId;
    if (!placedId) return;

    Utils.runAfter(1, () => {
      try {
        const hand = player.getMainHandItem();
        if (hand && !hand.isEmpty()) return;
        const inv = player.getInventory();
        const size = inv.getContainerSize();
        for (let i = 0; i < size; i++) {
          const stack = inv.getItem(i);
          if (!stack || stack.isEmpty()) continue;
          const id = String(stack.getItem().toString());
          const fullId = id.indexOf(':') >= 0 ? id : 'minecraft:' + id;
          if (fullId === String(placedId)) {
            inv.setItem(inv.selected, stack.copy());
            inv.setItem(i, stack.copyWithCount(0));
            return;
          }
        }
      } catch (e) {}
    });
  });
})();
