import { Icon } from './Icon';
import { CATEGORIES, type CategoryKey, type StatusKey } from './categories';
import { CategoryGlyph } from './CategoryGlyph';
import { StatusChip } from './StatusChip';
import { OfficialBadge } from './OfficialBadge';

/** Port dari design/components/incident/IncidentCard.jsx — varian baris (default) dan kartu. */
export interface IncidentCardProps {
  category: CategoryKey;
  status?: StatusKey;
  statusMeta?: string;
  title: string;
  subtitle?: string;
  reports?: number;
  confirmations?: number;
  official?: string;
  variant?: 'row' | 'card';
  showStatus?: boolean;
  onClick?: () => void;
}

export function IncidentCard({ category, status = 'active', statusMeta, title, subtitle, reports, confirmations, official, variant = 'row', showStatus = true, onClick }: IncidentCardProps) {
  const c = CATEGORIES[category] || CATEGORIES.flood;
  const reportsText = reports != null ? reports + ' laporan' : null;
  if (variant === 'card') {
    return (
      <button type="button" onClick={onClick} style={{ width: '100%', textAlign: 'left', background: 'var(--surface-card)', border: '1px solid var(--line)', borderRadius: 'var(--radius-lg)', padding: 16, display: 'flex', flexDirection: 'column', gap: 10, cursor: 'pointer', fontFamily: 'var(--font-sans)', boxSizing: 'border-box' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <CategoryGlyph category={category} status={status} size={24} />
          <span style={{ fontSize: 12, lineHeight: '16px', fontWeight: 700, color: c.ink }}>{c.label}</span>
          {showStatus ? <StatusChip status={status} meta={statusMeta} /> : null}
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
          <span style={{ fontSize: 16, lineHeight: '22px', fontWeight: 700, color: 'var(--ink-1)' }}>{title}</span>
          {subtitle ? <span style={{ fontSize: 14, lineHeight: '20px', color: 'var(--ink-2)' }}>{subtitle}</span> : null}
        </div>
        {(confirmations != null || reportsText) ? (
          <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12, lineHeight: '16px', color: 'var(--ink-2)' }}>
            <Icon name="groups" size={16} />
            <span>{(confirmations != null ? confirmations + ' orang di sekitar lokasi mengonfirmasi' : '') + (confirmations != null && reportsText ? ' · ' : '') + (reportsText || '')}</span>
          </div>
        ) : null}
        {official ? <OfficialBadge agency={official} size="sm" /> : null}
      </button>
    );
  }
  return (
    <button type="button" onClick={onClick} style={{ width: '100%', minHeight: 72, textAlign: 'left', background: 'transparent', border: 0, padding: '12px 8px 12px 16px', display: 'flex', alignItems: 'center', gap: 12, cursor: 'pointer', fontFamily: 'var(--font-sans)', boxSizing: 'border-box', WebkitTapHighlightColor: 'transparent' }}>
      <CategoryGlyph category={category} status={status} size={40} />
      <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 3 }}>
        <span style={{ fontSize: 14, lineHeight: '20px', fontWeight: 700, color: 'var(--ink-1)' }}>{title}</span>
        {subtitle ? <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)' }}>{subtitle}</span> : null}
        {(showStatus || reportsText || official) ? (
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap', marginTop: 2 }}>
            {showStatus ? <StatusChip status={status} meta={statusMeta} /> : null}
            {reportsText ? <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)' }}>{reportsText}</span> : null}
            {official ? <Icon name="account_balance" size={16} fill color="var(--brand-800)" label={'Ada info resmi dari ' + official} /> : null}
          </div>
        ) : null}
      </div>
      <Icon name="chevron_right" size={24} color="var(--ink-3)" />
    </button>
  );
}
