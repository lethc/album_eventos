// Ilustraciones locales originales para la demostración, sin fotos personales ni recursos remotos.
import fs from 'node:fs/promises';
const palettes = [['#ccd6cc','#809987','#f6ebe1'],['#ead1ca','#b58082','#f9eee2'],['#d1c6b6','#9e896c','#f8ecdd'],['#c9d6da','#7d929e','#f8eee4']];
await fs.mkdir(new URL('../web/samples/', import.meta.url), { recursive: true });
for (let i = 0; i < 12; i++) {
  const [bg, accent, dress] = palettes[i % 4];
  const shift = i % 3 * 16;
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 600 480">
  <defs><linearGradient id="sky" x2="0" y2="1"><stop stop-color="${bg}"/><stop offset="1" stop-color="#f4e9d8"/></linearGradient><radialGradient id="light"><stop stop-color="#fff9df"/><stop offset="1" stop-color="#fff9df" stop-opacity="0"/></radialGradient></defs>
  <rect width="600" height="480" fill="url(#sky)"/><circle cx="${410 - shift}" cy="100" r="130" fill="url(#light)"/>
  <path d="M60 480V225C60 50 540 50 540 225V480" fill="none" stroke="#fdf9ed" stroke-width="16" opacity=".75"/>
  <path d="M90 480V225C90 80 510 80 510 225V480" fill="none" stroke="${accent}" stroke-width="2" opacity=".4"/>
  <g fill="${accent}" opacity=".6"><ellipse cx="85" cy="145" rx="18" ry="32" transform="rotate(-35 85 145)"/><ellipse cx="117" cy="117" rx="16" ry="30" transform="rotate(35 117 117)"/><ellipse cx="520" cy="157" rx="16" ry="28" transform="rotate(35 520 157)"/><ellipse cx="490" cy="122" rx="16" ry="30" transform="rotate(-35 490 122)"/></g>
  <g fill="#faf3e4"><circle cx="84" cy="173" r="17"/><circle cx="98" cy="160" r="14"/><circle cx="111" cy="177" r="14"/><circle cx="509" cy="168" r="16"/><circle cx="524" cy="183" r="13"/></g>
  <path d="M0 428Q150 373 300 412T600 412V480H0Z" fill="${accent}" opacity=".25"/>
  <g transform="translate(${shift - 15} 0)">
  <path d="M185 480L208 272Q248 241 287 274L310 480Z" fill="${i % 2 ? '#545d57' : '#6e7d80'}"/><path d="M228 270L249 328L270 270" fill="#fcf8ee"/>
  <path d="M248 278L254 315L246 336L240 315Z" fill="${accent}"/>
  <ellipse cx="248" cy="225" rx="38" ry="48" fill="#d6ad92"/><path d="M211 223Q199 171 245 171Q289 173 284 213Q252 187 211 223" fill="#5a463c"/>
  <path d="M281 480L317 281Q345 263 373 282L435 480Z" fill="${dress}"/><path d="M321 278Q347 306 375 278" fill="none" stroke="#dbc8b4" stroke-width="4"/>
  <ellipse cx="346" cy="239" rx="35" ry="45" fill="#d6ad92"/><path d="M310 242Q291 179 340 183Q391 180 384 255L374 287L366 227Q343 221 333 201L313 247Z" fill="#665041"/>
  <path d="M380 221Q419 275 424 402L376 369L379 258" fill="#fffaf0" opacity=".4"/>
  <path d="M278 335Q302 318 324 337" fill="none" stroke="#d6ad92" stroke-width="18" stroke-linecap="round"/>
  <g transform="translate(340 340)"><path d="M0 0L12 48L23 0" fill="none" stroke="#80947d" stroke-width="5"/><g fill="${i % 2 ? '#c9878f' : '#f7efe0'}"><circle r="17"/><circle cx="24" cy="3" r="16"/><circle cx="12" cy="-15" r="14"/><circle cx="13" cy="14" r="13"/></g></g>
  </g><g fill="#fdf8ed" opacity=".9"><circle cx="158" cy="105" r="3"/><circle cx="219" cy="83" r="3"/><circle cx="286" cy="72" r="3"/><circle cx="357" cy="80" r="3"/><circle cx="425" cy="105" r="3"/></g>
  </svg>`;
  await fs.writeFile(new URL(`../web/samples/memory-${i + 1}.svg`, import.meta.url), svg);
}
