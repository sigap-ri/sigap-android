import type { CSSProperties } from 'react';

/** Port dari design/components/core/Icon.jsx — Material Symbols Rounded (font dari design/styles.css). */
export interface IconProps {
  /** Nama ligatur Material Symbols Rounded, mis. "flood" */
  name: string;
  /** px. Default 24 */
  size?: number;
  /** Glyph terisi (state aktif / terpilih) */
  fill?: boolean;
  /** 300–700. Default 400 */
  weight?: number;
  color?: string;
  /** Bila diisi, ikon dibacakan pembaca layar */
  label?: string;
  style?: CSSProperties;
}

export function Icon({ name, size = 24, fill = false, weight = 400, color, label, style }: IconProps) {
  const opsz = Math.min(48, Math.max(20, size));
  return (
    <span className="material-symbols-rounded" aria-hidden={label ? undefined : 'true'} aria-label={label} role={label ? 'img' : undefined}
      style={{ fontFamily: "'Material Symbols Rounded'", fontSize: size, width: size, height: size, lineHeight: 1, display: 'inline-flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0, overflow: 'hidden', userSelect: 'none', color: color, fontVariationSettings: "'FILL' " + (fill ? 1 : 0) + ", 'wght' " + weight + ", 'GRAD' 0, 'opsz' " + opsz, ...style }}>
      {name}
    </span>
  );
}
