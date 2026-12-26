/*
 * Sign-in, registration, profile and administration screens.
 * All account data comes from the Spring Boot API (see api.js). The browser keeps no accounts,
 * password hashes or tokens. Everything shown from the server is inserted with textContent,
 * never innerHTML, so stored text cannot run as script (XSS protection).
 *
 * Compatibility with the older demo code in index.html: it still reads the global variable
 * "demoSession" and calls showAuth() / refreshProfileStats(). This file keeps those names working.
 * The sample flood-report and alert widgets keep their entries in localStorage (not on the server).
 * Profile and admin screens are in auth/profile.js; small DOM helpers are in auth/dom.js.
 */
(function () {
  'use strict';

  var api = window.AquaApi;
  var PROTECTED = ['dashboard', 'demand', 'flood', 'water', 'profile'];
  var state = { user: null, loaded: false, signup: false, serverDown: false, profileData: null };
  var ui = window.AquaUi;
  var byId = ui.byId, setText = ui.setText, fieldProblem = ui.fieldProblem;
  var profile = window.AquaProfile(state, function () { refreshAuthButton(); });
  var loadProfile = profile.load;
  function currentHash() { return (location.hash || '#home').slice(1); }

  /* ------------------------------------------------------------ session state */

  function applyUser(user) {
    state.user = user;
    // legacy variable used by the demo widgets in index.html
    demoSession = { id: user.id, name: user.displayName, email: user.email, role: user.role, bio: '' };
    refreshAuthButton();
    loadLegacyDemoState();
    window.dispatchEvent(new CustomEvent('aqua:signed-in'));
  }

  function clearUser() {
    state.user = null;
    state.profileData = null;
    demoSession = null;
    if (typeof ALERTS !== 'undefined') { ALERTS = []; }
    if (typeof renderAlerts === 'function') renderAlerts();
    if (typeof renderLocalReports === 'function') renderLocalReports();
    clearPrivateViews();
    refreshAuthButton();
  }

  /* Nothing belonging to the previous user may stay in the page (shared computers). */
  function clearPrivateViews() {
    if (typeof resetForecast === 'function') resetForecast();
    ['profileName', 'profileEmail', 'profileBio', 'pwCurrent', 'pwNew', 'pwConfirm'].forEach(function (id) { byId(id).value = ''; });
    ['profileRole', 'profileSince', 'profileStatus', 'passwordStatus', 'adminStatus'].forEach(function (id) { setText(id, ''); });
    ['myReportsList', 'myAlertsList', 'adminUsersBody'].forEach(function (id) { ui.clear(byId(id)); });
    byId('profileAvatar').textContent = 'A';
    byId('adminCard').style.display = 'none';
    byId('fr').textContent = '';
    window.refreshProfileStats();
  }

  /* Old demo behaviour kept until the integration phase: browser-local sample alerts, clearly labelled as samples. */
  function loadLegacyDemoState() {
    try {
      if (typeof alertKey === 'function') {
        ALERTS = (function () { try { return JSON.parse(localStorage.getItem(alertKey()) || '[]'); } catch (e) { return []; } })();
      }
      if (typeof renderAlerts === 'function') renderAlerts();
      if (typeof renderLocalReports === 'function') renderLocalReports();
      if (typeof DATA !== 'undefined' && typeof pushAlert === 'function') {
        DATA.floods.filter(function (f) { return f.status === 'Active'; }).forEach(function (f) {
          pushAlert('Flood', f.ward, f.id + ': ' + f.place + ', ' + f.sev + ' severity (sample incident)', 'fl' + f.id, f.t);
        });
      }
    } catch (e) { /* demo widgets must never break sign-in */ }
  }

  function refreshAuthButton() {
    var button = byId('authOpen');
    var user = state.user;
    if (button) button.textContent = user ? 'My account · ' + user.displayName : 'Sign in';
    var nav = byId('profileNav');
    if (nav) nav.style.display = user ? 'inline-block' : 'none';
    var out = byId('headerLogout');
    if (out) out.style.display = user ? 'inline-block' : 'none';
  }

  /* ------------------------------------------------------------ route guard */

  var legacyRoute = window.route;
  window.route = function () {
    var hash = currentHash();
    if (PROTECTED.indexOf(hash) !== -1 && !state.user && state.loaded) {
      history.replaceState(null, '', '#home');
      showAuth('login', state.serverDown
        ? 'The server is not reachable, so you cannot sign in right now.'
        : 'Please sign in to use your AquaSense workspace.');
    }
    legacyRoute();
    if (currentHash() === 'profile' && state.user) loadProfile();
  };

  /* ------------------------------------------------------------ sign-in dialog */

  var authModal = byId('authModal');
  var lastFocus = null;

  function clearAuthErrors() {
    ['errName', 'errEmail', 'errPassword', 'errConfirm'].forEach(function (id) { setText(id, ''); });
    ['authName', 'authEmail', 'authPassword', 'authConfirm'].forEach(function (id) { var el = byId(id); if (el) el.classList.remove('invalid'); });
    var banner = byId('authBanner');
    banner.textContent = ''; banner.className = 'auth-message';
  }
  function banner(message, kind) {
    var el = byId('authBanner');
    el.textContent = message;
    el.className = 'auth-message ' + (kind || 'err');
  }

  function applyMode() {
    var signup = state.signup;
    setText('authTitle', signup ? 'Create your account' : 'Welcome back');
    setText('authSubtitle', signup ? 'Create a private account to follow your reports and alerts.' : 'Sign in to access your personal AquaSense workspace.');
    byId('authNameWrap').style.display = signup ? 'block' : 'none';
    byId('authConfirmWrap').style.display = signup ? 'block' : 'none';
    byId('authSubmit').textContent = signup ? 'Create account' : 'Sign in';
    byId('tabLogin').classList.toggle('active', !signup);
    byId('tabSignup').classList.toggle('active', signup);
    byId('authPassword').autocomplete = signup ? 'new-password' : 'current-password';
    updatePasswordRules();
  }

  window.showAuth = function (mode, message) {
    state.signup = mode === 'signup';
    clearAuthErrors();
    applyMode();
    if (message) banner(message, 'err');
    lastFocus = document.activeElement;
    authModal.classList.add('open');
    authModal.setAttribute('aria-hidden', 'false');
    setTimeout(function () { byId(state.signup ? 'authName' : 'authEmail').focus(); }, 60);
  };

  function closeAuth() {
    authModal.classList.remove('open');
    authModal.setAttribute('aria-hidden', 'true');
    byId('authPassword').value = ''; byId('authConfirm').value = '';
    if (lastFocus && lastFocus.focus) lastFocus.focus();
  }

  function updatePasswordRules() {
    var pw = byId('authPassword').value;
    var rules = { len: pw.length >= 10, lower: /[a-z]/.test(pw), upper: /[A-Z]/.test(pw), digit: /\d/.test(pw) };
    Object.keys(rules).forEach(function (key) {
      var li = document.querySelector('#pwRules [data-rule="' + key + '"]');
      if (li) li.classList.toggle('ok', rules[key]);
    });
    byId('pwRules').style.display = state.signup ? 'block' : 'none';
  }

  async function submitAuth(event) {
    event.preventDefault();
    clearAuthErrors();
    var email = byId('authEmail').value.trim();
    var password = byId('authPassword').value;
    var name = byId('authName').value.trim();
    var problems = false;

    if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email)) { fieldProblem('authEmail', 'errEmail', 'Enter a valid email address.'); problems = true; }
    if (!password) { fieldProblem('authPassword', 'errPassword', 'Enter your password.'); problems = true; }
    if (state.signup) {
      if (name.length < 2) { fieldProblem('authName', 'errName', 'Please enter your name (at least 2 characters).'); problems = true; }
      if (password && password !== byId('authConfirm').value) { fieldProblem('authConfirm', 'errConfirm', 'The two passwords do not match.'); problems = true; }
    }
    if (problems) return;

    var submit = byId('authSubmit');
    submit.disabled = true;
    try {
      var user;
      if (state.signup) {
        await api.auth.register({ displayName: name, email: email, password: password });
        user = await api.auth.login({ email: email, password: password });
      } else {
        user = await api.auth.login({ email: email, password: password });
      }
      applyUser(user);
      banner(state.signup ? 'Account created. Welcome to AquaSense City!' : 'Signed in successfully.', 'ok');
      setTimeout(function () { closeAuth(); location.hash = '#dashboard'; window.route(); }, 400);
    } catch (err) {
      showAuthError(err);
    } finally {
      submit.disabled = false;
    }
  }

  function showAuthError(err) {
    if (!(err instanceof api.ApiError)) { banner('Something unexpected went wrong. Please try again.'); return; }
    if (err.code === 'EMAIL_ALREADY_REGISTERED') { fieldProblem('authEmail', 'errEmail', err.message); return; }
    if (err.code === 'VALIDATION_ERROR') {
      var fields = api.fieldErrors(err, 'password');
      if (fields.displayName) fieldProblem('authName', 'errName', fields.displayName);
      if (fields.email) fieldProblem('authEmail', 'errEmail', fields.email);
      if (fields.password) fieldProblem('authPassword', 'errPassword', fields.password);
      if (!fields.displayName && !fields.email && !fields.password) banner(err.message);
      return;
    }
    banner(err.message);
  }

  /* ------------------------------------------------------------ sign out and session expiry */

  async function signOut() {
    try {
      await api.auth.logout();
    } catch (e) {
      // the session cookie is still valid unless the server said 401: do not pretend to be signed out
      if (e.status !== 401) return;
    }
    clearUser();
    location.hash = '#home';
    window.route();
  }

  window.addEventListener('aqua:unauthenticated', function () {
    if (!state.user) return;            // already signed out, nothing to do
    clearUser();
    if (PROTECTED.indexOf(currentHash()) !== -1) { history.replaceState(null, '', '#home'); window.route(); }
    showAuth('login', 'Your session has expired. Please sign in again.');
  });

  /* ------------------------------------------------------------ wiring */

  byId('authForm').addEventListener('submit', submitAuth);
  byId('authPassword').addEventListener('input', updatePasswordRules);
  byId('authClose').onclick = closeAuth;
  authModal.addEventListener('click', function (e) { if (e.target === authModal) closeAuth(); });
  document.addEventListener('keydown', function (e) { if (e.key === 'Escape' && authModal.classList.contains('open')) closeAuth(); });
  byId('tabLogin').onclick = function () { state.signup = false; clearAuthErrors(); applyMode(); };
  byId('tabSignup').onclick = function () { state.signup = true; clearAuthErrors(); applyMode(); };
  byId('authOpen').onclick = function () { if (state.user) location.hash = '#profile'; else showAuth('login'); };
  byId('saveProfile').onclick = profile.save;
  byId('changePassword').onclick = profile.changePassword;
  byId('profileLogout').onclick = signOut;
  byId('headerLogout').onclick = signOut;

  /* ------------------------------------------------------------ start: ask the server who is signed in */

  (async function init() {
    try {
      var user = await api.auth.me();
      applyUser(user);
    } catch (err) {
      state.serverDown = err.status === 0;   // 401 simply means "not signed in"; status.js shows outages
    } finally {
      state.loaded = true;
      document.body.classList.remove('auth-checking');
      refreshAuthButton();
      window.route();
    }
  })();
})();
