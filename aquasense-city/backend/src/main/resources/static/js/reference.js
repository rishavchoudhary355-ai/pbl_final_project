/* After sign-in, replaces the bundled locality names/coordinates with the database reference rows
   and refreshes everything on screen that already showed the bundled values. */
(function () {
  'use strict';
  function relabel(selectId) {
    Array.prototype.forEach.call(document.getElementById(selectId).options, function (o) {
      var w = DATA.wards.find(function (x) { return x.id === o.value; });
      if (w) o.textContent = w.name;
    });
  }
  window.addEventListener('aqua:signed-in', async function () {
    try {
      var rows = await window.AquaApi.localities.list();
      rows.forEach(function (row) {
        var w = DATA.wards.find(function (x) { return x.id === row.code; });
        if (!w) return;
        w.name = row.name;
        w.lat = Number(row.latitude);
        w.lng = Number(row.longitude);
        w.corp = row.cityCorporation || null;
        w.source = row.sourceName ? row.sourceName + (row.sourceDate ? ', ' + row.sourceDate : '') : null;
      });
      relabel('ward');
      relabel('dw');
      if (document.getElementById('dashboard').classList.contains('on')) dash();
      if (MAP.cur) { render(); if (MAP.view === 'list') list(); }
    } catch (e) {
      /* the bundled sample values stay; status.js reports real outages */
    }
  });
})();
