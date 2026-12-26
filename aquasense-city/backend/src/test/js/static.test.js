/* Static checks for the served frontend. Run:  node backend/src/test/js/static.test.js */
const assert = require('assert');
const fs = require('fs');
const path = require('path');
const root = path.join(__dirname, '../../main/resources/static');

function files(dir) {
  return fs.readdirSync(dir, { withFileTypes: true })
    .flatMap(e => e.isDirectory() ? files(path.join(dir, e.name)) : [path.join(dir, e.name)]);
}
const html = fs.readFileSync(path.join(root, 'index.html'), 'utf8');

for (const [, ref] of html.matchAll(/(?:src|href)="((?:js|css)\/[^"]+)"/g)) {
  assert.ok(fs.existsSync(path.join(root, ref)), 'missing file referenced by index.html: ' + ref);
}
for (const file of files(root).filter(f => /\.(html|js|css)$/.test(f))) {
  const text = fs.readFileSync(file, 'utf8');
  assert.ok(!/(backend|database)[^.\n]{0,40}(not connected|offline|disconnected)|no backend|standalone (local )?(edition|demo|mode)/i.test(text),
    'disconnected-backend wording in ' + file);
  if (file.endsWith('.js')) new Function(text); // syntax check
}
assert.ok(!files(root).some(f => /standalone-original/.test(f)), 'legacy page must not be served');
assert.strictEqual((html.match(/<style/g) || []).length, (html.match(/<\/style>/g) || []).length, 'unbalanced <style> tags');
console.log('static frontend checks passed');
