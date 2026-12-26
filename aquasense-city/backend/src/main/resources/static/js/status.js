/* Small, dismissible notice shown only after a real network failure or server (5xx) error.
   #serverStatus is an always-present live region; only the box inside it is shown or hidden. */
(function () {
  'use strict';
  var region = document.getElementById('serverStatus');
  if (!region) return;
  var box = region.querySelector('.server-toast');
  var text = box.querySelector('span');
  window.addEventListener('aqua:server-error', function (e) {
    text.textContent = e.detail.status === 0
      ? 'Could not reach the server.'
      : 'The server had a problem (HTTP ' + e.detail.status + ').';
    box.hidden = false;
  });
  window.addEventListener('aqua:server-ok', function () { box.hidden = true; });
  document.addEventListener('keydown', function (e) {
    if (e.key === 'Escape') box.hidden = true;
  });
  box.addEventListener('click', async function (e) {
    var act = e.target.getAttribute('data-act');
    if (act === 'close') box.hidden = true;
    if (act !== 'retry') return;
    try {
      await window.AquaApi.auth.me();
      /* signed in on the server but not on screen (the first load failed): reload to restore it */
      if (document.getElementById('headerLogout').style.display === 'none') location.reload();
    } catch (err) {
      /* api.js has already updated this notice, or the session ended */
    }
  });
})();
