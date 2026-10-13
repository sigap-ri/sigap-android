import React from 'react';

export function Skeleton({ width = '100%', height = 16, radius = 8, circle = false, style }) {
  const ref = React.useRef(null);
  React.useEffect(() => {
    const el = ref.current;
    if (!el || !el.animate) return;
    if (window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;
    const a = el.animate([{ opacity: 1 }, { opacity: 0.45 }, { opacity: 1 }], { duration: 1400, iterations: Infinity, easing: 'ease-in-out' });
    return () => a.cancel();
  }, []);
  return <span ref={ref} aria-hidden="true" style={{ display: 'block', flexShrink: 0, width: circle ? height : width, height: height, borderRadius: circle ? '50%' : radius, background: 'var(--paper-3)', ...style }}></span>;
}
