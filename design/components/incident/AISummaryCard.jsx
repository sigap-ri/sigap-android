import React from 'react';
import { Icon } from '../core/Icon.jsx';
import { AILabel } from './AILabel.jsx';

export function AISummaryCard({ summary, updatedText, basis }) {
  return (
    <section style={{ background: 'var(--surface-ai)', border: '1px dashed var(--border-ai)', borderRadius: 'var(--radius-lg)', padding: 16, display: 'flex', flexDirection: 'column', gap: 10, fontFamily: 'var(--font-sans)' }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 8, flexWrap: 'wrap' }}>
        <AILabel />
        {updatedText ? <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)' }}>{'Ringkasan diperbarui ' + updatedText}</span> : null}
      </div>
      <p style={{ margin: 0, fontSize: 14, lineHeight: '20px', color: 'var(--ink-1)', textWrap: 'pretty' }}>{summary}</p>
      <div style={{ display: 'flex', gap: 6, alignItems: 'flex-start', color: 'var(--ink-3)', fontSize: 12, lineHeight: '16px' }}>
        <Icon name="info" size={16} />
        <span>{'Dibuat otomatis' + (basis ? ' dari ' + basis : '') + '. Bisa keliru — utamakan Informasi Resmi.'}</span>
      </div>
    </section>
  );
}
