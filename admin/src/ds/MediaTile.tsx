import { useState } from 'react';
import { Icon } from './Icon';

/**
 * Port dari design/components/incident/MediaTile.jsx — konten sensitif tetap tertutup sampai diketuk. Warna latar
 * bergaris sensitif & teks putih di atas overlay mengikuti sumber (palet tetap, bukan token tema).
 */
export interface MediaTileProps {
  kind?: 'photo' | 'video';
  sensitive?: boolean;
  duration?: string;
  caption?: string;
  src?: string;
  width?: number;
  height?: number;
  onOpen?: () => void;
}

export function MediaTile({ kind = 'photo', sensitive = false, duration, caption, src, width = 120, height = 120, onOpen }: MediaTileProps) {
  const [revealed, setRevealed] = useState(false);
  const hidden = sensitive && !revealed;
  const base = { position: 'relative', width: width, height: height, flexShrink: 0, borderRadius: 'var(--radius-md)', overflow: 'hidden', border: 0, padding: 0, cursor: 'pointer', fontFamily: 'var(--font-sans)', display: 'flex', alignItems: 'center', justifyContent: 'center', WebkitTapHighlightColor: 'transparent' } as const;
  if (hidden) {
    return (
      <button type="button" onClick={() => setRevealed(true)} aria-label="Konten sensitif, ketuk untuk melihat"
        style={{ ...base, background: 'repeating-linear-gradient(135deg,#2B3442 0 10px,#323C4B 10px 20px)', color: '#FFFFFF', flexDirection: 'column', gap: 6, padding: 10, boxSizing: 'border-box' }}>
        <Icon name="visibility_off" size={22} />
        <span style={{ fontSize: 12, lineHeight: '16px', fontWeight: 600, textAlign: 'center' }}>Konten sensitif — ketuk untuk melihat</span>
      </button>
    );
  }
  return (
    <button type="button" onClick={onOpen} aria-label={caption || (kind === 'video' ? 'Video' : 'Foto')}
      style={{ ...base, background: src ? 'center/cover no-repeat url(' + src + ')' : 'repeating-linear-gradient(135deg,var(--paper-2) 0 10px,var(--paper-3) 10px 20px)', color: 'var(--ink-3)' }}>
      {!src ? <Icon name={kind === 'video' ? 'videocam' : 'image'} size={28} /> : null}
      {kind === 'video' ? (
        <span style={{ position: 'absolute', left: 6, bottom: 6, display: 'inline-flex', alignItems: 'center', gap: 2, padding: '2px 6px 2px 3px', borderRadius: 'var(--radius-xs)', background: 'var(--overlay-strong)', color: '#FFFFFF', fontSize: 12, lineHeight: '15px', fontWeight: 600 }}><Icon name="play_arrow" size={14} fill />{duration}</span>
      ) : null}
      {caption && !src ? <span style={{ position: 'absolute', top: 6, left: 8, right: 8, fontSize: 12, lineHeight: '15px', color: 'var(--ink-3)', textAlign: 'left' }}>{caption}</span> : null}
    </button>
  );
}
