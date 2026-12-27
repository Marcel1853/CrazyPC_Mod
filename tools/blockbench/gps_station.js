// Zeichnet die sieben Blöcke der GPS-Bodenstation und eine fertige Station (Blockbench, Format „free“).
if (Project.name !== 'gps_station_gross') return 'falsches Projekt ' + Project.name;
Texture.all.slice().forEach(t => t.remove(true)); Outliner.root.slice().forEach(n => n.remove(false));
Project.texture_width = 16; Project.texture_height = 16;
let sd = 7; const rnd = () => (sd = (sd * 16807) % 2147483647) / 2147483647;
const T = {};
function tex(n, draw, size = 32) {
  const c = document.createElement('canvas'); c.width = c.height = size; const g = c.getContext('2d');
  const r = (x, y, w, h, col) => { g.fillStyle = col; g.fillRect(x, y, w, h); };
  draw(r, g, size); const t = new Texture({name: 'gps_' + n + '.png'}).fromDataURL(c.toDataURL()).add(false);
  t.uv_width = 16; t.uv_height = 16; T[n] = t;
}
const noise = (r, s, cols) => { for (let y = 0; y < s; y++) for (let x = 0; x < s; x++) r(x, y, 1, 1, cols[Math.floor(rnd() * cols.length)]); };
const bevel = (r, x, y, w, h, hi, lo) => { r(x, y, w, 1, hi); r(x, y, 1, h, hi); r(x, y + h - 1, w, 1, lo); r(x + w - 1, y, 1, h, lo); };
const DK = ['#232834', '#252a36', '#212631'], ST = ['#8d95a3', '#929aa8', '#8a92a0'], CY = '#39d5f2', CYD = '#137a94';
tex('case', r => { noise(r, 32, DK); bevel(r, 0, 0, 32, 32, '#3d4556', '#12151c'); bevel(r, 3, 3, 26, 26, '#171b23', '#343b4a'); [[5,5],[26,5],[5,26],[26,26]].forEach(p => { r(p[0]-1, p[1]-1, 2, 2, '#6d7687'); r(p[0], p[1], 1, 1, '#0f1218'); }); });
tex('dark', r => { noise(r, 32, ['#171b23', '#191d26', '#151920']); });
tex('steel', r => { noise(r, 32, ST); for (let y = 0; y < 32; y += 8) r(0, y, 32, 1, '#a4acb9'); r(0, 0, 1, 32, '#b3bbc7'); r(31, 0, 1, 32, '#666e7c'); });
tex('concrete', r => { noise(r, 32, ['#7b7f86', '#80848b', '#777b82', '#858990', '#7d8188']); for (let i = 0; i < 14; i++) r(Math.floor(rnd()*31), Math.floor(rnd()*31), 1, 1, '#666a71'); bevel(r, 0, 0, 32, 32, '#94989f', '#5d6168'); r(0, 15, 32, 1, '#6d7178'); r(0, 16, 32, 1, '#898d94'); });
tex('concrete_top', r => { noise(r, 32, ['#7f838a', '#84888f', '#7b7f86', '#888c93']); bevel(r, 0, 0, 32, 32, '#969aa1', '#61656c');
  [[2,2],[24,2],[2,24],[24,24]].forEach(p => { r(p[0], p[1], 6, 6, '#8d95a3'); bevel(r, p[0], p[1], 6, 6, '#b3bbc7', '#5b6371'); r(p[0]+2, p[1]+2, 2, 2, '#3b4250'); });
  for (let i = 10; i < 22; i++) { r(i, 3, 1, 1, i % 4 < 2 ? '#e8b22c' : '#2a2d33'); r(i, 4, 1, 1, i % 4 < 2 ? '#c99516' : '#2a2d33'); r(i, 27, 1, 1, i % 4 < 2 ? '#e8b22c' : '#2a2d33'); r(i, 28, 1, 1, i % 4 < 2 ? '#c99516' : '#2a2d33'); } });
tex('copper', r => { noise(r, 32, ['#c8703c', '#cf7640', '#c06a38']); r(0, 0, 2, 32, '#efa06a'); r(29, 0, 3, 32, '#8d4522'); });
tex('ceramic', r => { for (let y = 0; y < 32; y++) r(0, y, 32, 1, y % 4 === 0 ? '#f2efe6' : y % 4 === 3 ? '#9d998d' : '#d5d1c4'); });
tex('fins', r => { for (let y = 0; y < 32; y++) r(0, y, 32, 1, ['#aab2bf', '#7d8594', '#2a303c', '#1a1e27'][y % 4]); });
tex('glow', r => { noise(r, 32, [CY, '#4fdcf5', '#2fcbe9']); r(14, 0, 4, 32, '#c9f8ff'); });
tex('dish', (r, g, s) => { for (let y = 0; y < s; y++) for (let x = 0; x < s; x++) { const dx = x - s/2 + .5, dy = y - s/2 + .5, d = Math.hypot(dx, dy) / (s/2), a = Math.atan2(dy, dx);
    let v = 226 - 34 * Math.max(0, 1 - d) - 14 * (dy / (s/2)) + rnd() * 4; const seg = Math.abs(((a / (Math.PI / 6)) % 1 + 1) % 1 - .5) * (Math.PI / 6) * d * s/2;
    if (d > .2 && Math.abs(Math.PI/12 * d * s/2 - seg) < .6) v -= 34; if (Math.abs(d - .55) < .012) v -= 34; if (d > .955) v -= 60;
    r(x, y, 1, 1, `rgb(${v-4|0},${v|0},${Math.min(255, v+6)|0})`); } }, 64);
tex('dish_back', r => { noise(r, 32, ['#a7aeba', '#abb2be', '#a2a9b5']); for (let i = 0; i < 32; i += 8) { r(i, 0, 1, 32, '#7b8391'); r(i+1, 0, 1, 32, '#c0c7d1'); r(0, i, 32, 1, '#7b8391'); } });
tex('dish_side', r => { noise(r, 32, ['#cdd3dc', '#d1d7df', '#cad0d9']); });
tex('clock', (r, g) => { noise(r, 32, DK); bevel(r, 0, 0, 32, 32, '#3d4556', '#12151c');
  r(3, 3, 26, 9, '#05080c'); bevel(r, 3, 3, 26, 9, '#0c0f14', '#4a5264');
  const seg = {1: 0b0010010, 2: 0b1011101, 9: 0b1111011, 6: 0b1101111, 3: 0b1011011, 7: 0b1010010}, dg = (n, x) => { const b = seg[n], c = CY; if (b & 64) r(x, 5, 3, 1, c); if (b & 32) r(x, 5, 1, 3, c); if (b & 16) r(x+2, 5, 1, 3, c); if (b & 8) r(x, 7, 3, 1, c); if (b & 4) r(x, 7, 1, 3, c); if (b & 2) r(x+2, 7, 1, 3, c); if (b & 1) r(x, 9, 3, 1, c); };
  [9, 1, 9, 2, 6, 3].forEach((n, i) => dg(n, 4 + i * 4)); r(7, 9, 1, 1, '#c9f8ff');
  r(8, 14, 16, 14, '#04070a'); bevel(r, 7, 13, 18, 16, '#0c0f14', '#4a5264');
  r(3, 15, 2, 2, '#5df08b'); r(3, 19, 2, 2, CY); r(3, 23, 2, 2, '#e8b22c'); r(27, 15, 2, 12, '#12151c'); r(27, 21, 2, 6, CYD); });
tex('amp', r => { noise(r, 32, DK); bevel(r, 0, 0, 32, 32, '#3d4556', '#12151c'); r(4, 4, 24, 8, '#05080c'); bevel(r, 4, 4, 24, 8, '#0c0f14', '#4a5264');
  for (let x = 5; x < 27; x++) { const y = 7.5 + 2.4 * Math.sin(x * .9); r(x, Math.round(y), 1, 1, CY); } for (let i = 0; i < 7; i++) { r(5 + i * 3, 16, 2, 11, '#12151c'); const h = [4, 6, 9, 10, 8, 5, 3][i]; r(5 + i * 3, 27 - h, 2, h, h > 8 ? '#e8b22c' : CYD); r(5 + i * 3, 27 - h, 2, 1, CY); } });
tex('screen', r => { r(0, 0, 32, 32, '#04090d'); for (let i = 0; i < 32; i += 4) { r(i, 0, 1, 32, '#0b2029'); r(0, i, 32, 1, '#0b2029'); }
  for (let y = 0; y < 32; y++) for (let x = 0; x < 32; x++) { const dx = x - 12.5, dy = y - 16.5, d = Math.hypot(dx, dy); if (d < 9) r(x, y, 1, 1, Math.sin(x * .8 + 1) + Math.cos(y * .7 + x * .3) > .35 ? '#2aa866' : '#125a7d'); else if (d < 9.8) r(x, y, 1, 1, CY); }
  [[25, 5], [28, 17], [22, 28], [3, 3]].forEach(p => { r(p[0]-1, p[1], 3, 1, '#e8f6fa'); r(p[0], p[1], 1, 1, '#e8b22c'); }); r(12, 12, 1, 9, '#ff5a4a'); r(8, 16, 9, 1, '#ff5a4a'); r(12, 16, 1, 1, '#ffffff'); bevel(r, 0, 0, 32, 32, '#0c0f14', '#4a5264'); });
tex('keys', r => { r(0, 0, 32, 32, '#12151c'); for (let y = 1; y < 30; y += 4) for (let x = 1; x < 30; x += 4) { r(x, y, 3, 3, '#3a4252'); r(x, y, 3, 1, '#59627a'); } r(25, 1, 3, 3, '#e04a3c'); r(29, 1, 3, 3, '#e8b22c'); r(1, 25, 15, 3, CYD); });

const FA = ['north', 'south', 'east', 'west', 'up', 'down'];
function cube(p, off, name, a, b, t, o = {}) {
  const v = q => [q[0] + off[0], q[1] + off[1], q[2] + off[2]];
  const c = new Cube({name, from: v(a), to: v(b), origin: v(o.at || [8, 8, 8]), rotation: o.rot || [0, 0, 0], box_uv: false, autouv: 0}).addTo(p).init();
  for (const f of FA) {
    let u = {north: [16-b[0], 16-b[1], 16-a[0], 16-a[1]], south: [a[0], 16-b[1], b[0], 16-a[1]], east: [16-b[2], 16-b[1], 16-a[2], 16-a[1]], west: [a[2], 16-b[1], b[2], 16-a[1]], up: [a[0], a[2], b[0], b[2]], down: [a[0], 16-b[2], b[0], 16-a[2]]}[f];
    if (u.some(n => n < 0 || n > 16)) u = [0, 0, Math.min(16, u[2]-u[0]), Math.min(16, u[3]-u[1])];
    if (o.full && o.full.includes(f)) u = [0, 0, 16, 16]; if (o.uv && o.uv[f]) u = o.uv[f];
    c.faces[f].extend({uv: u, texture: T[(o.f && o.f[f]) || t].uuid});
  } return c;
}
const B = {};
B.fundament = c => c('beton', [0,0,0], [16,16,16], 'concrete', {f: {up: 'concrete_top', down: 'concrete'}});
B.atomuhr = c => { c('sockel', [0,0,0], [16,2,16], 'case'); c('kern', [1,2,1], [15,14,15], 'case', {f: {north: 'clock'}, full: ['north']}); c('deckel', [0,14,0], [16,16,16], 'case');
  [[0,0],[14,0],[0,14],[14,14]].forEach((q, i) => c('ecke' + i, [q[0],2,q[1]], [q[0]+2,14,q[1]+2], 'steel'));
  c('kammer', [5.5,2.5,0.4], [10.5,8.6,1], 'dark'); c('caesium', [7,3,0.2], [9,8.2,0.9], 'glow'); c('ring1', [5.2,3.6,0.1], [10.8,4.4,1], 'copper'); c('ring2', [5.2,6.6,0.1], [10.8,7.4,1], 'copper');
  [3,6,9,12].forEach((y, i) => { c('rippe_l' + i, [0.3,y-0.6,3], [1,y+0.6,13], 'steel'); c('rippe_r' + i, [15,y-0.6,3], [15.7,y+0.6,13], 'steel'); }); };
B.verstaerker = c => { c('sockel', [1,0,1], [15,2,15], 'case'); c('kern', [3,2,3], [13,14,13], 'fins'); c('deckel', [1,14,1], [15,16,15], 'case'); c('front', [2,2.5,1.4], [14,13.5,3], 'case', {f: {north: 'amp'}, full: ['north']});
  [4,7,10].forEach((y, i) => c('scheibe' + i, [2,y,3.2], [14,y+1.4,14], 'steel')); [[1.6,12.4],[12.4,12.4]].forEach((q, i) => c('rohr' + i, [q[0],2,q[1]], [q[0]+2,14,q[1]+2], 'copper')); };
B.mast = c => { [[2,2],[12,2],[2,12],[12,12]].forEach((q, i) => c('pfosten' + i, [q[0],0,q[1]], [q[0]+2,16,q[1]+2], 'steel'));
  [0,8].forEach(y => { [[4,2.5],[4,12.5]].forEach((q, i) => c('quer_x' + y + i, [q[0],y,q[1]], [12,y+1,q[1]+1], 'steel')); [2.5,12.5].forEach((x, i) => c('quer_z' + y + i, [x,y,4], [x+1,y+1,12], 'steel'));
    [2.7,12.7].forEach((k, i) => { const s = y ? 45 : -45, l = 5.3, m = y + 4.5; c('strebe_x' + y + i, [8-l,m-.35,k], [8+l,m+.35,k+.6], 'steel', {at: [8,m,k+.3], rot: [0,0,i ? -s : s]}); c('strebe_z' + y + i, [k,m-.35,8-l], [k+.6,m+.35,8+l], 'steel', {at: [k+.3,m,8], rot: [i ? -s : s,0,0]}); }); });
  c('leitung', [7,0,7], [9,16,9], 'dark'); [4,12].forEach(y => c('schelle' + y, [6.6,y-.5,6.6], [9.4,y+.5,9.4], 'glow')); };
B.stromschiene = c => { c('traeger', [2,0,0], [14,16,2], 'case', {f: {east: 'dark', west: 'dark'}}); [3.2,7,10.8].forEach((x, i) => { c('schiene' + i, [x,0,4.6], [x+2,16,5.8], 'copper'); [3,11].forEach(y => c('isolator' + i + y, [x-.2,y,2], [x+2.2,y+2,4.6], 'ceramic')); });
  [6.6,14.6].forEach((y, i) => c('halter' + i, [2.4,y-.6,5.8], [13.6,y+.6,6.4], 'dark')); };
B.steuerpult = c => { c('fuss', [1,0,3], [15,1.5,15], 'case'); c('saeule', [3,1.5,6], [13,9,14], 'case', {f: {north: 'fins'}}); c('kabel', [6,1.5,14], [10,8,15], 'dark');
  c('tisch', [0.5,8.5,1.5], [15.5,10.5,10], 'case'); c('tasten', [2,10.5,2.5], [14,10.9,7], 'keys', {uv: {up: [0,0,12,4.5]}});
  const R = {at: [8,10.5,10], rot: [22.5,0,0]}; c('schirm', [0.5,10,9.5], [15.5,21.5,11.5], 'case', {...R}); c('bild', [1.5,11,9.3], [14.5,20.7,9.6], 'dark', {...R, f: {north: 'screen'}, full: ['north']});
  c('lampe', [13.2,21.5,10], [14.4,22.5,11], 'glow', R); };
B.drehkopf = c => { c('platte', [-14,0,-14], [30,2,30], 'case', {full: FA}); c('kranz', [-6,2,-6], [22,4,22], 'steel', {full: FA}); c('turm', [0,4,0], [16,12,16], 'case'); c('band', [-.3,7,-.3], [16.3,8.5,16.3], 'glow');
  [-5,17].forEach((x, i) => { c('gabel' + i, [x,4,2], [x+4,24,14], 'steel', {full: FA}); c('lager' + i, [x-.6,18,5], [x+4.6,24.6,11], 'copper'); }); c('achse', [-1,20,6.5], [17,23,9.5], 'steel', {full: FA}); c('motor', [3,4,16], [13,11,24], 'fins', {full: FA}); };
B.segment = c => { c('blech', [0,5,0], [16,7,16], 'dish_side', {f: {down: 'dish_back'}}); [0,14].forEach((k, i) => { c('rahmen_x' + i, [0,3,k], [16,5,k+2], 'steel'); c('rahmen_z' + i, [k,3,2], [k+2,5,14], 'steel'); }); c('kreuz_x', [2,3.4,7.2], [14,5,8.8], 'copper'); c('kreuz_z', [7.2,3.4,2], [8.8,5,14], 'copper'); };
function dish(p, off) { const c = (...a) => cube(p, off, ...a), R = {at: [8,21.5,8], rot: [-22.5,0,0]}, n = 28, q = 4, L = 12, lv = {};
  c('nabe', [0,20,0], [16,31,16], 'dish_back', R); c('nabe_ring', [-4,26,-4], [20,29,20], 'steel', {...R, full: FA});
  for (let i = 0; i < n; i++) for (let j = 0; j < n; j++) { const d = Math.hypot(i - 13.5, j - 13.5) / 14; if (d <= 1) lv[i + ',' + j] = Math.min(L - 1, Math.floor(d * d * L)); }
  let k = 0; for (let j = 0; j < n; j++) for (let i = 0; i < n; i++) { const l = lv[i + ',' + j]; if (l === undefined) continue; let w = 1, h = 1; while (lv[(i + w) + ',' + j] === l) w++;
    const row = y => { for (let x = i; x < i + w; x++) if (lv[x + ',' + y] !== l) return false; return true; }; while (row(j + h)) h++;
    for (let y = j; y < j + h; y++) for (let x = i; x < i + w; x++) delete lv[x + ',' + y];
    const x0 = i * q - 48, z0 = j * q - 48, u = [i, j, i + w, j + h].map(v => v * 16 / n);
    c('schale' + k++, [x0, 27 + l * 2, z0], [x0 + w * q, 32 + l * 2, z0 + h * q], 'dish_side', {...R, f: {up: 'dish', down: 'dish_back'}, uv: {up: u}, full: ['down']}); }
  c('horn', [4,30,4], [12,42,12], 'steel', R); c('horn_ring', [3.5,38,3.5], [12.5,39.5,12.5], 'glow', R); c('horn_spitze', [5.5,42,5.5], [10.5,47,10.5], 'copper', R);
  [[-34,'l'],[48,'r']].forEach(e => c('strebe_' + e[1], [e[0],43,7], [e[0]+2,82,9], 'steel', {...R, full: FA})); c('strebe_quer', [-34,80,7], [50,82,9], 'steel', {...R, full: FA});
  [-34,48].forEach((z, i) => c('strebe_v' + i, [7,43,z], [9,82,z+2], 'steel', {...R, full: FA})); c('strebe_laengs', [7,80.1,-34], [9,81.9,50], 'steel', {...R, full: FA});
  c('empfaenger', [0,76,0], [16,83,16], 'case', R); c('empfaenger_licht', [3,75,3], [13,76,13], 'glow', R); }
function put(kind, bx, by, bz, parent, axis) { const g = new Group({name: parent ? kind : kind + '_block', origin: [bx * 16 + 8, by * 16, bz * 16 + 8]}).init(); if (parent) g.addTo(parent); const off = [bx * 16, by * 16, bz * 16];
  const sw = v => axis === 'x' ? [v[1], v[0], v[2]] : axis === 'z' ? [v[0], v[2], v[1]] : v;
  B[kind]((n, a, b, t, o = {}) => { const e = {...o}; if (axis) { e.at = sw(o.at || [8,8,8]); e.rot = sw(o.rot || [0,0,0]).map(v => -v); } return cube(g, off, n, sw(a), sw(b), t, e); }); return g; }
const BET = ['#7f838a', '#82868d', '#7c8087', '#858990'];
function speck(r) { noise(r, 32, BET); for (let i = 0; i < 9; i++) r(Math.floor(rnd()*31), Math.floor(rnd()*31), 1 + Math.floor(rnd()*2), 1, '#6f737a'); }
function topTex(m) { const n = 'fund_oben_' + m; if (T[n]) return n; tex(n, r => { speck(r);
  const N = m & 1, E = m & 2, Z = m & 4, W = m & 8, p = (x, y, d, t) => r(x, y, 1, 1, d === 0 ? '#a4acb9' : d === 1 ? '#666e7c' : d === 6 ? '#5d6168' : (((t % 8) + 8) % 8) < 4 ? '#e8b22c' : '#2a2d33');
  for (let y = 0; y < 32; y++) for (let x = 0; x < 32; x++) { const d = Math.min(N ? y : 99, E ? 31 - x : 99, Z ? 31 - y : 99, W ? x : 99); if (d < 7) p(x, y, d, x + y); }
  const plate = (x, y) => { r(x, y, 10, 10, '#8d95a3'); bevel(r, x, y, 10, 10, '#b3bbc7', '#5b6371'); [[2,2],[6,2],[2,6],[6,6]].forEach(q => { r(x+q[0], y+q[1], 2, 2, '#3b4250'); r(x+q[0], y+q[1], 1, 1, '#c6cdd7'); }); };
  if (N && W) plate(0, 0); if (N && E) plate(22, 0); if (Z && W) plate(0, 22); if (Z && E) plate(22, 22); }); return n; }
function sideTex(l, e) { const n = 'fund_seite_' + (l ? 1 : 0) + (e ? 1 : 0); if (T[n]) return n; tex(n, r => { speck(r); r(0, 0, 32, 1, '#b3bbc7'); r(0, 1, 32, 3, '#8d95a3'); r(0, 4, 32, 1, '#5b6371'); r(0, 29, 32, 3, '#6a6e75');
  [6, 22].forEach(x => { r(x, 14, 3, 3, '#5d6168'); r(x + 1, 15, 2, 2, '#4a4e55'); }); if (l) { r(0, 0, 3, 32, '#8d95a3'); r(0, 0, 1, 32, '#b3bbc7'); r(3, 4, 1, 28, '#5b6371'); } if (e) { r(29, 0, 3, 32, '#8d95a3'); r(31, 0, 1, 32, '#666e7c'); r(28, 4, 1, 28, '#5b6371'); } }); return n; }
function floor(x, z, has, parent) { const N = !has(x, z-1), E = !has(x+1, z), Z = !has(x, z+1), W = !has(x-1, z), g = new Group({name: 'fundament', origin: [x*16+8, 0, z*16+8]}).init(); g.addTo(parent);
  cube(g, [x*16, 0, z*16], 'beton', [0,0,0], [16,16,16], 'concrete', {f: {up: topTex(N*1 | E*2 | Z*4 | W*8), north: sideTex(E, W), south: sideTex(W, E), east: sideTex(Z, N), west: sideTex(N, Z)}}); }
B.fundament = c => c('beton', [0,0,0], [16,16,16], 'concrete', {f: {up: topTex(15), north: sideTex(1, 1), south: sideTex(1, 1), east: sideTex(1, 1), west: sideTex(1, 1)}});
tex('anschluss', r => { speck(r); r(0, 0, 32, 3, '#8d95a3'); r(0, 0, 32, 1, '#b3bbc7'); r(0, 29, 32, 3, '#8d95a3'); r(0, 31, 32, 1, '#5b6371'); r(0, 0, 3, 32, '#8d95a3'); r(0, 0, 1, 32, '#b3bbc7'); r(29, 0, 3, 32, '#8d95a3'); r(31, 0, 1, 32, '#5b6371');
  r(3, 3, 26, 1, '#5b6371'); r(3, 28, 26, 1, '#a4a8af'); r(3, 3, 1, 26, '#5b6371'); r(28, 3, 1, 26, '#a4a8af');
  for (let y = 4; y < 28; y++) for (let x = 4; x < 28; x++) { const d = Math.min(x + y, 62 - x - y, x + 31 - y, 31 - x + y); if (d < 15) r(x, y, 1, 1, (((x + (((x < 16) === (y < 16)) ? -y : y)) % 6 + 6) % 6) < 3 ? '#e8b22c' : '#2a2d33'); }
  [[1,1],[30,1],[1,30],[30,30]].forEach(q => r(q[0], q[1], 1, 1, '#3b4250')); });
tex('buchse', r => { r(0, 0, 32, 32, '#12151c'); noise(r, 32, ['#171b23', '#191d26', '#151920']); r(0, 0, 16, 32, '#2a1a12'); r(16, 0, 16, 32, '#0b2029'); r(15, 0, 2, 32, '#05070a');
  [3, 9].forEach(x => { r(x, 5, 4, 22, '#c8703c'); r(x, 5, 1, 22, '#efa06a'); r(x + 3, 5, 1, 22, '#8d4522'); }); for (let y = 5; y < 27; y += 4) { r(19, y, 4, 2, CY); r(25, y, 4, 2, CYD); r(19, y, 1, 2, '#c9f8ff'); } });
const KASTEN = c => { c('block', [0.5,0.5,0.5], [15.5,15.5,15.5], 'anschluss', {full: FA});
  for (const x of [0, 14.5]) for (const y of [0, 14.5]) { c('kante_z' + x + y, [x,y,1.5], [x+1.5,y+1.5,14.5], 'steel'); c('kante_x' + x + y, [1.5,x,y], [14.5,x+1.5,y+1.5], 'steel'); c('kante_y' + x + y, [x,1.5,y], [x+1.5,14.5,y+1.5], 'steel'); for (const z of [0, 14.5]) c('ecke' + x + y + z, [x,y,z], [x+1.5,y+1.5,z+1.5], 'case'); }
  const P = {north: (u, v, d) => [16-u, v, d], south: (u, v, d) => [u, v, 16-d], east: (u, v, d) => [16-d, v, 16-u], west: (u, v, d) => [d, v, u], up: (u, v, d) => [u, 16-d, 16-v], down: (u, v, d) => [u, d, v]};
  for (const f of FA) { const q = (n, u, v, w, h, d, t, o) => { const m = P[f](u, v, d), k = P[f](u + w, v + h, 0.6); c(f + '_' + n, m.map((x, i) => Math.min(x, k[i])), m.map((x, i) => Math.max(x, k[i])), t, o); };
    // Ring aus acht Teilen (Achteck), innen die Buchse: links Kupfer für Strom, rechts Kontakte für Daten
    q('oben', 5, 11.5, 6, 1.5, 0, 'case'); q('unten', 5, 3, 6, 1.5, 0, 'case'); q('links', 3, 5, 1.5, 6, 0, 'case'); q('rechts', 11.5, 5, 1.5, 6, 0, 'case');
    q('e1', 3.75, 10.25, 2, 2, 0.1, 'steel'); q('e2', 10.25, 10.25, 2, 2, 0.1, 'steel'); q('e3', 3.75, 3.75, 2, 2, 0.1, 'steel'); q('e4', 10.25, 3.75, 2, 2, 0.1, 'steel');
    q('buchse', 4.5, 4.5, 7, 7, 0.45, 'dark', {f: {[f]: 'buchse'}, full: [f]});
    q('lampe_strom', 5.4, 11.9, 1.6, 0.7, -0.15, 'copper'); q('lampe_daten', 9, 11.9, 1.6, 0.7, -0.15, 'glow'); } };
B.anschluss = KASTEN;
const S = new Group({name: 'station', origin: [8, 0, 8]}).init();
for (let x = -3; x < 4; x++) for (let z = -3; z < 4; z++) { if (x === 1 && z === -3) put('anschluss', x, 0, z, S); else floor(x, z, (a, b) => Math.abs(a) < 4 && Math.abs(b) < 4, S); }
put('atomuhr', 0, 1, 0, S); put('verstaerker', 0, 2, 0, S); put('verstaerker', 0, 3, 0, S); for (let y = 4; y < 11; y++) put('stromschiene', 0, y, 0, S);
for (const x of [-1, 1]) for (const z of [-1, 1]) for (let y = 1; y < 11; y++) put('mast', x, y, z, S);
for (const y of [4, 7, 10]) for (const k of [-1, 1]) { put('mast', 0, y, k, S, 'x'); put('mast', k, y, 0, S, 'z'); }
put('drehkopf', 0, 11, 0, S); const D = new Group({name: 'schuessel', origin: [8, 11 * 16 + 21.5, 8]}).init(); D.addTo(S); dish(D, [0, 176, 0]); put('steuerpult', -2, 1, -3, S);
Object.keys(B).forEach((k, i) => put(k, 7 + i * 2 + (k === 'drehkopf' ? 1 : k === 'segment' || k === 'anschluss' ? 2 : 0), 0, 0));
Canvas.updateAll(); const cnt = {schuessel: D.children.length, gesamt: Cube.all.length}; Group.all.forEach(g => { if (g.name.endsWith('_block')) cnt[g.name] = g.children.length; });
await new Promise(r => setTimeout(r, 600));
Blockbench.writeFile(SystemInfo.home_directory + '/.var/app/net.blockbench.Blockbench/data/crazypc/gps_station_gross.bbmodel', {content: Codecs.project.compile()}, () => { Project.saved = true; });
return cnt;
