function Artboard({ n, title, note, auto, children }) {
  return (
    <section data-screen-label={n + ' ' + title} style={{ display: 'flex', flexDirection: 'column', gap: 12, flexShrink: 0, width: 360 }}>
      <div style={{ minHeight: 64 }}>
        <div style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>{n}</div>
        <div style={{ font: 'var(--type-title-m)', color: 'var(--ink-1)' }}>{title}</div>
        {note ? <div style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', marginTop: 2 }}>{note}</div> : null}
      </div>
      <div style={{ width: 360, height: auto ? 'auto' : 800, overflow: 'hidden', background: 'var(--white)', boxShadow: 'var(--elev-3)' }}>{children}</div>
    </section>
  );
}
Object.assign(window, { Artboard });
