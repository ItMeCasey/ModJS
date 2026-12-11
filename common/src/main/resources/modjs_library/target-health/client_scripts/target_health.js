// Target Mob Health Bar: shows a smooth top-center HP bar for the living entity under your crosshair.

(function () {
  const J = name => Java.loadClass(name);

  const cfg = Config.register('target_health', {
    enabled: Config.bool(true, { comment: 'Show target entity health bar' })
  }, { side: 'client' });

  const nameText = Overlay.text('target_hp_name', {
    anchor: 'top',
    y: 52,
    text: '',
    color: '#FFFFFF',
    shadow: true,
    visible: false
  });

  const hpBar = Overlay.bar('target_hp_bar', {
    anchor: 'top',
    y: 64,
    width: 140,
    height: 10,
    value: 20,
    max: 20,
    color: '#CC2222',
    color2: '#FF6644',
    background: '#AA10141C',
    border: '#FFFFFFFF',
    borderSize: 1,
    label: '{value} / {max}',
    smooth: 250,
    visible: false
  });

  function hide() {
    nameText.visible = false;
    hpBar.visible = false;
  }

  let cachedMc = null;
  let cachedLiving = null;

  ClientEvents.loggedOut(hide);

  ClientEvents.tick(() => {
    let mc = null;
    try {
      if (!cachedMc) cachedMc = J('net.minecraft.client.Minecraft');
      mc = cachedMc.getInstance();
    } catch (e) {
      return;
    }
    if (!mc || mc.level == null || mc.player == null || !cfg.enabled) {
      hide();
      return;
    }
    try {
      const entity = mc.crosshairPickEntity;
      if (!cachedLiving) cachedLiving = J('net.minecraft.world.entity.LivingEntity');
      if (entity != null && (entity instanceof cachedLiving)) {
        const hp = Math.max(0, Math.ceil(entity.getHealth()));
        const max = Math.max(1, Math.ceil(entity.getMaxHealth()));
        nameText.text = String(entity.getDisplayName().getString());
        nameText.visible = true;
        hpBar.max = max;
        hpBar.value = hp;
        hpBar.visible = true;
      } else {
        hide();
      }
    } catch (e) {
      hide();
    }
  });
})();
