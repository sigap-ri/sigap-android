// Generator token: design/tokens/*.css → Kotlin (modul :designsystem).
// Pemakaian: node tools/tokens/gen-tokens.mjs
// Keluaran (di-commit; build Gradle tidak butuh Node):
//   android/designsystem/src/main/kotlin/id/sigapri/designsystem/theme/generated/SigapTokenTable.kt
//   android/designsystem/src/main/kotlin/id/sigapri/designsystem/theme/generated/SigapColors.kt
// Aturan resolusi var(): dihitung di blok tempat dideklarasikan (lihat catatan di colors.css).
//   - terang: :root diselesaikan terhadap :root.
//   - gelap: token yang dideklarasikan ulang di [data-theme="dark"] diselesaikan terhadap (root ⊕ dark);
//            token yang tidak dideklarasikan ulang mewarisi nilai terang yang sudah dihitung.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..', '..');
const TOKENS = path.join(ROOT, 'design', 'tokens');
const OUT = path.join(ROOT, 'android', 'designsystem', 'src', 'main', 'kotlin', 'id', 'sigapri', 'designsystem', 'theme', 'generated');

function parseBlocks(css) {
  const blocks = {};
  const re = /([^{}]+)\{([^{}]*)\}/g;
  let m;
  while ((m = re.exec(css))) {
    const sel = m[1].replace(/\/\*[\s\S]*?\*\//g, '').trim();
    const body = m[2].replace(/\/\*[\s\S]*?\*\//g, '');
    const decls = blocks[sel] || {};
    for (const part of body.split(';')) {
      const i = part.indexOf(':');
      if (i < 0) continue;
      const k = part.slice(0, i).trim();
      if (k.startsWith('--')) decls[k] = part.slice(i + 1).trim();
    }
    blocks[sel] = decls;
  }
  return blocks;
}

const root = {};
const darkDecl = {};
const fileOf = {};
for (const f of ['colors.css', 'typography.css', 'spacing.css']) {
  const b = parseBlocks(fs.readFileSync(path.join(TOKENS, f), 'utf8'));
  for (const [k, v] of Object.entries(b[':root'] || {})) { root[k] = v; fileOf[k] = f; }
  Object.assign(darkDecl, b['[data-theme="dark"]'] || {});
}

function resolve(value, scope, seen = new Set()) {
  return value.replace(/var\((--[\w-]+)\)/g, (_, name) => {
    if (seen.has(name)) throw new Error('siklus var(): ' + name);
    if (!(name in scope)) throw new Error('var() tak dikenal: ' + name);
    return resolve(scope[name], scope, new Set([...seen, name]));
  });
}
const light = Object.fromEntries(Object.keys(root).map((k) => [k, resolve(root[k], root)]));
const darkScope = { ...root, ...darkDecl };
const dark = Object.fromEntries(Object.keys(root).map((k) => [k, k in darkDecl ? resolve(darkDecl[k], darkScope) : light[k]]));
for (const k of Object.keys(darkDecl)) if (!(k in root)) throw new Error('token gelap tanpa padanan :root: ' + k);

// ---------- klasifikasi ----------
const isColor = (v) => /^#[0-9a-f]{3,8}$/i.test(v) || /^rgba?\(/i.test(v);
const LOGO_ONLY = new Set(['--logo-pin', '--logo-tile', '--logo-tile-ink']);
const colorNames = Object.keys(root).filter((k) => isColor(light[k]));
const kt = (name) => name.replace(/^--/, '').replace(/-([a-z0-9])/g, (_, c) => c.toUpperCase());

function colorExpr(v) {
  let m = v.match(/^#([0-9a-f]{6})$/i);
  if (m) return `Color(0xFF${m[1].toUpperCase()})`;
  m = v.match(/^rgba\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)\s*,\s*([\d.]+)\s*\)$/i);
  if (m) return `Color(red = ${m[1]}, green = ${m[2]}, blue = ${m[3]}, alpha = ${Math.round(parseFloat(m[4]) * 255)})`;
  throw new Error('format warna tak didukung: ' + v);
}
const px = (v) => { const m = v.match(/^(-?[\d.]+)px$/); if (!m) throw new Error('bukan px: ' + v); return parseFloat(m[1]); };
const fl = (n) => (Number.isInteger(n) ? `${n}f` : `${n}f`);

// ---------- SigapTokenTable.kt ----------
const L = [];
L.push('// DIHASILKAN oleh tools/tokens/gen-tokens.mjs dari design/tokens/*.css — jangan diedit manual.');
L.push('// Jalankan ulang generator bila CSS berubah; TokenParityTest memeriksa setiap entri terhadap CSS.');
L.push('package id.sigapri.designsystem.theme.generated', '');
L.push('import androidx.compose.ui.graphics.Color', '');
L.push('/** Satu lapis box-shadow CSS: offset-x, offset-y, blur, spread (dp) dan warna. */');
L.push('@Suppress("SameParameterValue") // nilai box-shadow CSS apa adanya (offset-x/spread bisa bukan 0 di token baru)');
L.push('internal data class ShadowLayerToken(val offsetX: Float, val offsetY: Float, val blur: Float, val spread: Float, val color: Color)', '');
L.push('/** Gaya teks `--type-*`: berat, ukuran, dan tinggi baris (sp). */');
L.push('internal data class TypeToken(val weight: Int, val sizeSp: Float, val lineHeightSp: Float)', '');
L.push('internal object SigapTokenTable {');

const colorMap = (theme) => colorNames.map((k) => `        "${k}" to ${colorExpr(theme[k])},`);
L.push('    /** Semua token warna mode terang (blok :root), termasuk token khusus logo. */');
L.push('    val colorsLight: Map<String, Color> = mapOf(', ...colorMap(light), '    )', '');
L.push('    /** Semua token warna mode gelap (blok [data-theme="dark"] + warisan :root). */');
L.push('    val colorsDark: Map<String, Color> = mapOf(', ...colorMap(dark), '    )', '');

const dimNames = Object.keys(root).filter((k) => /^--(space|screen-margin|touch-min|frame|radius)/.test(k));
L.push('    /** Spacing, margin layar, target sentuh, frame, dan radius (dp). */');
L.push('    val dimensionsDp: Map<String, Float> = mapOf(', ...dimNames.map((k) => `        "${k}" to ${fl(px(light[k]))},`), '    )', '');

const numNames = Object.keys(root).filter((k) => /^--(state-|fw-|ls-)/.test(k));
L.push('    /** Angka tanpa satuan: opasitas state layer, berat font, dan jarak huruf (em). */');
L.push('    val numbers: Map<String, Float> = mapOf(', ...numNames.map((k) => `        "${k}" to ${fl(parseFloat(light[k]))},`), '    )', '');

const fsNames = Object.keys(root).filter((k) => /^--(fs|lh)-/.test(k));
L.push('    /** Ukuran font dan tinggi baris (sp; px di CSS). */');
L.push('    val fontMetricsSp: Map<String, Float> = mapOf(', ...fsNames.map((k) => `        "${k}" to ${fl(px(light[k]))},`), '    )', '');

const typeNames = Object.keys(root).filter((k) => k.startsWith('--type-'));
const typeLines = typeNames.map((k) => {
  const m = light[k].match(/^(\d+)\s+([\d.]+)px\/([\d.]+)px\s/);
  if (!m) throw new Error('format --type tak dikenal: ' + light[k]);
  return `        "${k}" to TypeToken(weight = ${m[1]}, sizeSp = ${fl(parseFloat(m[2]))}, lineHeightSp = ${fl(parseFloat(m[3]))}),`;
});
L.push('    /** Gaya teks gabungan `--type-*`. `--type-display` hanya untuk materi cetak, tidak dipakai di aplikasi. */');
L.push('    val typeStyles: Map<String, TypeToken> = mapOf(', ...typeLines, '    )', '');

const elevNames = Object.keys(root).filter((k) => k.startsWith('--elev-'));
const elevLines = elevNames.map((k) => {
  const layers = light[k].split(/,(?![^(]*\))/).map((s) => s.trim()).map((s) => {
    const m = s.match(/^(-?[\d.]+)(?:px)?\s+(-?[\d.]+)(?:px)?\s+(-?[\d.]+)(?:px)?(?:\s+(-?[\d.]+)(?:px)?)?\s+(rgba?\([^)]*\))$/);
    if (!m) throw new Error('format shadow tak dikenal: ' + s);
    return `ShadowLayerToken(offsetX = ${fl(parseFloat(m[1]))}, offsetY = ${fl(parseFloat(m[2]))}, blur = ${fl(parseFloat(m[3]))}, spread = ${fl(parseFloat(m[4] ?? '0'))}, color = ${colorExpr(m[5])})`;
  });
  return `        "${k}" to listOf(${layers.join(', ')}),`;
});
L.push('    /** Elevasi (box-shadow berlapis, netral). Hanya untuk elemen yang melayang di atas peta. */');
L.push('    val shadows: Map<String, List<ShadowLayerToken>> = mapOf(', ...elevLines, '    )', '');

const durNames = Object.keys(root).filter((k) => k.startsWith('--dur-'));
L.push('    /** Durasi motion (ms). */');
L.push('    val durationsMs: Map<String, Int> = mapOf(', ...durNames.map((k) => `        "${k}" to ${parseInt(light[k], 10)},`), '    )', '');

const easeNames = Object.keys(root).filter((k) => k.startsWith('--ease-'));
const easeLines = easeNames.map((k) => {
  const m = light[k].match(/^cubic-bezier\(([^)]+)\)$/);
  const pts = m[1].split(',').map((x) => parseFloat(x.trim()));
  return `        "${k}" to listOf(${pts.map(fl).join(', ')}),`;
});
L.push('    /** Easing cubic-bezier (x1, y1, x2, y2). */');
L.push('    val easings: Map<String, List<Float>> = mapOf(', ...easeLines, '    )', '');

const fontFamily = light['--font-sans'];
L.push(`    /** Keluarga font utama (CSS: ${fontFamily.replace(/\*\//g, '')}). */`);
L.push(`    const val FONT_FAMILY_PRIMARY: String = "${fontFamily.split(',')[0].replace(/'/g, '').trim()}"`);
L.push('}', '');

// ---------- SigapColors.kt ----------
const uiColors = colorNames.filter((k) => !LOGO_ONLY.has(k));
const C = [];
C.push('// DIHASILKAN oleh tools/tokens/gen-tokens.mjs dari design/tokens/colors.css — jangan diedit manual.');
C.push('package id.sigapri.designsystem.theme', '');
C.push('import androidx.compose.runtime.Immutable');
C.push('import androidx.compose.ui.graphics.Color');
C.push('import id.sigapri.designsystem.theme.generated.SigapTokenTable', '');
C.push('/**');
C.push(' * Semua warna UI SIGAP RI, satu properti per token CSS (`--brand-800` → [blue800]).');
C.push(' * Token logo sengaja TIDAK ada di sini — hanya di [LogoColors] (dipakai komponen `Logo` saja).');
C.push(' */');
C.push('@Suppress("unused") // satu properti per token CSS; tidak semua token dipakai aplikasi');
C.push('@Immutable');
C.push('class SigapColors internal constructor(');
for (const k of uiColors) C.push(`    /** \`${k}\` */ val ${kt(k)}: Color,`);
C.push(')', '');
C.push('internal fun sigapColorsFrom(table: Map<String, Color>): SigapColors = SigapColors(');
for (const k of uiColors) C.push(`    ${kt(k)} = table.getValue("${k}"),`);
C.push(')', '');
C.push('/** Warna khusus logo. Hanya dipakai komponen `Logo`. */');
C.push('@Suppress("unused") // semua token warna logo dari CSS; tidak semua dipakai');
C.push('@Immutable');
C.push('internal class LogoColors(');
for (const k of colorNames.filter((k) => LOGO_ONLY.has(k))) C.push(`    /** \`${k}\` */ val ${kt(k)}: Color,`);
C.push(')', '');
C.push('internal fun logoColorsFrom(table: Map<String, Color>): LogoColors = LogoColors(');
for (const k of colorNames.filter((k) => LOGO_ONLY.has(k))) C.push(`    ${kt(k)} = table.getValue("${k}"),`);
C.push(')', '');
C.push('internal val LightSigapColors: SigapColors = sigapColorsFrom(SigapTokenTable.colorsLight)');
C.push('internal val DarkSigapColors: SigapColors = sigapColorsFrom(SigapTokenTable.colorsDark)');
C.push('internal val LightLogoColors: LogoColors = logoColorsFrom(SigapTokenTable.colorsLight)');
C.push('internal val DarkLogoColors: LogoColors = logoColorsFrom(SigapTokenTable.colorsDark)', '');

// ---------- resource XML (View system, CLAUDE.md #31) ----------
// values/colors.xml, dimens.xml, integers.xml, text_appearances.xml (TextAppearance.Sigap.* dari --type-* + --ls-*),
// values-night/colors.xml. Nama: --brand-800 → @color/sigap_brand_800.
const RES = path.join(ROOT, 'android', 'designsystem', 'src', 'main', 'res');
const res = (name) => 'sigap_' + name.replace(/^--/, '').replace(/-/g, '_');
const hex2 = (n) => Math.round(n).toString(16).padStart(2, '0').toUpperCase();
function xmlColor(v) {
  let m = v.match(/^#([0-9a-f]{6})$/i);
  if (m) return '#' + m[1].toUpperCase();
  m = v.match(/^rgba\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)\s*,\s*([\d.]+)\s*\)$/i);
  if (m) return '#' + hex2(parseFloat(m[4]) * 255) + hex2(+m[1]) + hex2(+m[2]) + hex2(+m[3]);
  throw new Error('format warna tak didukung: ' + v);
}
const HEAD = '<?xml version="1.0" encoding="utf-8"?>\n<!-- DIHASILKAN oleh tools/tokens/gen-tokens.mjs dari design/tokens/*.css — jangan diedit manual. -->';
// Nama file mengikuti konvensi MATERI_MTS.md §3.4: colors.xml, dimens.xml, integers.xml, values-night/colors.xml.
const X = [HEAD, '<resources>', '    <!-- Warna mode terang (:root). Mode gelap: values-night/colors.xml. -->'];
for (const k of colorNames) X.push(`    <color name="${res(k)}">${xmlColor(light[k])}</color>`);
X.push('</resources>', '');
const D = [HEAD, '<resources>', '    <!-- Spacing, margin layar, target sentuh, frame, radius (dp). -->'];
for (const k of dimNames) D.push(`    <dimen name="${res(k)}">${px(light[k])}dp</dimen>`);
D.push('    <!-- Ukuran font & tinggi baris (sp). -->');
for (const k of fsNames) D.push(`    <dimen name="${res(k)}">${px(light[k])}sp</dimen>`);
D.push('</resources>', '');
const I = [HEAD, '<resources>', '    <!-- Durasi motion (ms). -->'];
for (const k of durNames) I.push(`    <integer name="${res(k)}">${parseInt(light[k], 10)}</integer>`);
I.push('</resources>', '');
const N = [HEAD, '<resources>', '    <!-- Warna mode gelap ([data-theme="dark"] + warisan :root). -->'];
for (const k of colorNames) N.push(`    <color name="${res(k)}">${xmlColor(dark[k])}</color>`);
N.push('</resources>', '');
const T = [HEAD, '<resources>'];
T.push('    <!-- Gaya teks dari token type-*: Inter, berat, ukuran sp, tinggi baris, jarak huruf ls-* (em). display tidak dipakai di aplikasi. -->');
const pascal = (s) => s.split('-').map((w) => w[0].toUpperCase() + w.slice(1)).join('');
for (const k of typeNames) {
  const n = k.replace('--type-', '');
  const m = light[k].match(/^(\d+)\s+([\d.]+)px\/([\d.]+)px\s/);
  T.push(`    <style name="TextAppearance.Sigap.${pascal(n)}" parent="TextAppearance.Material3.BodyLarge">`);
  // textFontWeight dari TextAppearance diabaikan AppCompatTextView (berat kembali 400), jadi berat ≠ 400 menunjuk file font tunggal.
  const font = { 600: 'inter_semibold', 700: 'inter_bold', 800: 'inter_extrabold' }[m[1]] ?? 'inter';
  T.push(`        <item name="android:fontFamily">@font/${font}</item>`, `        <item name="fontFamily">@font/${font}</item>`);
  T.push(`        <item name="android:textFontWeight">${m[1]}</item>`);
  T.push(`        <item name="android:textSize">${parseFloat(m[2])}sp</item>`);
  T.push(`        <item name="android:lineHeight">${parseFloat(m[3])}sp</item>`, `        <item name="lineHeight">${parseFloat(m[3])}sp</item>`);
  T.push(`        <item name="android:letterSpacing">${light['--ls-' + n] ?? 0}</item>`);
  T.push('    </style>');
}
T.push('</resources>', '');
for (const d of ['values', 'values-night']) fs.mkdirSync(path.join(RES, d), { recursive: true });
for (const old of ['values/sigap_tokens.xml', 'values-night/sigap_colors.xml', 'values/sigap_type.xml']) fs.rmSync(path.join(RES, old), { force: true });
fs.writeFileSync(path.join(RES, 'values', 'colors.xml'), X.join('\n'));
fs.writeFileSync(path.join(RES, 'values', 'dimens.xml'), D.join('\n'));
fs.writeFileSync(path.join(RES, 'values', 'integers.xml'), I.join('\n'));
fs.writeFileSync(path.join(RES, 'values-night', 'colors.xml'), N.join('\n'));
fs.writeFileSync(path.join(RES, 'values', 'text_appearances.xml'), T.join('\n'));

fs.mkdirSync(OUT, { recursive: true });
// (2026-12-12, Keputusan #31) Tabel & warna Kotlin Compose tidak lagi dihasilkan — UI memakai resource XML di atas.

console.log(`OK: ${colorNames.length} warna (${uiColors.length} UI + ${colorNames.length - uiColors.length} logo), ${dimNames.length} dimensi, ${numNames.length} angka, ${fsNames.length} metrik font, ${typeNames.length} gaya teks, ${elevNames.length} elevasi, ${durNames.length} durasi, ${easeNames.length} easing.`);
const covered = colorNames.length + dimNames.length + numNames.length + fsNames.length + typeNames.length + elevNames.length + durNames.length + easeNames.length + 1;
if (covered !== Object.keys(root).length) {
  const all = new Set([...colorNames, ...dimNames, ...numNames, ...fsNames, ...typeNames, ...elevNames, ...durNames, ...easeNames, '--font-sans']);
  console.error('Token tidak terklasifikasi:', Object.keys(root).filter((k) => !all.has(k)));
  process.exit(1);
}
