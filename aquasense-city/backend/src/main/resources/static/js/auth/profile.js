/* Profile page, password change and administrator user list. */
window.AquaProfile = function (state, refreshAuthButton) {
  'use strict';
  var api = window.AquaApi, ui = window.AquaUi;
  var byId = ui.byId, setText = ui.setText, clear = ui.clear, make = ui.make,
      formatDate = ui.formatDate, label = ui.label, fieldProblem = ui.fieldProblem;

  /* ------------------------------------------------------------ profile page */

  async function loadProfile() {
    var errorBox = byId('profileLoadError');
    errorBox.textContent = ''; errorBox.className = 'auth-message';
    setText('profileStatus', 'Loading your profile…');
    try {
      var results = await Promise.all([api.me.get(), api.me.reports(), api.me.alerts()]);
      state.profileData = { profile: results[0], reports: results[1], alerts: results[2] };
      renderProfile();
      setText('profileStatus', '');
      if (state.user && state.user.role === 'ADMIN') loadAdminUsers();
    } catch (err) {
      setText('profileStatus', '');
      if (err.status === 401) return;   // handled by the session-expired listener
      errorBox.textContent = err.message; errorBox.className = 'auth-message err';
    }
  }

  function renderProfile() {
    var data = state.profileData;
    if (!data) return;
    var p = data.profile;
    byId('profileName').value = p.displayName || '';
    byId('profileEmail').value = p.email || '';
    byId('profileBio').value = p.bio || '';
    byId('profileSeverity').value = p.alertMinSeverity || 'MODERATE';
    byId('profileAvatar').textContent = (p.displayName || 'A').trim().charAt(0).toUpperCase();
    setText('profileRole', p.role === 'ADMIN' ? 'Administrator account' : 'Citizen account');
    setText('profileSince', p.createdAt ? 'Member since ' + formatDate(p.createdAt) : '');
    byId('adminCard').style.display = p.role === 'ADMIN' ? 'block' : 'none';
    renderReports(data.reports);
    renderAlertList(data.alerts);
    refreshProfileStats();
  }

  function renderReports(reports) {
    var list = byId('myReportsList'); clear(list);
    if (!reports.length) { list.appendChild(make('li', 'You have not submitted any reports yet.', 'empty-note')); return; }
    reports.forEach(function (r) {
      var li = make('li');
      li.appendChild(make('strong', label(r.category)));
      li.appendChild(make('span', label(r.status), 'badge'));
      li.appendChild(make('span', label(r.severity) + ' severity', 'badge'));
      li.appendChild(make('small', r.description));
      li.appendChild(make('small', formatDate(r.createdAt)));
      list.appendChild(li);
    });
  }

  function renderAlertList(alerts) {
    var list = byId('myAlertsList'); clear(list);
    if (!alerts.length) { list.appendChild(make('li', 'No alerts for you right now.', 'empty-note')); return; }
    alerts.forEach(function (a) {
      var li = make('li');
      li.appendChild(make('strong', a.title));
      li.appendChild(make('span', label(a.severity), 'badge warn'));
      li.appendChild(make('span', label(a.alertKind), 'badge'));   // OFFICIAL / SYSTEM_GENERATED / CITIZEN_REPORT / DEMO
      li.appendChild(make('small', a.description));
      li.appendChild(make('small', (a.areaName ? a.areaName + ' · ' : '') + a.sourceLabel + ' · ' + formatDate(a.startsAt)));
      list.appendChild(li);
    });
  }

  window.refreshProfileStats = function () {
    var data = state.profileData;
    setText('myAlertCount', data ? String(data.alerts.length) : '0');
    setText('myReportCount', data ? String(data.reports.length) : '0');
  };

  async function saveProfile() {
    setText('errProfileName', ''); byId('profileName').classList.remove('invalid');
    var name = byId('profileName').value.trim();
    if (name.length < 2) { fieldProblem('profileName', 'errProfileName', 'Please enter a display name (at least 2 characters).'); return; }
    var button = byId('saveProfile'); button.disabled = true;
    setText('profileStatus', 'Saving…');
    try {
      var updated = await api.me.update({
        displayName: name,
        bio: byId('profileBio').value.trim() || null,
        preferredLocalityId: state.profileData && state.profileData.profile.preferredLocality ? state.profileData.profile.preferredLocality.id : null,
        alertMinSeverity: byId('profileSeverity').value
      });
      state.profileData.profile = updated;
      state.user.displayName = updated.displayName;
      demoSession.name = updated.displayName;
      refreshAuthButton(); renderProfile();
      setText('profileStatus', 'Profile saved.');
    } catch (err) {
      setText('profileStatus', '');
      var fields = api.fieldErrors(err, 'displayName');
      if (fields.displayName) fieldProblem('profileName', 'errProfileName', fields.displayName);
      else if (err.status !== 401) setText('profileStatus', err.message);
    } finally { button.disabled = false; }
  }

  async function changePassword() {
    ['errCurrentPw', 'errNewPw', 'errConfirmPw'].forEach(function (id) { setText(id, ''); });
    var current = byId('pwCurrent').value, next = byId('pwNew').value, confirm = byId('pwConfirm').value;
    if (!current) { setText('errCurrentPw', 'Enter your current password.'); return; }
    if (!next) { setText('errNewPw', 'Enter a new password.'); return; }
    if (next !== confirm) { setText('errConfirmPw', 'The two new passwords do not match.'); return; }
    var button = byId('changePassword'); button.disabled = true;
    setText('passwordStatus', 'Updating…');
    try {
      await api.me.changePassword({ currentPassword: current, newPassword: next });
      byId('pwCurrent').value = ''; byId('pwNew').value = ''; byId('pwConfirm').value = '';
      setText('passwordStatus', 'Password changed. Your other devices have been signed out.');
    } catch (err) {
      setText('passwordStatus', '');
      if (err.code === 'CURRENT_PASSWORD_INCORRECT') setText('errCurrentPw', err.message);
      else if (err.code === 'VALIDATION_ERROR') setText('errNewPw', api.fieldErrors(err, 'newPassword').newPassword || err.message);
      else if (err.status !== 401) setText('passwordStatus', err.message);
    } finally { button.disabled = false; }
  }

  /* ------------------------------------------------------------ administration (ADMIN only; the server enforces it too) */

  async function loadAdminUsers() {
    var body = byId('adminUsersBody'); clear(body);
    setText('adminStatus', 'Loading users…');
    try {
      var users = await api.admin.users();
      setText('adminStatus', users.length + ' user(s)');
      users.forEach(function (u) {
        var tr = document.createElement('tr');
        tr.appendChild(make('td', u.displayName || '—'));
        tr.appendChild(make('td', u.email));
        tr.appendChild(make('td', label(u.role) + (u.locked ? ' (locked)' : '') + (u.enabled ? '' : ' (disabled)')));
        var action = document.createElement('td');
        var button = make('button', u.enabled ? 'Disable' : 'Enable', 'btn gh');
        button.type = 'button';
        button.disabled = state.user && u.id === state.user.id;
        button.addEventListener('click', async function () {
          button.disabled = true;
          try { await api.admin.setEnabled(u.id, !u.enabled); loadAdminUsers(); }
          catch (err) { setText('adminStatus', err.message); button.disabled = false; }
        });
        action.appendChild(button);
        tr.appendChild(action);
        body.appendChild(tr);
      });
    } catch (err) {
      setText('adminStatus', err.status === 401 ? '' : err.message);
    }
  }

  return { load: loadProfile, save: saveProfile, changePassword: changePassword };
};
