#!/usr/bin/env node
// Menghasilkan style MapLibre SIGAP RI dari style "positron" OpenFreeMap + token warna `map-*`.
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
for (const t of ['map-land', 'map-block', 'map-park', 'map-water', 'map-road', 'map-road-casing', 'map-label']) {
  if (!light[t] || !dark[t]) throw new Error('token hilang: ' + t);
}

// Peran setiap layer positron → token. Layer yang tidak tercantum dibuang (mis. raster relief, label negara).
const FILL = {
  background: 'map-land', landcover_ice_shelf: 'map-land', landcover_glacier: 'map-land',
  park: 'map-park', landcover_wood: 'map-park', water: 'map-water',
  landuse_residential: 'map-block', building: 'map-block',
  'aeroway-area': 'map-road', road_area_pier: 'map-land',
};
const LINE = {
  waterway: 'map-water',
  tunnel_motorway_casing: 'map-road-casing', highway_major_casing: 'map-road-casing', highway_motorway_casing: 'map-road-casing',
  highway_motorway_bridge_casing: 'map-road-casing', 'aeroway-runway-casing': 'map-road-casing',
  highway_major_subtle: 'map-road-casing', highway_motorway_subtle: 'map-road-casing',
  railway_transit: 'map-road-casing', railway_service: 'map-road-casing', railway: 'map-road-casing',
  tunnel_motorway_inner: 'map-road', 'aeroway-taxiway': 'map-road', 'aeroway-runway': 'map-road', road_pier: 'map-land',
  highway_path: 'map-road', highway_minor: 'map-road', highway_major_inner: 'map-road', highway_motorway_inner: 'map-road',
  highway_motorway_bridge_inner: 'map-road',
  railway_transit_dashline: 'map-road', railway_service_dashline: 'map-road', railway_dashline: 'map-road',
  boundary_3: 'map-label', boundary_2: 'map-label', boundary_disputed: 'map-label',
};
const SYMBOL = new Set([
  'waterway_line_label', 'water_name_point_label', 'water_name_line_label', 'highway-name-path', 'highway-name-minor',
  'highway-name-major', 'highway-shield-non-us', 'airport', 'label_other', 'label_village', 'label_town', 'label_city',
  'label_city_capital',
]);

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
      if (paint['fill-outline-color']) paint['fill-outline-color'] = color('map-road-casing');
    } else if (l.type === 'line') {
      const t = LINE[l.id];
      if (!t) continue;
      paint['line-color'] = color(t);
    } else if (l.type === 'symbol') {
      if (!SYMBOL.has(l.id)) continue;
      if ('text-color' in paint || l.layout?.['text-field']) paint['text-color'] = color('map-label');
      if ('text-halo-color' in paint) paint['text-halo-color'] = color('map-land');
    } else {
      continue;
    }
    layers.push({ ...l, paint });
  }
  const style = {
    version: 8,
    name: `SIGAP RI · ${name}`,
    metadata: { 'sigap:source': 'OpenFreeMap positron, warna dari design/tokens/colors.css (map-*)', 'sigap:generator': 'tools/map-style/gen-styles.mjs' },
    sources: { openmaptiles: src.sources.openmaptiles },
    sprite: src.sprite,
    glyphs: src.glyphs,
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
