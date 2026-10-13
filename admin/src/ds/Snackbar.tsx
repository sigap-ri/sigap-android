import type { CSSProperties } from 'react';

/** Port dari design/components/feedback/Snackbar.jsx — konfirmasi singkat (role="status"). */
export interface SnackbarProps {
  message: string;
  actionLabel?: string;
  onAction?: () => void;
  style?: CSSProperties;
}

export function Snackbar({ message, actionLabel, onAction, style }: SnackbarProps) {
  return (
    <div role="status" style={{ display: 'flex', alignItems: 'center', gap: 8, minHeight: 48, padding: actionLabel ? '4px 4px 4px 16px' : '12px 16px', boxSizing: 'border-box', background: 'var(--snackbar-bg)', color: 'var(--snackbar-fg)', borderRadius: 'var(--radius-sm)', boxShadow: 'var(--elev-3)', fontFamily: 'var(--font-sans)', ...style }}>
      <span style={{ flex: 1, fontSize: 14, lineHeight: '20px' }}>{message}</span>
      {actionLabel ? <button type="button" onClick={onAction} style={{ minHeight: 48, padding: '0 12px', border: 0, background: 'none', color: 'var(--snackbar-action)', fontFamily: 'var(--font-sans)', fontSize: 14, fontWeight: 700, cursor: 'pointer' }}>{actionLabel}</button> : null}
    </div>
  );
}
