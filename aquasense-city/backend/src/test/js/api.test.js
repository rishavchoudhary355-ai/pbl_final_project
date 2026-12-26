/*
 * Tests for static/js/api.js. Run with Node.js (no npm install needed):
 *     node backend/src/test/js/api.test.js
 * A fake browser (cookies, fetch, localStorage) is used, so no server is needed.
 */
const assert = require('assert');
const path = require('path');

// ---- fake browser -------------------------------------------------------------------------
const jar = {};
const calls = [];
let script = [];            // queued fake server responses
globalThis.window = new EventTarget();
globalThis.document = {
  get cookie() { return Object.entries(jar).map(([k, v]) => k + '=' + v).join('; '); },
  set cookie(text) {
    const [pair, ...attrs] = text.split(';').map(s => s.trim());
    const [name, value] = pair.split('=');
    if (attrs.some(a => a.toLowerCase() === 'max-age=0')) delete jar[name]; else jar[name] = value;
  }
};
// the API client must never touch browser storage: any access fails the test
const forbidden = { get() { throw new Error('browser storage must not be used'); } };
Object.defineProperty(globalThis, 'localStorage', forbidden);
Object.defineProperty(globalThis, 'sessionStorage', forbidden);
globalThis.fetch = async (url, options) => {
  calls.push({ url, options });
  if (url === '/api/auth/csrf') { jar['XSRF-TOKEN'] = 'token-' + calls.length; return reply(204); }
  const next = script.shift();
  if (next === 'network-error') throw new TypeError('Failed to fetch');
  return reply(next.status, next.body);
};
function reply(status, body) {
  return { status, ok: status >= 200 && status < 300, text: async () => (body === undefined ? '' : JSON.stringify(body)) };
}
require(path.join(__dirname, '../../main/resources/static/js/api.js'));
const api = window.AquaApi;

let passed = 0;
async function test(name, fn) {
  calls.length = 0; script = []; for (const k of Object.keys(jar)) delete jar[k];
  try { await fn(); passed++; console.log('  ok   ' + name); }
  catch (e) { console.log('  FAIL ' + name + '\n       ' + e.message); process.exitCode = 1; }
}

(async () => {
  await test('GET sends cookies, no CSRF header, and parses JSON', async () => {
    script = [{ status: 200, body: { email: 'a@b.com' } }];
    const user = await api.auth.me();
    assert.strictEqual(user.email, 'a@b.com');
    assert.strictEqual(calls[0].options.credentials, 'same-origin');
    assert.strictEqual(calls[0].options.headers['X-XSRF-TOKEN'], undefined);
  });

  await test('POST first fetches a CSRF token and sends it in X-XSRF-TOKEN', async () => {
    script = [{ status: 200, body: { id: 1 } }];
    await api.auth.login({ email: 'a@b.com', password: 'x' });
    assert.strictEqual(calls[0].url, '/api/auth/csrf');
    assert.strictEqual(calls[1].url, '/api/auth/login');
    assert.ok(calls[1].options.headers['X-XSRF-TOKEN'].startsWith('token-'));
    assert.strictEqual(calls[1].options.headers['Content-Type'], 'application/json');
  });

  await test('204 responses return null', async () => {
    script = [{ status: 204 }];
    assert.strictEqual(await api.auth.logout(), null);
  });

  await test('server errors become ApiError with code, message and field errors', async () => {
    script = [{ status: 400, body: { code: 'VALIDATION_ERROR', detail: 'Please fix the highlighted problems.', errors: ['email: must be a valid email address', 'Password must contain a digit.'] } }];
    try { await api.auth.register({}); assert.fail('should throw'); }
    catch (e) {
      assert.ok(e instanceof api.ApiError);
      assert.strictEqual(e.status, 400);
      assert.strictEqual(e.code, 'VALIDATION_ERROR');
      const f = api.fieldErrors(e, 'password');
      assert.strictEqual(f.email, 'must be a valid email address');
      assert.strictEqual(f.password, 'Password must contain a digit.');
    }
  });

  await test('network failure is reported, never hidden', async () => {
    script = ['network-error'];
    try { await api.auth.me(); assert.fail('should throw'); }
    catch (e) { assert.strictEqual(e.status, 0); assert.strictEqual(e.code, 'NETWORK'); assert.ok(/Cannot reach the server/.test(e.message)); }
  });

  await test('401 on a normal call fires aqua:unauthenticated; 401 on login does not', async () => {
    let fired = 0;
    window.addEventListener('aqua:unauthenticated', () => fired++);
    script = [{ status: 401, body: { code: 'UNAUTHENTICATED', detail: 'Please sign in to continue.' } }];
    await assert.rejects(api.me.get());
    assert.strictEqual(fired, 1);
    script = [{ status: 401, body: { code: 'INVALID_CREDENTIALS', detail: 'Invalid email or password.' } }];
    await assert.rejects(api.auth.login({ email: 'a@b.com', password: 'bad' }));
    assert.strictEqual(fired, 1, 'a wrong password is not a session expiry');
  });

  await test('an expired CSRF token is refreshed and the request retried once', async () => {
    script = [{ status: 403, body: { code: 'CSRF_INVALID', detail: 'x' } }, { status: 204 }];
    await api.auth.logout();
    const posts = calls.filter(c => c.url === '/api/auth/logout');
    assert.strictEqual(posts.length, 2);
    assert.notStrictEqual(posts[0].options.headers['X-XSRF-TOKEN'], posts[1].options.headers['X-XSRF-TOKEN']);
  });

  await test('a second CSRF failure is not retried again', async () => {
    script = [{ status: 403, body: { code: 'CSRF_INVALID', detail: 'x' } }, { status: 403, body: { code: 'CSRF_INVALID', detail: 'x' } }];
    await assert.rejects(api.auth.logout());
    assert.strictEqual(calls.filter(c => c.url === '/api/auth/logout').length, 2);
  });

  await test('admin ids are URL-encoded', async () => {
    script = [{ status: 200, body: {} }];
    await api.admin.setEnabled('5/../x', false);
    assert.ok(calls.some(c => c.url === '/api/admin/users/5%2F..%2Fx/enabled'));
  });

  await test('ML demand prediction uses the signed-in Spring API and CSRF protection', async () => {
    script = [{ status: 200, body: { predictedDemandMl: 21.7, decisionInsights: ['Decision support only.'] } }];
    const request = { localityCode: 'whitefield', targetDate: '2026-12-13', populationEstimate: 210000, rainfallMm: 2, temperatureC: 30, previousDemandMl: 25.4 };
    const result = await api.ml.predictDemand(request);
    assert.strictEqual(result.predictedDemandMl, 21.7);
    const call = calls.find(c => c.url === '/api/ml/demand/predict');
    assert.ok(call, 'must call the Spring Boot ML route');
    assert.strictEqual(call.options.headers['Content-Type'], 'application/json');
    assert.ok(call.options.headers['X-XSRF-TOKEN']);
    assert.deepStrictEqual(JSON.parse(call.options.body), request);
  });

  console.log(passed + ' passed' + (process.exitCode ? ', some FAILED' : ''));
})();
