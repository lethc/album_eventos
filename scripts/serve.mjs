import http from 'node:http';
import fs from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import QRCode from 'qrcode';

const root = path.resolve(fileURLToPath(new URL('../web/', import.meta.url)));
const port = Number(process.env.PORT || 3000);
const host = process.argv.includes('--lan') ? '0.0.0.0' : '127.0.0.1';
const types = { '.html': 'text/html', '.css': 'text/css', '.js': 'text/javascript', '.svg': 'image/svg+xml', '.png': 'image/png', '.jpg': 'image/jpeg' };
const server = http.createServer(async (req, res) => {
  try {
    const url = new URL(req.url, `http://${req.headers.host}`);
    if (url.pathname === '/qr.svg') {
      const event = url.searchParams.get('event') || 'boda-demo';
      if (!/^[A-Za-z0-9_-]{1,64}$/.test(event)) { res.writeHead(400); return res.end('Evento inválido'); }
      const svg = await QRCode.toString(`bodaalbum://event/${event}`, { type: 'svg', margin: 3, errorCorrectionLevel: 'M', color: { dark: '#493d38', light: '#fffcf6' } });
      res.writeHead(200, { 'Content-Type': 'image/svg+xml', 'Cache-Control': 'no-store' }); return res.end(svg);
    }
    let relative = decodeURIComponent(url.pathname);
    if (relative === '/') relative = '/index.html';
    if (relative === '/join') relative = '/join.html';
    const target = path.resolve(root, '.' + relative);
    if (!target.startsWith(root + path.sep)) { res.writeHead(403); return res.end('Acceso denegado'); }
    const bytes = await fs.readFile(target);
    res.writeHead(200, { 'Content-Type': `${types[path.extname(target)] || 'application/octet-stream'}; charset=utf-8`,
      'X-Content-Type-Options': 'nosniff', 'Cache-Control': 'no-cache',
      'Content-Security-Policy': "default-src 'self'; script-src 'self' https://www.gstatic.com; connect-src 'self' https://*.googleapis.com https://*.firebaseio.com wss://*.firebaseio.com; img-src 'self' data:; style-src 'self'; font-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'" });
    res.end(bytes);
  } catch { res.writeHead(404); res.end('No encontrado'); }
});
server.listen(port, host, () => console.log(`Mural: http://localhost:${port}\nDemo: http://localhost:${port}/?demo=1\nQR: http://localhost:${port}/join\n${host === '0.0.0.0' ? 'Acceso LAN habilitado para la red del evento.' : 'Servidor accesible sólo desde esta computadora.'}`));
