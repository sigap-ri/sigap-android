import React from 'react';

export function BottomSheet({ children, modal = false, onDismiss, style }) {
  const sheet = (
    <div role={modal ? 'dialog' : undefined} aria-modal={modal ? 'true' : undefined}
      style={{ background: 'var(--white)', borderRadius: '28px 28px 0 0', boxShadow: 'var(--elev-sheet)', display: 'flex', flexDirection: 'column', overflow: 'hidden', fontFamily: 'var(--font-sans)', ...(modal ? { position: 'absolute', left: 0, right: 0, bottom: 0, zIndex: 11 } : {}), ...style }}>
      <div style={{ height: 22, display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
        <span style={{ width: 32, height: 4, borderRadius: 2, background: 'var(--line-strong)' }}></span>
      </div>
      {children}
    </div>
  );
  if (!modal) return sheet;
  return (
    <React.Fragment>
      <div onClick={onDismiss} style={{ position: 'absolute', inset: 0, background: 'var(--scrim)', zIndex: 10 }}></div>
      {sheet}
    </React.Fragment>
  );
}
