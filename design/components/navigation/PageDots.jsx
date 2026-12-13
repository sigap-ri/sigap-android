import React from 'react';

export function PageDots({ count = 3, index = 0 }) {
  const dots = [];
  for (let i = 0; i < count; i++) dots.push(<span key={i} style={{ width: i === index ? 24 : 8, height: 8, borderRadius: 4, background: i === index ? 'var(--brand-800)' : 'var(--line-strong)', transition: 'width var(--dur-medium) var(--ease-standard)' }}></span>);
  return <div role="img" aria-label={'Halaman ' + (index + 1) + ' dari ' + count} style={{ display: 'flex', gap: 6, alignItems: 'center' }}>{dots}</div>;
}
