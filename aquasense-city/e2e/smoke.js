/*
 * Browser smoke test (Chromium via Playwright) with an axe-core accessibility scan.
 *
 *  Mock mode (default): serves static/ itself and fakes /api/**. No Java, MySQL or ML needed.
 *      Database persistence is NOT tested in this mode and is reported as SKIP.
 *  Live mode: E2E_BASE_URL=http://localhost:8080 against the running stack (model already trained).
 *      E2E_DB_COUNT_CMD   command printing the number of rows in ml_predictions
 *      E2E_ML_STOP_CMD    command that stops the ML service (then E2E_ML_START_CMD restarts it)
 */
const fs = require('fs');
const path = require('path');
const http = require('http');
const { execSync } = require('child_process');
let pw; try { pw = require('playwright'); } catch (e) { pw = require('playwright-core'); }

const ROOT = path.join(__dirname, '../backend/src/main/resources/static');
const LIVE = process.env.E2E_BASE_URL;
let failed = 0;
function check(name, ok, detail) {
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok || !detail ? '' : '  -> ' + detail));
  if (!ok) failed++;
}
const skip = (name, why) => console.log('SKIP ' + name + '  (' + why + ')');

function serve() {
  const types = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css' };
  return new Promise(resolve => {
    const s = http.createServer((req, res) => {
      let p = decodeURIComponent(req.url.split('?')[0]);
      if (p === '/') p = '/index.html';
      const file = path.join(ROOT, path.normalize(p));
      if (!file.startsWith(ROOT) || !fs.existsSync(file)) { res.writeHead(404); return res.end(); }
      res.writeHead(200, { 'Content-Type': types[path.extname(file)] || 'application/octet-stream' });
      fs.createReadStream(file).pipe(res);
    }).listen(0, '127.0.0.1', () => resolve(s));
  });
}

const mock = { signedIn: false, ml: 'up', down: false, predictions: 0 };
async function fakeApi(route) {
  const url = new URL(route.request().url()).pathname;
  const reply = (status, body) => route.fulfill({ status, contentType: 'application/json', body: body === undefined ? '' : JSON.stringify(body) });
  if (mock.down) return route.abort();
  const user = { id: 1, email: 'e2e@example.com', displayName: 'Test User', role: 'CITIZEN' };
  if (url === '/api/auth/csrf') return reply(204);
  if (url === '/api/auth/login') { mock.signedIn = true; return reply(200, user); }
  if (url === '/api/auth/logout') { mock.signedIn = false; return reply(204); }
  if (!mock.signedIn) return reply(401, { code: 'UNAUTHENTICATED', detail: 'Please sign in to continue.' });
  if (url === '/api/auth/me') return reply(200, user);
  if (url === '/api/me') return reply(200, { ...user, alertMinSeverity: 'LOW', preferredLocality: null });
  if (url === '/api/me/reports' || url === '/api/me/alerts') return reply(200, []);
  if (url === '/api/localities') return reply(200, [{ code: 'whitefield', name: 'Whitefield (from database)', latitude: 12.97, longitude: 77.75, cityCorporation: 'East', sourceName: 'Sample set', sourceDate: '2026-12-25' }]);
  if (url === '/api/ml/demand/predict') {
    if (mock.ml === 'down') return reply(503, { code: 'ML_SERVICE_UNAVAILABLE', detail: 'The prediction service is not available right now.' });
    mock.predictions++;
    return reply(200, { predictedDemandMl: 21.5, modelName: 'RidgeRegression', modelVersion: 'test', decisionInsights: ['Decision support only.'] });
  }
  return reply(404, { code: 'NOT_FOUND', detail: 'Not found' });
}

(async () => {
  const server = LIVE ? null : await serve();
  const base = LIVE || 'http://127.0.0.1:' + server.address().port;
  const launch = { headless: true };
  if (process.env.CHROMIUM_PATH) {
    launch.executablePath = process.env.CHROMIUM_PATH;
    launch.args = JSON.parse(process.env.CHROMIUM_ARGS || '[]');
  }
  const browser = await pw.chromium.launch(launch);
  const page = await browser.newPage({ reducedMotion: 'reduce' });
  page.setDefaultTimeout(8000);
  const errors = [];
  page.on('pageerror', e => errors.push(e.message));
  // third-party hosts are stubbed in mock mode so the test is repeatable
  if (!LIVE) {
    await page.route(u => !u.href.startsWith(base), r => r.request().url().includes('Chart.js')
      ? r.fulfill({ contentType: 'text/javascript', body: 'window.Chart=class{destroy(){}};Chart.defaults={};' })
      : r.abort());
    await page.route(base + '/api/**', fakeApi);
  }
  const text = sel => page.locator(sel).innerText();
  const settle = () => page.waitForTimeout(400);

  async function axe(label) {
    let source;
    try { source = fs.readFileSync(require.resolve('axe-core/axe.min.js'), 'utf8'); }
    catch (e) { return skip('accessibility scan ' + label, 'axe-core not installed'); }
    await page.evaluate(source);
    const bad = await page.evaluate(async () => (await window.axe.run(document, { runOnly: ['wcag2a', 'wcag2aa'], rules: { 'color-contrast': { enabled: false } } }))
      .violations.map(v => v.id + ': ' + v.nodes.map(n => n.target.join(' ')).slice(0, 4).join(', ')));
    check('accessibility (WCAG A/AA, contrast not scanned) ' + label, bad.length === 0, bad.join(' | '));
  }

  try {
    // 1. sign-in guard
    await page.goto(base + '/#demand'); await settle();
    check('signed-out visitor is sent home with the sign-in dialog',
      await page.locator('#authModal.open').count() === 1 && await page.locator('#demand.on').count() === 0);
    await axe('sign-in dialog');

    if (LIVE) {
      const email = 'e2e-' + Date.now() + '@example.com';
      await page.click('#tabSignup'); await page.fill('#authName', 'Test User');
      await page.fill('#authEmail', email); await page.fill('#authPassword', 'Str0ngPassw0rd'); await page.fill('#authConfirm', 'Str0ngPassw0rd');
    } else {
      await page.fill('#authEmail', 'e2e@example.com'); await page.fill('#authPassword', 'Str0ngPassw0rd');
    }
    await page.click('#authSubmit');
    await page.waitForSelector('#dashboard.on'); await page.waitForSelector('#authModal.open', { state: 'detached' }).catch(() => {});
    await settle();

    // 2. locality load reaches the visible controls
    const options = await page.locator('#ward option').allInnerTexts();
    if (LIVE) check('12 localities listed', options.length === 12, String(options.length));
    else {
      check('database locality name shown in the forecast list', options.includes('Whitefield (from database)'), options[0]);
      check('database locality name shown in the dashboard list', (await page.locator('#dw option').allInnerTexts()).includes('Whitefield (from database)'));
    }
    await axe('dashboard');

    // 3. forecast + persistence
    await page.evaluate(() => { location.hash = '#demand'; }); await settle();
    const count = () => Number(execSync(process.env.E2E_DB_COUNT_CMD).toString().trim());
    const before = LIVE && process.env.E2E_DB_COUNT_CMD ? count() : null;
    await page.click('#go'); await page.waitForSelector('#out .res');
    check('forecast is shown', /ML\/day/.test(await text('#out')));
    if (before === null) skip('forecast saved in the database', LIVE ? 'E2E_DB_COUNT_CMD not set' : 'mock mode has no database');
    else check('forecast saved in the database', count() === before + 1);
    await axe('demand forecast');
    await page.selectOption('#ward', 'hebbal');
    check('old forecast is cleared when the locality changes', await page.locator('#out .res').count() === 0);

    // 4. ML down -> inline retry, user stays signed in
    const canStop = !LIVE || (process.env.E2E_ML_STOP_CMD && process.env.E2E_ML_START_CMD);
    if (!canStop) skip('ML-down inline retry', 'E2E_ML_STOP_CMD / E2E_ML_START_CMD not set');
    else {
      if (LIVE) execSync(process.env.E2E_ML_STOP_CMD); else mock.ml = 'down';
      await page.click('#go'); await page.waitForSelector('#retryPredict', { timeout: 40000 });
      check('ML down shows an inline retry and no site-wide banner', await page.locator('#serverStatus button:visible').count() === 0);
      check('ML down does not sign the user out', await page.locator('#headerLogout').isVisible() && await page.locator('#authModal.open').count() === 0);
      if (LIVE) { execSync(process.env.E2E_ML_START_CMD); await page.waitForTimeout(8000); } else mock.ml = 'up';
      await page.focus('#retryPredict'); await page.keyboard.press('Enter'); await page.waitForSelector('#out .res', { timeout: 40000 });
      check('keyboard retry recovers', true);
      check('focus is not lost after retry', await page.evaluate(() => document.activeElement !== document.body));
    }

    for (const p of ['flood', 'water', 'profile', 'home']) {
      await page.evaluate(h => { location.hash = '#' + h; }, p); await settle(); await axe(p);
    }

    // 5. sign out: nothing of the previous session is left; failed sign out is not faked
    if (!LIVE) {
      await page.evaluate(() => { location.hash = '#home'; }); await settle();
      mock.down = true; await page.click('#headerLogout'); await settle();
      check('failed sign-out does not pretend to be signed out', await page.locator('#headerLogout').isVisible());
      check('outage notice is announced in a live region', /server/i.test(await text('[role=status]#serverStatus')));
      await page.focus('#serverStatus [data-act=close]'); await page.keyboard.press('Escape');
      check('outage notice closes with Escape', await page.locator('#serverStatus button:visible').count() === 0);
      mock.down = false;
    }
    await page.click('#headerLogout'); await settle();
    check('forecast is removed after sign-out', await page.locator('#out .res').count() === 0);
    check('profile email is removed after sign-out', await page.inputValue('#profileEmail') === '');
    check('no JavaScript errors', errors.length === 0, errors.join(' | '));
  } catch (e) {
    check('test run completed', false, e.message.split('\n')[0]);
  }
  await browser.close();
  if (server) server.close();
  console.log(failed ? failed + ' check(s) FAILED' : 'all executed checks passed');
  process.exit(failed ? 1 : 0);
})();
