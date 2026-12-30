import { test, before, after } from 'node:test';
import assert from 'node:assert/strict';
import { once } from 'node:events';
import { createApp } from '../server/app.js';

const server = createApp();
let base;
before(async () => {
  server.listen(0, '127.0.0.1');
  await once(server, 'listening');
  base = 'http://127.0.0.1:' + server.address().port;
});
after(() => server.close());

test('health reports the preview version', async () => {
  const response = await fetch(base + '/api/health');
  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), { status: 'ok', version: '0.1.0' });
});

test('dashboard and local resources load', async () => {
  const html = await (await fetch(base)).text();
  assert.match(html, /Developer Preview/);
  for (const [, path] of html.matchAll(/(?:src|href)="(\/[^"]+)"/g)) {
    assert.equal((await fetch(base + path)).status, 200, path);
  }
});

test('private files and unimplemented endpoints are inaccessible', async () => {
  for (const path of ['/server/app.js', '/.env', '/api/builds']) {
    assert.equal((await fetch(base + path)).status, 404);
  }
});

test('rejects submissions', async () => {
  assert.equal((await fetch(base + '/api/health', { method: 'POST' })).status, 405);
});
