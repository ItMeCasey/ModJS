// Toasts of our own on joining a world must come through the event, which can read, change and hide them.
Client.skipExperimentalWarning(true);
let toastSteps = 0;
ClientEvents.toast(event => {
  if (event.title === 'ModJS selftest' && event.message === 'first text') {
    toastSteps = 1;
    event.setTitle('ModJS changed');
  } else if (event.title === 'ModJS hidden') {
    console.info('SELFTEST ' + (toastSteps === 1 ? 'PASS' : 'FAIL') + ' client toasts reach ClientEvents.toast with their text');
    event.hide();
  }
});
ClientEvents.loggedIn(event => {
  Client.showToast('ModJS selftest', 'first text');
  Client.clearToasts();
  Client.showToast('ModJS hidden', 'second text');
});
