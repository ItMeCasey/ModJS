// Auto-Equip: Shift+right-click an armor stand to instantly swap your worn armor with the armor on the stand.

(function () {
  const EquipmentSlot = Java.loadClass('net.minecraft.world.entity.EquipmentSlot');
  const ARMOR_SLOTS = [EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET];

  ItemEvents.entityInteracted(event => {
    if (!event.sneaking || !event.player || !event.entity) return;
    if (String(event.entityId) !== 'minecraft:armor_stand') return;

    const player = event.player;
    const stand = event.entity;
    let swapped = false;

    for (let i = 0; i < ARMOR_SLOTS.length; i++) {
      const slot = ARMOR_SLOTS[i];
      const playerItem = player.getItemBySlot(slot).copy();
      const standItem = stand.getItemBySlot(slot).copy();
      if (!playerItem.isEmpty() || !standItem.isEmpty()) {
        player.setItemSlot(slot, standItem);
        stand.setItemSlot(slot, playerItem);
        swapped = true;
      }
    }

    if (swapped) {
      Utils.playSound(event.dimension, 'minecraft:item.armor.equip_generic', event.x, event.y, event.z, 0.8, 1.0);
      event.cancel();
    }
  });
})();
