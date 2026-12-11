// Takes the title screen frames for the wiki's buttonSprites entry: idle, hover (mouse over a button) and pressed (mouse down on it).
// Everything is driven from inside the game: the mouse position is the game's own, the press goes straight to the screen.
(function () {
  const J = n => Java.loadClass(n);
  const log = m => console.log('WIKI-TITLE ' + m);
  let mc = null, seen = 0, target = null;
  Client.skipExperimentalWarning();
  Client.hideToasts('all');
  ClientEvents.titleScreen(event => {
    event.background('dirt');
    event.logo('vanilla');
    event.buttonSprites({ idle: 'mypack:widget/button', hover: 'mypack:widget/button_hover', pressed: 'mypack:widget/button_pressed' });
    event.button('Play', 'singleplayer');
    event.button('Servers', 'multiplayer');
    event.button('Quit', 'quit');
  });
  const screenOf = () => { let s; try { s = mc.screen; } catch (e) { s = undefined; } if (s !== undefined) return s; try { return mc.gui.screen(); } catch (e) { return null; } };
  const scale = () => mc.getWindow().getGuiScale();
  const center = () => ({ x: target.getX() + target.getWidth() / 2, y: target.getY() + target.getHeight() / 2 });
  ClientEvents.tick(() => {
    if (mc == null) mc = J('net.minecraft.client.Minecraft').getInstance();
    const screen = screenOf();
    if (screen == null || String(screen).indexOf('ScriptedTitleScreen') < 0) return;
    seen++;
    if (seen === 30) {
      const children = screen.children();
      const found = [];
      for (let i = 0; i < children.size(); i++) {
        const child = children.get(i);
        if (String(child).indexOf('SpriteButton') >= 0) found.push(child);
      }
      log('sprite buttons ' + found.length + ' of ' + children.size() + ' widgets, first ' + String(children.get(0)));
      target = found.length > 1 ? found[1] : null;
      J('com.itmecasey.modjs.client.ClientTweaks').moveMouse(2, 2);
    }
    if (target == null) { if (seen > 60) { log('no sprite buttons: the buttonSprites call did not take effect'); mc.stop(); } return; }
    if (seen === 60) { Client.screenshot('wiki_title_idle.png'); log('idle frame'); }
    if (seen === 70) { var hoverAt = center(); J('com.itmecasey.modjs.client.ClientTweaks').moveMouse(hoverAt.x * scale(), hoverAt.y * scale()); }
    if (seen === 100) { Client.screenshot('wiki_title_hover.png'); log('hover frame'); }
    if (seen === 110) {
      var pressAt = center();
      try {
        var pressEvent = new (J('net.minecraft.client.input.MouseButtonEvent'))(pressAt.x, pressAt.y, new (J('net.minecraft.client.input.MouseButtonInfo'))(0, 0));
        log('press handled ' + screen.mouseClicked(pressEvent, false));
      } catch (e) { log('press skipped on this version'); }
    }
    if (seen === 140) { Client.screenshot('wiki_title_pressed.png'); log('pressed frame'); }
    if (seen === 150) { log('done'); mc.stop(); }
  });
})();
