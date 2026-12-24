// A toast of our own on joining a world must come through the event, which hides it again.
ClientEvents.toast(event => {
  if (event.title === 'ModJS selftest') {
    console.info('SELFTEST PASS client toast reaches ClientEvents.toast');
    event.hide();
  }
});
ClientEvents.loggedIn(event => Client.showToast('ModJS selftest', 'hidden'));
