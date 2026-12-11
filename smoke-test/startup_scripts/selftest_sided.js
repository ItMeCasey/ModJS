// A scripted block with sided item access, for the headless self test: hoppers and item handlers see only the slots each face exposes.
StartupEvents.registry('block', event => {
  event.create('modjs_test:sided_machine')
    .inventory({
      slots: [{ x: 44, y: 35, accepts: ['minecraft:cobblestone'] }, { x: 116, y: 35, output: true }, { x: 80, y: 35, noExtract: true }],
      sides: { top: [0, 2], bottom: [1, 2], north: [0, 1], south: [], east: [0], west: [1] }
    });
});
