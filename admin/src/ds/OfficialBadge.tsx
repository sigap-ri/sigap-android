import { Icon } from './Icon';

/** Port dari design/components/incident/OfficialBadge.jsx — "Resmi · [Instansi]", ikon account_balance. */
export interface OfficialBadgeProps {
  agency: string;
  size?: 'sm' | 'md';
}

export function OfficialBadge({ agency, size = 'md' }: OfficialBadgeProps) {
  const sm = size === 'sm';
  return (
    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4, height: sm ? 22 : 26, padding: sm ? '0 8px 0 6px' : '0 10px 0 7px', boxSizing: 'border-box', borderRadius: 'var(--radius-full)', background: 'var(--brand-800)', color: 'var(--on-action)', fontFamily: 'var(--font-sans)', fontSize: 12, lineHeight: '16px', fontWeight: 700, whiteSpace: 'nowrap', flexShrink: 0 }}>
      <Icon name="account_balance" size={sm ? 14 : 16} fill />
      {'Resmi · ' + agency}
    </span>
  );
}
