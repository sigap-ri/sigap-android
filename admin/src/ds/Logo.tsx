/**
 * Port dari design/components/brand/Logo.jsx.
 */
// Logo sigapRI (2026-12-30, Keputusan #42): huruf S dari dua busur + titik sinyal oranye; wordmark Inter ExtraBold
// dengan titik "i" oranye. Kobalt --logo-pin di atas terang, putih di atas gelap.
export interface LogoProps {
  variant?: 'full' | 'stacked' | 'mark' | 'wordmark' | 'appIcon';
  onDark?: boolean;
  height?: number;
  tagline?: boolean;
}

const SIGNAL = '#FF6A13';
const ON_DARK = '#FFFFFF';
const MARK_W = 40;
const MARK_H = 64;
/** Kotak wordmark: garis dasar di y=0, titik "i" sampai -42, ekor g/p sampai 11. */
const WORD_W = 170.41;
const WORD_H = 53;
const WORD_CAP_RATIO = 36.4 / WORD_H;
const MARK_PATH = 'M19 9.5A11.25 11.25 0 0 0 19 32H21A11.25 11.25 0 0 1 21 54.5H9';
const WORD_PATH = 'M14.11 0.56Q10.6 0.56 7.89 -0.46Q5.18 -1.49 3.5 -3.39Q1.83 -5.3 1.44 -7.96L9.47 -8.79Q9.86 -7.13 11.05 -6.24Q12.23 -5.35 14.28 -5.35Q16.04 -5.35 17.05 -5.97Q18.07 -6.59 18.07 -7.62Q18.07 -8.52 17.26 -9.08Q16.46 -9.64 14.79 -9.96L10.06 -10.84Q6.1 -11.6 4.09 -13.56Q2.08 -15.53 2.08 -18.63Q2.08 -21.29 3.53 -23.21Q4.98 -25.12 7.64 -26.16Q10.3 -27.2 13.94 -27.2Q17.43 -27.2 20 -26.22Q22.56 -25.24 24.08 -23.46Q25.61 -21.68 25.93 -19.19L18.33 -18.38Q18.09 -19.75 16.97 -20.56Q15.84 -21.36 14.14 -21.36Q12.55 -21.36 11.55 -20.74Q10.55 -20.12 10.55 -19.09Q10.55 -18.29 11.23 -17.69Q11.91 -17.09 13.5 -16.77L18.73 -15.82Q22.75 -15.06 24.72 -13.28Q26.68 -11.5 26.68 -8.54Q26.68 -5.81 25.07 -3.76Q23.46 -1.71 20.63 -0.57Q17.8 0.56 14.11 0.56ZM29.26 0V-26.78H37.73V0ZM54.18 10.72Q50.47 10.72 47.82 9.74Q45.17 8.76 43.59 7.06Q42.02 5.35 41.56 3.08L49.15 2.08Q49.39 2.83 50.03 3.44Q50.66 4.05 51.7 4.41Q52.74 4.76 54.15 4.76Q56.67 4.76 58 3.55Q59.33 2.34 59.33 -0.15V-4.69H58.91Q58.35 -3.37 57.34 -2.38Q56.33 -1.39 54.87 -0.84Q53.42 -0.29 51.49 -0.29Q48.37 -0.29 45.88 -1.79Q43.39 -3.3 41.93 -6.23Q40.48 -9.16 40.48 -13.5Q40.48 -17.97 41.98 -21.02Q43.48 -24.07 45.97 -25.63Q48.46 -27.2 51.47 -27.2Q53.47 -27.2 54.96 -26.55Q56.45 -25.9 57.5 -24.83Q58.55 -23.75 59.16 -22.46H59.33V-26.78H67.73V-0.88Q67.73 3.03 66.03 5.6Q64.33 8.18 61.28 9.45Q58.23 10.72 54.18 10.72ZM54.23 -6.67Q55.86 -6.67 57.02 -7.5Q58.18 -8.33 58.8 -9.88Q59.43 -11.43 59.43 -13.55Q59.43 -15.7 58.8 -17.29Q58.18 -18.87 57.02 -19.73Q55.86 -20.58 54.23 -20.58Q52.62 -20.58 51.48 -19.71Q50.34 -18.85 49.76 -17.27Q49.17 -15.7 49.17 -13.55Q49.17 -11.4 49.76 -9.85Q50.34 -8.3 51.48 -7.48Q52.62 -6.67 54.23 -6.67ZM79.26 0.46Q76.65 0.46 74.64 -0.4Q72.62 -1.27 71.48 -3.03Q70.33 -4.79 70.33 -7.45Q70.33 -9.69 71.12 -11.22Q71.92 -12.74 73.31 -13.71Q74.7 -14.67 76.53 -15.17Q78.36 -15.67 80.44 -15.84Q82.76 -16.04 84.16 -16.27Q85.56 -16.5 86.2 -16.96Q86.83 -17.41 86.83 -18.21V-18.33Q86.83 -19.21 86.39 -19.85Q85.95 -20.48 85.14 -20.83Q84.32 -21.17 83.17 -21.17Q82 -21.17 81.11 -20.81Q80.22 -20.46 79.66 -19.82Q79.09 -19.19 78.92 -18.33L71.16 -18.99Q71.6 -21.48 73.12 -23.33Q74.65 -25.17 77.23 -26.18Q79.8 -27.2 83.32 -27.2Q85.95 -27.2 88.15 -26.6Q90.35 -26 91.95 -24.84Q93.55 -23.68 94.43 -22Q95.3 -20.31 95.3 -18.14V0H87.22V-3.76H87.03Q86.3 -2.37 85.19 -1.43Q84.07 -0.49 82.61 -0.01Q81.14 0.46 79.26 0.46ZM81.85 -5.13Q83.27 -5.13 84.42 -5.69Q85.56 -6.25 86.23 -7.25Q86.91 -8.25 86.91 -9.57V-12.08Q86.56 -11.91 86.04 -11.76Q85.51 -11.6 84.88 -11.46Q84.25 -11.33 83.59 -11.22Q82.93 -11.11 82.27 -10.99Q81.05 -10.82 80.18 -10.41Q79.31 -10.01 78.84 -9.38Q78.36 -8.74 78.36 -7.84Q78.36 -6.96 78.81 -6.36Q79.26 -5.76 80.05 -5.44Q80.83 -5.13 81.85 -5.13ZM99.1 10.21V-26.78H107.48V-22.53H107.72Q108.31 -23.8 109.33 -24.87Q110.36 -25.93 111.85 -26.56Q113.34 -27.2 115.34 -27.2Q118.34 -27.2 120.82 -25.63Q123.3 -24.07 124.79 -20.98Q126.28 -17.9 126.28 -13.38Q126.28 -8.94 124.83 -5.85Q123.39 -2.76 120.92 -1.15Q118.44 0.46 115.26 0.46Q113.31 0.46 111.83 -0.17Q110.36 -0.81 109.34 -1.87Q108.33 -2.93 107.75 -4.22H107.57V10.21ZM112.55 -6.23Q114.17 -6.23 115.29 -7.1Q116.41 -7.98 117.01 -9.59Q117.61 -11.21 117.61 -13.4Q117.61 -15.58 117.01 -17.18Q116.41 -18.77 115.29 -19.65Q114.17 -20.53 112.55 -20.53Q110.94 -20.53 109.77 -19.65Q108.6 -18.77 107.96 -17.18Q107.33 -15.58 107.33 -13.4Q107.33 -11.23 107.96 -9.62Q108.6 -8.01 109.77 -7.12Q110.94 -6.23 112.55 -6.23ZM129.05 0V-36.38H143.96Q148.12 -36.38 151.12 -34.9Q154.12 -33.42 155.74 -30.69Q157.37 -27.95 157.37 -24.22Q157.37 -20.48 155.7 -17.83Q154.02 -15.19 150.95 -13.78Q147.87 -12.38 143.62 -12.38H134.25V-19.21H142.55Q144.48 -19.21 145.82 -19.79Q147.16 -20.36 147.86 -21.47Q148.55 -22.58 148.55 -24.22Q148.55 -25.88 147.86 -27Q147.16 -28.12 145.82 -28.72Q144.48 -29.32 142.52 -29.32H137.69V0ZM149.14 0 140.52 -16.58H149.7L158.54 0ZM169.22 -36.38V0H160.58V-36.38Z';

function Mark({ color, height }: { color: string; height: number }) {
  return (
    <svg viewBox={`0 0 ${MARK_W} ${MARK_H}`} width={height * MARK_W / MARK_H} height={height} aria-hidden="true" style={{ flexShrink: 0, display: 'block' }}>
      <path d={MARK_PATH} fill="none" stroke={color} strokeWidth={10} strokeLinecap="round"></path>
      <circle cx={33} cy={9.5} r={6} fill={SIGNAL}></circle>
    </svg>
  );
}

function Word({ color, height }: { color: string; height: number }) {
  return (
    <svg viewBox={`0 -42 ${WORD_W} ${WORD_H}`} width={height * WORD_W / WORD_H} height={height} aria-hidden="true" style={{ flexShrink: 0, display: 'block' }}>
      <path d={WORD_PATH} fill={color}></path>
      <circle cx={33.50} cy={-35.8} r={5.7} fill={SIGNAL}></circle>
    </svg>
  );
}

function Tagline({ size, onDark }: { size: number; onDark: boolean }) {
  return <span style={{ fontFamily: 'var(--font-sans)', fontWeight: 400, fontSize: Math.max(12, size), lineHeight: 1.2, color: onDark ? 'var(--text-on-inverse-muted)' : 'var(--ink-2)', whiteSpace: 'nowrap' }}>Banyak laporan, satu gambaran.</span>;
}

export function Logo({ variant = 'full', onDark = false, height = 32, tagline = false }: LogoProps) {
  const ink = onDark ? ON_DARK : 'var(--logo-pin)';
  const mark = (h: number, color = ink) => <Mark color={color} height={h} />;
  const word = (h: number) => <Word color={ink} height={h} />;
  if (variant === 'appIcon') {
    return (
      <span role="img" aria-label="SIGAP RI" style={{ width: height, height: height, borderRadius: height * 0.22, background: 'var(--logo-tile)', display: 'inline-flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
        {mark(height * 0.62, 'var(--logo-tile-ink)')}
      </span>
    );
  }
  if (variant === 'mark') return <span role="img" aria-label="SIGAP RI" style={{ display: 'inline-flex' }}>{mark(height)}</span>;
  if (variant === 'wordmark') return <span role="img" aria-label="SIGAP RI" style={{ display: 'inline-flex' }}>{word(height / WORD_CAP_RATIO)}</span>;
  if (variant === 'stacked') {
    const wordH = height * 0.72;
    return (
      <span role="img" aria-label="SIGAP RI" style={{ display: 'inline-flex', flexDirection: 'column', gap: height * 0.12 }}>
        <span style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: height * 0.08 }}>
          {mark(height)}
          {word(wordH)}
        </span>
        {tagline ? <Tagline size={wordH * 0.4} onDark={onDark} /> : null}
      </span>
    );
  }
  // full: huruf kapital wordmark = 54 % tinggi ikon, digeser turun sedikit (titik "i" lebih tinggi dari kapital) agar sejajar tengah ikon.
  const wordH = height * 0.54 / WORD_CAP_RATIO;
  return (
    <span role="img" aria-label="SIGAP RI" style={{ display: 'inline-flex', alignItems: 'center', gap: height * 0.28 }}>
      {mark(height)}
      <span style={{ display: 'inline-flex', flexDirection: 'column', gap: height * 0.1 }}>
        <span style={{ display: 'block', transform: `translateY(${wordH * 0.05}px)` }}>{word(wordH)}</span>
        {tagline ? <Tagline size={height * 0.3} onDark={onDark} /> : null}
      </span>
    </span>
  );
}
