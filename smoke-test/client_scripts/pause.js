// Edits the in-game Pause menu, the same way client_scripts/title.js edits the main menu. A client launch that opens the
// pause screen (Escape in a world) swaps in this description, which proves the ClientBridge PauseScreen hook fires and
// applies the edit. Mirrors ClientEvents.titleScreen.
ClientEvents.pauseScreen(event => {
  event.button('Back to Game', 'resume');
  event.button('Options', 'options');
  event.button('Say hi', () => console.log('hi from the pause menu'), { x: 130, y: 60, width: 60 });
  event.button('Quit to Title', 'quit');
  event.text('Paused by ModJS', { y: 8, anchor: 'top' });
});
