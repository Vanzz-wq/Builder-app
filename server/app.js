import { createServer } from 'node:http';
import { readFileSync } from 'node:fs';
import metadata from '../package.json' with { type: 'json' };

const files = new Map();
for (const [path, type] of Object.entries({
  'frontend/index.html': 'text/html',
  'frontend/style.css': 'text/css',
  'frontend/status.js': 'text/javascript',
  'assets/logo.svg': 'image/svg+xml',
  'assets/stack.svg': 'image/svg+xml'
})) {
  const route = path.endsWith('.html') ? '/' : '/' + path;
  files.set(route, { type, body: readFileSync(new URL('../' + path, import.meta.url)) });
}

export function createApp() {
  return createServer((req, res) => {
    res.setHeader('Content-Security-Policy', "default-src 'self'; frame-ancestors 'none'");
    res.setHeader('Cache-Control', 'no-store');
    if (!['GET', 'HEAD'].includes(req.method)) {
      res.writeHead(405, { Allow: 'GET, HEAD' });
      return res.end();
    }

    const path = req.url.split('?')[0];
    if (path === '/api/health') {
      res.writeHead(200, { 'Content-Type': 'application/json' });
      return res.end(JSON.stringify({ status: 'ok', version: metadata.version }));
    }

    const file = files.get(path);
    if (!file) {
      res.writeHead(404);
      return res.end('Not found');
    }
    res.writeHead(200, { 'Content-Type': file.type + '; charset=utf-8' });
    res.end(file.body);
  });
}
