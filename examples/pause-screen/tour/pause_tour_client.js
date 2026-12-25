// Development only (scripts/pause_tour.py): proves ClientEvents.pauseScreen edits the in-game Pause menu on a real client,
// inside a loaded world. Registers a visibly non-vanilla pause menu (distinctive blue background, a title, a custom button),
// then from inside the game opens the vanilla PauseScreen so the ClientBridge hook swaps in the scripted one, screenshots
// it over the running game, invokes the resume path (what the 'resume' button and Escape both call) and checks the game
// resumed (screen cleared). No OS input, no cursor warping.
(function () {
  const mc = () => Java.loadClass('net.minecraft.client.Minecraft').getInstance();
  const PauseScreen = Java.loadClass('net.minecraft.client.gui.screens.PauseScreen');
  const hasScreen = () => mc().gui.screen() !== null;   // the sandbox blocks getClass(), so report presence, not the class name
  let ticks = -1;
  let waiting = 0;

  Client.skipExperimentalWarning();
  Client.hideToasts('all');

  ClientEvents.pauseScreen(event => {
    event.background(0x203A8A);                                  // distinctive solid blue — unmistakable vs the vanilla dim
    event.text('ModJS Pause Menu', { anchor: 'top', y: 24, color: 0xFFD700 });
    event.button('Hello from ModJS', () => console.log('PAUSE-TOUR custom button pressed'), { y: 70, width: 180 });
    event.button('Options', 'options', { y: 94, width: 180 });
    event.button('Back to Game', 'resume', { y: 118, width: 180 });
  });

  ClientEvents.loggedIn(() => { ticks = 0; });

  ClientEvents.tick(() => {
    if (ticks < 0) {                                            // not in a world yet
      waiting++;
      if (waiting === 900) { Client.screenshot('pause_stall.png'); console.log('PAUSE-TOUR stalled, never entered a world'); mc().stop(); }
      return;
    }
    ticks++;
    if (ticks === 40) {
      Client.screenshot('pause_before.png');                   // the running game, no menu
      console.log('PAUSE-TOUR in-game frame taken');
    }
    if (ticks === 60) {
      mc().gui.setScreen(new PauseScreen(true));               // vanilla PauseScreen -> ScreenEvent.Opening hook swaps it
    }
    if (ticks === 80) {
      console.log('PAUSE-TOUR pause screen open = ' + hasScreen());
      Client.screenshot('pause_edited.png');                   // the edited pause menu over the game
      console.log('PAUSE-TOUR pause frame taken');
    }
    if (ticks === 100) {
      const open = mc().gui.screen();                          // resume: what the 'resume' button and Escape both invoke
      if (open !== null) { open.onClose(); console.log('PAUSE-TOUR invoked resume (onClose)'); }
    }
    if (ticks === 120) {
      console.log(hasScreen() ? 'PAUSE-TOUR FAIL resume did not clear the screen' : 'PAUSE-TOUR resume returned to game');
      Client.screenshot('pause_after.png');                    // back in the game
    }
    if (ticks === 140) {
      console.log('PAUSE-TOUR clean client exit');
      mc().stop();
    }
  });
})();
