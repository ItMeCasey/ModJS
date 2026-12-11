// Blocks with state properties and a model or texture per state, for the headless self test.
StartupEvents.registry('block', event => {
  event.create('modjs_test:state_crop').texture('modjs_test:block/state_crop_0')
    .property('age', 0, 3).property('lit', false).property('mode', ['idle', 'active', 'broken'])
    .stateModel({ age: 3 }, 'modjs_test:block/state_crop_ripe')
    .stateTexture({ lit: true }, 'modjs_test:block/state_crop_lit');
  event.create('modjs_test:state_machine')
    .textures({ top: 'modjs_test:block/state_top', side: 'modjs_test:block/state_side', front: 'modjs_test:block/state_front' })
    .model('orientable').property('running', false)
    .stateTexture({ running: true }, { front: 'modjs_test:block/state_front_on' });
});
