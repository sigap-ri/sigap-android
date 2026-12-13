#!/usr/bin/env node
// Menghasilkan style MapLibre SIGAP RI (gaya Apple Maps 3D) dari style "positron" OpenFreeMap + token warna `map-*`.
//   node tools/map-style/gen-styles.mjs
// Masukan : tools/map-style/source/positron.json (unduh: https://tiles.openfreemap.org/styles/positron)
//           design/tokens/colors.css (blok :root dan [data-theme="dark"])
// Keluaran: android/app/src/main/assets/map/style-{terang,gelap,offline,offline-gelap}.json
// Varian offline meniru prototipe (map-view.jsx `MapCanvas muted`): CSS `grayscale(.8) opacity(.7)` di atas `--map-land`.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..', '..');
const SOURCE = path.join(ROOT, 'tools/map-style/source/positron.json');
const CSS = path.join(ROOT, 'design/tokens/colors.css');
const OUT = path.join(ROOT, 'android/app/src/main/assets/map');

function tokens(block) {
  const out = {};
  for (const m of block.matchAll(/--(map-[a-z-]+)\s*:\s*(#[0-9A-Fa-f]{6})/g)) out[m[1]] = m[2].toUpperCase();
  return out;
}
const css = fs.readFileSync(CSS, 'utf8');
const darkStart = css.indexOf('[data-theme="dark"]');
const light = tokens(css.slice(0, darkStart));
const dark = { ...light, ...tokens(css.slice(darkStart)) };
const REQUIRED = [
  'map-land', 'map-block', 'map-park', 'map-water', 'map-road', 'map-road-casing', 'map-label', 'map-building', 'map-building-top',
  'map-building-side', 'map-waterway', 'map-water-label', 'map-road-major-casing', 'map-motorway-casing', 'map-rail',
  'map-label-strong', 'map-school', 'map-hospital',
];
for (const t of REQUIRED) if (!light[t] || !dark[t]) throw new Error('token hilang: ' + t);

// Peran setiap layer positron → token. Layer yang tidak tercantum dibuang (mis. raster relief, label negara).
const FILL = {
  background: 'map-land', landcover_ice_shelf: 'map-land', landcover_glacier: 'map-land',
  park: 'map-park', landcover_wood: 'map-park', water: 'map-water',
  landuse_residential: 'map-block', building: 'map-building',
  'aeroway-area': 'map-block', road_area_pier: 'map-land',
};
const LINE = {
  waterway: 'map-waterway',
  tunnel_motorway_casing: 'map-motorway-casing', highway_major_casing: 'map-road-major-casing', highway_motorway_casing: 'map-motorway-casing',
  highway_motorway_bridge_casing: 'map-motorway-casing', 'aeroway-runway-casing': 'map-road-major-casing',
  highway_major_subtle: 'map-road-major-casing', highway_motorway_subtle: 'map-motorway-casing',
  railway_transit: 'map-rail', railway_service: 'map-rail', railway: 'map-rail',
  tunnel_motorway_inner: 'map-road', 'aeroway-taxiway': 'map-road', 'aeroway-runway': 'map-road', road_pier: 'map-land',
  highway_path: 'map-road-casing', highway_minor: 'map-road', highway_major_inner: 'map-road', highway_motorway_inner: 'map-road',
  highway_motorway_bridge_inner: 'map-road',
  boundary_3: 'map-label', boundary_2: 'map-label', boundary_disputed: 'map-label',
};
const SYMBOL = new Set([
  'waterway_line_label', 'water_name_point_label', 'water_name_line_label', 'highway-name-path', 'highway-name-minor',
  'highway-name-major', 'highway-shield-non-us', 'airport', 'label_other', 'label_village', 'label_town', 'label_city',
  'label_city_capital',
]);
// Hierarki lebar (gaya Apple Maps): jalan kecil tipis, jalan besar dua kali, tol paling tebal; kali/sungai tebal —
// jaringan air penting untuk kejadian banjir.
const exp = (base, ...stops) => ['interpolate', ['exponential', base], ['zoom'], ...stops];
const WIDTH = {
  highway_minor: exp(1.5, 13, 1.2, 15, 4, 16, 7.5, 18, 18),
  highway_path: exp(1.5, 15, 0.6, 18, 2),
  highway_major_casing: exp(1.5, 11, 1.5, 14, 4, 16, 11, 18, 26),
  highway_major_inner: exp(1.5, 11, 0.8, 14, 2.8, 16, 9, 18, 22),
  highway_motorway_casing: exp(1.5, 8, 1.5, 14, 6, 16, 14, 18, 32),
  highway_motorway_inner: exp(1.5, 8, 0.8, 14, 4, 16, 11, 18, 27),
  highway_motorway_bridge_casing: exp(1.5, 8, 1.5, 14, 6, 16, 14, 18, 32),
  highway_motorway_bridge_inner: exp(1.5, 8, 0.8, 14, 4, 16, 11, 18, 27),
  waterway: exp(1.4, 11, 1.2, 14, 3, 16, 6.5, 18, 14),
};
// Rona tata guna lahan yang berguna saat bencana (sekolah, rumah sakit), sangat lembut agar tidak bersaing dengan pin.
const LANDUSE = [['school', 'map-school'], ['university', 'map-school'], ['hospital', 'map-hospital']];
/** Zoom mulai bangunan timbul (3D); di bawahnya bangunan datar (zoom awal Beranda 15,4 tetap bersih tanpa dinding). */
const EXTRUDE_MINZOOM = 16;

const hex = (c) => c.toUpperCase();
const rgb = (h) => [1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16));
const toHex = (a) => '#' + a.map((v) => Math.round(Math.min(255, Math.max(0, v))).toString(16).padStart(2, '0')).join('').toUpperCase();
/** CSS filter grayscale(amount) (Filter Effects §grayscale), lalu opacity di atas latar. */
function muted(color, land, amount = 0.8, opacity = 0.7) {
  const [r, g, b] = rgb(color);
  const k = 1 - amount;
  const r2 = (0.2126 + 0.7874 * k) * r + (0.7152 - 0.7152 * k) * g + (0.0722 - 0.0722 * k) * b;
  const g2 = (0.2126 - 0.2126 * k) * r + (0.7152 + 0.2848 * k) * g + (0.0722 - 0.0722 * k) * b;
  const b2 = (0.2126 - 0.2126 * k) * r + (0.7152 - 0.7152 * k) * g + (0.0722 + 0.9278 * k) * b;
  const [lr, lg, lb] = rgb(land);
  return toHex([opacity * r2 + (1 - opacity) * lr, opacity * g2 + (1 - opacity) * lg, opacity * b2 + (1 - opacity) * lb]);
}

function build(palette, name) {
  const src = JSON.parse(fs.readFileSync(SOURCE, 'utf8'));
  const color = (t) => palette[t];
  const layers = [];
  for (const l of src.layers) {
    const paint = { ...(l.paint || {}) };
    if (l.type === 'background' || l.type === 'fill') {
      const t = FILL[l.id];
      if (!t) continue;
      paint[l.type === 'background' ? 'background-color' : 'fill-color'] = color(t);
      delete paint['fill-opacity'];
      // Bangunan tanpa garis tepi: kepadatan Jakarta tetap tenang di bawah pin.
      if (paint['fill-outline-color'] || l.id === 'building') paint['fill-outline-color'] = color(t);
      layers.push(l.id === 'building' ? { ...l, maxzoom: EXTRUDE_MINZOOM, paint } : { ...l, paint });
      if (l.id === 'landuse_residential') {
        for (const [cls, tok] of LANDUSE) {
          layers.push({ id: `landuse_${cls}`, type: 'fill', source: 'openmaptiles', 'source-layer': 'landuse', filter: ['==', ['get', 'class'], cls], paint: { 'fill-color': color(tok) } });
        }
      }
      if (l.id === 'building') {
        layers.push({
          id: 'building_3d', type: 'fill-extrusion', source: 'openmaptiles', 'source-layer': 'building', minzoom: EXTRUDE_MINZOOM,
          paint: {
            'fill-extrusion-color': ['interpolate', ['linear'], ['coalesce', ['get', 'render_height'], 6], 0, color('map-building-top'), 40, color('map-building-side')],
            'fill-extrusion-height': ['interpolate', ['linear'], ['zoom'], EXTRUDE_MINZOOM, 0, EXTRUDE_MINZOOM + 0.6, ['coalesce', ['get', 'render_height'], 6]],
            'fill-extrusion-base': ['coalesce', ['get', 'render_min_height'], 0],
            'fill-extrusion-opacity': 0.92,
          },
        });
      }
    } else if (l.type === 'line') {
      const t = LINE[l.id];
      if (!t) continue;
      paint['line-color'] = color(t);
      delete paint['line-opacity'];
      if (WIDTH[l.id]) paint['line-width'] = WIDTH[l.id];
      layers.push({ ...l, paint });
    } else if (l.type === 'symbol') {
      if (!SYMBOL.has(l.id)) continue;
      const water = l.id.startsWith('water');
      if ('text-color' in paint || l.layout?.['text-field']) paint['text-color'] = color(water ? 'map-water-label' : l.id.startsWith('label_') ? 'map-label-strong' : 'map-label');
      paint['text-halo-color'] = color('map-land');
      paint['text-halo-width'] = 1.4;
      paint['text-halo-blur'] = 0.2;
      layers.push({ ...l, paint });
    }
  }
  const style = {
    version: 8,
    name: `SIGAP RI · ${name}`,
    metadata: { 'sigap:source': 'OpenFreeMap positron, warna dari design/tokens/colors.css (map-*), gaya Apple Maps 3D', 'sigap:generator': 'tools/map-style/gen-styles.mjs' },
    sources: { openmaptiles: src.sources.openmaptiles },
    sprite: src.sprite,
    glyphs: src.glyphs,
    light: { anchor: 'viewport', color: '#FFFFFF', intensity: 0.35, position: [1.2, 210, 40] },
    layers,
  };
  return JSON.stringify(style);
}

const mutedPalette = (p) => Object.fromEntries(Object.entries(p).map(([k, v]) => [k, muted(v, p['map-land'])]));
fs.mkdirSync(OUT, { recursive: true });
const outputs = {
  'style-terang.json': build(light, 'terang'),
  'style-gelap.json': build(dark, 'gelap'),
  'style-offline.json': build(mutedPalette(light), 'offline'),
  'style-offline-gelap.json': build(mutedPalette(dark), 'offline gelap'),
};
for (const [file, json] of Object.entries(outputs)) fs.writeFileSync(path.join(OUT, file), json);
console.log('OK:', Object.keys(outputs).join(', '), '·', JSON.parse(outputs['style-terang.json']).layers.length, 'layer');
console.log('offline terang map-land', mutedPalette(light)['map-land'], 'map-road', mutedPalette(light)['map-road']);
