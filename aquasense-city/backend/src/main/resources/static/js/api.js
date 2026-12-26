/*
 * AquaApi - the ONLY place in the frontend that talks to the Spring Boot backend.
 *
 * Security rules followed here:
 *  - The login session lives in an HttpOnly cookie that JavaScript cannot read.
 *  - Nothing secret (password, token) is ever written to localStorage or sessionStorage.
 *  - The XSRF-TOKEN cookie (a CSRF token, not a login credential) is copied into the
 *    X-XSRF-TOKEN header on every request that changes data.
 *  - Failures are never hidden: network problems and server errors become ApiError objects
 *    that the screens show to the user.
 */
(function (global) {
  'use strict';

  class ApiError extends Error {
    constructor(status, code, message, errors) {
      super(message);
      this.name = 'ApiError';
      this.status = status;      // HTTP status, 0 = could not reach the server
      this.code = code;          // stable text such as INVALID_CREDENTIALS
      this.errors = errors || []; // list of "field: message" strings for validation problems
    }
  }

  function readCookie(name) {
    const entry = document.cookie.split('; ').find(function (c) { return c.indexOf(name + '=') === 0; });
    return entry ? decodeURIComponent(entry.slice(name.length + 1)) : null;
  }

  async function ensureCsrfToken() {
    if (!readCookie('XSRF-TOKEN')) {
      await fetch('/api/auth/csrf', { credentials: 'same-origin' });
    }
    return readCookie('XSRF-TOKEN');
  }

  /* Tells status.js about real outages. ML_* / MODEL_* answers are shown next to the form instead. */
  function announce(name, status) {
    global.dispatchEvent(new CustomEvent(name, { detail: { status: status } }));
  }
  function networkError() {
    announce('aqua:server-error', 0);
    return new ApiError(0, 'NETWORK', 'Cannot reach the server. Check your connection and try again.');
  }

  async function request(method, path, body, isRetry) {
    const headers = { 'Accept': 'application/json' };
    const options = { method: method, headers: headers, credentials: 'same-origin' };
    if (method !== 'GET') {
      try {
        const token = await ensureCsrfToken();
        if (token) headers['X-XSRF-TOKEN'] = token;
      } catch (e) {
        throw networkError();
      }
    }
    if (body !== undefined) {
      headers['Content-Type'] = 'application/json';
      options.body = JSON.stringify(body);
    }

    let response;
    try {
      response = await fetch(path, options);
    } catch (e) {
      throw networkError();
    }

    if (response.status < 500) announce('aqua:server-ok', response.status);
    if (response.status === 204) return null;
    let data = null;
    const text = await response.text();
    if (text) {
      try { data = JSON.parse(text); } catch (e) { data = null; }
    }

    if (!response.ok) {
      const code = (data && data.code) || ('HTTP_' + response.status);
      if (response.status >= 500 && !/^(ML_|MODEL_|NOT_IMPLEMENTED)/.test(code)) {
        announce('aqua:server-error', response.status);
      }
      // an expired CSRF token is refreshed once, transparently
      if (response.status === 403 && code === 'CSRF_INVALID' && !isRetry) {
        document.cookie = 'XSRF-TOKEN=; Max-Age=0; path=/';
        return request(method, path, body, true);
      }
      const message = (data && data.detail) || 'The server could not complete the request (HTTP ' + response.status + ').';
      const error = new ApiError(response.status, code, message, data && data.errors);
      // a 401 on anything except the login call itself means the session is gone
      if (response.status === 401 && path !== '/api/auth/login') {
        global.dispatchEvent(new CustomEvent('aqua:unauthenticated'));
      }
      throw error;
    }
    return data;
  }

  /*
   * Turns validation errors into { fieldName: message }. Server messages look like
   * "email: must be a valid email address". A message without "field:" (for example the
   * password rules) is assigned to defaultField.
   */
  function fieldErrors(error, defaultField) {
    const result = {};
    (error.errors || []).forEach(function (line) {
      const match = /^(\w+): (.*)$/.exec(line);
      const field = match ? match[1] : defaultField;
      const text = match ? match[2] : line;
      result[field] = result[field] ? result[field] + ' ' + text : text;
    });
    return result;
  }

  global.AquaApi = {
    ApiError: ApiError,
    request: request,
    fieldErrors: fieldErrors,
    auth: {
      register: function (body) { return request('POST', '/api/auth/register', body); },
      login: function (body) { return request('POST', '/api/auth/login', body); },
      logout: function () { return request('POST', '/api/auth/logout'); },
      me: function () { return request('GET', '/api/auth/me'); }
    },
    me: {
      get: function () { return request('GET', '/api/me'); },
      update: function (body) { return request('PUT', '/api/me/profile', body); },
      changePassword: function (body) { return request('POST', '/api/me/password', body); },
      reports: function () { return request('GET', '/api/me/reports'); },
      alerts: function () { return request('GET', '/api/me/alerts'); }
    },
    admin: {
      users: function () { return request('GET', '/api/admin/users'); },
      setEnabled: function (id, enabled) { return request('PATCH', '/api/admin/users/' + encodeURIComponent(id) + '/enabled', { enabled: enabled }); }
    },
    localities: {
      list: function () { return request('GET', '/api/localities'); }
    },
    ml: {
      predictDemand: function (body) { return request('POST', '/api/ml/demand/predict', body); }
    }
  };
})(typeof window !== 'undefined' ? window : globalThis);
