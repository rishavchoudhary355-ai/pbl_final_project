/* Small DOM helpers shared by the sign-in and profile scripts. Text is inserted with textContent only. */
(function () {
  'use strict';
  function byId(id) { return document.getElementById(id); }
  function setText(id, text) { var el = byId(id); if (el) el.textContent = text || ''; }
  function clear(el) { while (el.firstChild) el.removeChild(el.firstChild); }
  function make(tag, text, className) {
    var el = document.createElement(tag);
    if (text !== undefined && text !== null) el.textContent = text;
    if (className) el.className = className;
    return el;
  }
  function formatDate(iso) {
    if (!iso) return '';
    var d = new Date(iso);
    return isNaN(d.getTime()) ? '' : d.toLocaleString();
  }
  function label(value) {
    return String(value || '').toLowerCase().replace(/_/g, ' ').replace(/^./, function (c) { return c.toUpperCase(); });
  }

  function fieldProblem(inputId, errId, message) {
    setText(errId, message);
    var el = byId(inputId); if (el) el.classList.add('invalid');
  }

  window.AquaUi = { byId: byId, setText: setText, clear: clear, make: make, formatDate: formatDate, label: label, fieldProblem: fieldProblem };
})();
