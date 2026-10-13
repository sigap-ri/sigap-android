import { Icon } from './Icon';
import { Button } from './Button';

/** Port dari design/components/feedback/EmptyState.jsx — kosong / error, tengah atau sebaris. */
export interface EmptyStateProps {
  variant?: 'empty' | 'error';
  layout?: 'center' | 'inline';
  icon?: string;
  title: string;
  body?: string;
  primaryLabel?: string;
  onPrimary?: () => void;
  secondaryLabel?: string;
  onSecondary?: () => void;
}

export function EmptyState({ variant = 'empty', layout = 'center', icon, title, body, primaryLabel, onPrimary, secondaryLabel, onSecondary }: EmptyStateProps) {
  const err = variant === 'error';
  const ic = icon || (err ? 'cloud_alert' : 'check_circle');
  if (layout === 'inline') {
    return (
      <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '12px 14px', borderRadius: 'var(--radius-md)', background: err ? 'var(--error-soft)' : 'var(--paper-2)', fontFamily: 'var(--font-sans)' }}>
        <Icon name={ic} size={20} color={err ? 'var(--error)' : 'var(--ink-2)'} />
        <div style={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
          <span style={{ fontSize: 14, lineHeight: '20px', fontWeight: 700, color: 'var(--ink-1)' }}>{title}</span>
          {body ? <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-2)' }}>{body}</span> : null}
        </div>
      </div>
    );
  }
  return (
    <div role={err ? 'alert' : undefined} style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', textAlign: 'center', gap: 10, padding: '16px 24px', fontFamily: 'var(--font-sans)' }}>
      <span style={{ width: 64, height: 64, borderRadius: '50%', background: err ? 'var(--error-soft)' : 'var(--paper-2)', display: 'flex', alignItems: 'center', justifyContent: 'center', marginBottom: 4 }}>
        <Icon name={ic} size={30} color={err ? 'var(--error)' : 'var(--ink-2)'} />
      </span>
      <h3 style={{ margin: 0, fontSize: 18, lineHeight: '24px', fontWeight: 800, color: 'var(--ink-1)', textWrap: 'balance' }}>{title}</h3>
      {body ? <p style={{ margin: 0, fontSize: 14, lineHeight: '20px', color: 'var(--ink-2)', textWrap: 'pretty' }}>{body}</p> : null}
      {(primaryLabel || secondaryLabel) ? (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 4, alignItems: 'center', marginTop: 6 }}>
          {primaryLabel ? <Button onClick={onPrimary} icon={err ? 'refresh' : undefined}>{primaryLabel}</Button> : null}
          {secondaryLabel ? <Button variant="text" onClick={onSecondary}>{secondaryLabel}</Button> : null}
        </div>
      ) : null}
    </div>
  );
}
