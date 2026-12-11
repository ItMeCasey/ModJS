// Two recipe types for the headless self test: crushing (with limits) and washing (its recipe is removed again by type).
StartupEvents.registry('recipe_type', e => {
  e.create('modjs_test:crushing').maxInputs(3).maxOutputs(2);
  e.create('modjs_test:washing');
});
