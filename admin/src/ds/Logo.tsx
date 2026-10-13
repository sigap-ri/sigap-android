/**
 * Port dari design/components/brand/Logo.jsx — satu-satunya tempat amber dipakai. Penyimpangan tercatat (CLAUDE.md »
 * Keputusan tambahan, resolusi #6): tagline minimal 12 px (sumber: 11 px).
 */
export interface LogoProps {
  variant?: 'full' | 'mark' | 'wordmark' | 'appIcon';
  onDark?: boolean;
  height?: number;
  tagline?: boolean;
}

function LogoGlyph({ pin, amber, viewBox, width, height }: { pin: string; amber: string; viewBox: string; width: number; height: number }) {
  return (
    <svg viewBox={viewBox} width={width} height={height} aria-hidden="true" style={{ flexShrink: 0, display: 'block' }}>
      <g fill="none" stroke={amber} strokeLinecap="round">
        <path d="M16.4 17.6Q12 26 16.4 34.4" strokeWidth="3.2"></path>
        <path d="M8.8 15Q2.8 26 8.8 37.4" strokeWidth="3.6"></path>
        <path d="M47.6 17.6Q52 26 47.6 34.4" strokeWidth="3.2"></path>
        <path d="M55.2 15Q61.2 26 55.2 37.4" strokeWidth="3.6"></path>
      </g>
      <path fill={pin} fillRule="evenodd" d="M32 51C28 44 20.4 34 20.4 26A11.6 11.6 0 0 1 43.6 26C43.6 34 36 44 32 51Z M32 21.6a4.4 4.4 0 1 0 0 8.8a4.4 4.4 0 1 0 0-8.8Z"></path>
    </svg>
  );
}

export function Logo({ variant = 'full', onDark = false, height = 32, tagline = false }: LogoProps) {
  const pin = onDark ? '#FFFFFF' : 'var(--logo-pin)';
  const amber = onDark ? 'var(--amber-on-dark)' : 'var(--logo-amber)';
  if (variant === 'appIcon') {
    return (
      <span role="img" aria-label="SIGAP RI" style={{ width: height, height: height, borderRadius: height * 0.22, background: 'var(--logo-tile)', display: 'inline-flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
        <LogoGlyph pin="var(--logo-tile-ink)" amber="var(--amber-on-dark)" viewBox="0 8 64 48" width={height * 0.74} height={height * 0.555} />
      </span>
    );
  }
  const mark = <LogoGlyph pin={pin} amber={amber} viewBox="0 12 64 41" width={height * 64 / 41} height={height} />;
  if (variant === 'mark') return <span role="img" aria-label="SIGAP RI" style={{ display: 'inline-flex' }}>{mark}</span>;
  return (
    <span role="img" aria-label="SIGAP RI" style={{ display: 'inline-flex', alignItems: 'center', gap: height * 0.3 }}>
      {variant === 'full' ? mark : null}
      <span style={{ display: 'inline-flex', flexDirection: 'column', gap: height * 0.1 }}>
        <span style={{ fontFamily: 'var(--font-sans)', fontWeight: 800, fontSize: height * 0.78, lineHeight: 1, letterSpacing: '-0.015em', color: pin, whiteSpace: 'nowrap' }}>
          SIGAP <span style={{ color: amber }}>RI</span>
        </span>
        {tagline ? <span style={{ fontFamily: 'var(--font-sans)', fontWeight: 400, fontSize: Math.max(12, height * 0.3), lineHeight: 1.2, color: onDark ? 'var(--navy-200)' : 'var(--ink-2)', whiteSpace: 'nowrap' }}>Banyak laporan, satu gambaran.</span> : null}
      </span>
    </span>
  );
}
