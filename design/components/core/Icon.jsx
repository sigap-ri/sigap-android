import React from 'react';

export function Icon({ name, size = 24, fill = false, weight = 400, color, label, style }) {
  const opsz = Math.min(48, Math.max(20, size));
  return (
    <span className="material-symbols-rounded" aria-hidden={label ? undefined : 'true'} aria-label={label} role={label ? 'img' : undefined}
      style={{ fontFamily: "'Material Symbols Rounded'", fontSize: size, width: size, height: size, lineHeight: 1, display: 'inline-flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0, overflow: 'hidden', userSelect: 'none', color: color, fontVariationSettings: "'FILL' " + (fill ? 1 : 0) + ", 'wght' " + weight + ", 'GRAD' 0, 'opsz' " + opsz, ...style }}>
      {name}
    </span>
  );
}
