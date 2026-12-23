function SectionHead({ title, aside }) {
  return (
    <div style={{ display: 'flex', alignItems: 'baseline', justifyContent: 'space-between', gap: 8 }}>
      <h3 style={{ margin: 0, font: 'var(--type-title-m)', color: 'var(--ink-1)', whiteSpace: 'nowrap' }}>{title}</h3>
      {aside ? <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textAlign: 'right' }}>{aside}</span> : null}
    </div>
  );
}

function SignalRow({ icon, strong, rest }) {
  const { Icon } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <div style={{ minHeight: 48, display: 'flex', alignItems: 'center', gap: 12, font: 'var(--type-body-m)', color: 'var(--ink-1)' }}>
      <Icon name={icon} size={22} color="var(--brand-800)" />
      <span><b style={{ fontWeight: 700 }}>{strong}</b>{rest}</span>
    </div>
  );
}

function ReasonSheet({ title, body, options, placeholder, confirmLabel, onCancel, onConfirm }) {
  const { BottomSheet, RadioOption, TextArea, Button } = window.SIGAPRIDesignSystem_796cd8;
  const [sel, setSel] = React.useState(null);
  const [note, setNote] = React.useState('');
  return (
    <BottomSheet modal onDismiss={onCancel}>
      <div role="radiogroup" aria-label={title} style={{ padding: '4px 20px 16px', display: 'flex', flexDirection: 'column', gap: 12 }}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
          <h2 style={{ margin: 0, font: 'var(--type-title-l)', color: 'var(--ink-1)' }}>{title}</h2>
          <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{body}</p>
        </div>
        {options.map(o => <RadioOption key={o} label={o} selected={sel === o} onSelect={() => setSel(o)} />)}
        <TextArea value={note} onChange={setNote} rows={2} maxLength={200} placeholder={placeholder} helper="Opsional. Membantu petugas memeriksa lebih cepat." />
        <div style={{ display: 'flex', gap: 8 }}>
          <Button variant="secondary" onClick={onCancel}>Batal</Button>
          <Button fullWidth disabled={!sel} onClick={() => onConfirm(sel)} style={{ flex: 1 }}>{confirmLabel}</Button>
        </div>
      </div>
    </BottomSheet>
  );
}

/* Pengalih Informasi | Komentar — bentuk sama dengan pengalih Peta | Feed (HomeToggle), tanpa bayangan di atas kertas. */
function DetailTabs({ tab, onChange, commentCount }) {
  const { Icon } = window.SIGAPRIDesignSystem_796cd8;
  const opt = (k, icon, label) => {
    const on = tab === k;
    return (
      <button key={k} type="button" role="tab" aria-selected={on} onClick={() => onChange(k)}
        style={{ flex: 1, minHeight: 40, display: 'inline-flex', alignItems: 'center', justifyContent: 'center', gap: 6, border: 0, borderRadius: 999, background: on ? 'var(--brand-800)' : 'transparent', color: on ? 'var(--on-action)' : 'var(--ink-2)', font: on ? 'var(--type-label-l)' : 'var(--type-body-m)', cursor: 'pointer', transition: 'background var(--dur-short) var(--ease-standard)' }}>
        <Icon name={icon} size={18} fill={on} />{label}
      </button>
    );
  };
  return (
    <div role="tablist" aria-label="Isi detail kejadian" style={{ display: 'flex', gap: 4, padding: 4, borderRadius: 999, background: 'var(--white)', border: '1px solid var(--line)' }}>
      {[opt('info', 'info', 'Informasi'), opt('comments', 'forum', commentCount ? 'Komentar · ' + commentCount : 'Komentar')]}
    </div>
  );
}

/* Baris navigasi ke sheet ("Laporan warga  23 ›"). */
function DetailNavRow({ icon, label, value, onClick, divider }) {
  const { Icon } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <button type="button" onClick={onClick}
      style={{ width: '100%', minHeight: 56, display: 'flex', alignItems: 'center', gap: 12, padding: '0 12px 0 16px', border: 0, borderTop: divider ? '1px solid var(--line)' : 0, background: 'none', cursor: 'pointer', textAlign: 'left', font: 'var(--type-body-l)', color: 'var(--ink-1)' }}>
      <Icon name={icon} size={22} color="var(--brand-800)" />
      <span style={{ flex: 1 }}>{label}</span>
      <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-3)' }}>{value}</span>
      <Icon name="chevron_right" size={22} color="var(--ink-3)" />
    </button>
  );
}

/* Sheet modal sederhana berjudul (daftar laporan, riwayat, cara kerja, menu ⋮). */
function DetailSheet({ title, onDismiss, children }) {
  const { BottomSheet } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <BottomSheet modal onDismiss={onDismiss}>
      <div style={{ padding: '4px 20px 20px', display: 'flex', flexDirection: 'column', gap: 10, maxHeight: 560, overflowY: 'auto', scrollbarWidth: 'none' }}>
        {title ? <h2 style={{ margin: 0, font: 'var(--type-title-l)', color: 'var(--ink-1)' }}>{title}</h2> : null}
        {children}
      </div>
    </BottomSheet>
  );
}

/*
 * Detail kejadian — versi ringkas (Keputusan #32, 2026-12-17; usulan v2 di kanvas review).
 * Kepala tetap: kategori + status, judul, satu baris "area · jarak · waktu", imbauan instansi. Lalu pengalih
 * Informasi | Komentar yang menempel di bawah top bar saat digulir (top bar menampilkan judul + "status · jarak").
 * Informasi: 2 angka sinyal warga + penafian, update resmi terbaru (3 baris, sisanya dibuka), Ringkasan SIGAP AI dilipat
 * 2 baris (label, waktu, "bisa keliru" tetap), foto hanya bila ada, satu baris untuk yang belum ada, laporan warga
 * langsung tampil bila ≤ 2 — selebihnya & Riwayat lewat baris navigasi ke sheet.
 * Komentar: penulis menempel di bawah menggantikan Ikuti/Saya lihat. Kartu tips dihapus → menu ⋮ "Cara SIGAP RI bekerja";
 * "Ada laporan yang tidak cocok?" → menu ⋮; petugas: "Pisahkan laporan" → menu ⋮ (Keputusan #33).
 */
function DetailScreen({ outside = false, fullLength = false, onBack, data, officer, extraOfficial = [], extraChanges = [], toast, tip = false, initialSheet = null, inconsistency, adjustment, focusComments = false, commentsClosed = false, onOpenMedia, onWriteUpdate, onChangeStatus, onSplit, statusOverride }) {
  const { TopAppBar, CategoryGlyph, StatusChip, Icon, OfficialNotice, AISummaryCard, MediaTile, ReportItem, Button, OfficerModeBar, Snackbar, GuidanceBar, AuditItem, SystemNote, CommentItem, TextArea } = window.SIGAPRIDesignSystem_796cd8;
  const T4 = window.SIGAP_T4;
  const d = data || window.SIGAP_DATA.detail;
  const cat = d.category || 'flood';
  const st = statusOverride || d.status || 'active';
  const catLabel = window.SIGAP_CATEGORY_LABELS[cat];
  const catVar = cat === 'landslide' ? 'slide' : cat;
  const statusLabel = { single_report: 'Belum terkonfirmasi', active: 'Berlangsung', monitoring: 'Mereda', resolved: 'Selesai' }[st];
  const officialList = extraOfficial.concat(d.official || []);
  const media = d.media || [];
  const reportsList = d.reportsList || [];
  const guidance = d.guidance !== undefined ? d.guidance : (data ? null : T4.guidance);
  const changes = extraChanges.concat(d.changes || (data ? [] : T4.changes));
  const distance = outside ? '4,2 km' : '250 m';
  const lastTime = (d.time || '').split(' · ').pop().replace(/^laporan terakhir/i, 'terakhir');
  const meta = [(d.area || '').split(',').slice(0, 2).join(','), distance + ' dari kamu', lastTime].filter(Boolean).join(' · ');
  const [tab, setTab] = React.useState(focusComments ? 'comments' : 'info');
  const [confirmed, setConfirmed] = React.useState(false);
  const [following, setFollowing] = React.useState(false);
  const [scrollY, setScrollY] = React.useState(0);
  const [marks, setMarks] = React.useState({ head: 9999, tabs: 9999 });
  const [sheet, setSheet] = React.useState(initialSheet || (tip ? 'menu' : null));
  const [localToast, setLocalToast] = React.useState(null);
  const [officialOpen, setOfficialOpen] = React.useState(false);
  const [aiOpen, setAiOpen] = React.useState(false);
  const [comments, setComments] = React.useState(() => (window.SIGAP_T7 ? window.SIGAP_T7.comments : []));
  const [draft, setDraft] = React.useState('');
  const [anonComment, setAnonComment] = React.useState(true);
  const [helpful, setHelpful] = React.useState({});
  const [commentSort, setCommentSort] = React.useState('helpful');
  const tabsRef = React.useRef(null);
  const headRef = React.useRef(null);
  const scrollRef = React.useRef(null);
  React.useEffect(() => { if (!localToast) return; const t = setTimeout(() => setLocalToast(null), 3500); return () => clearTimeout(t); }, [localToast]);
  React.useLayoutEffect(() => {
    const h = headRef.current, tb = tabsRef.current;
    if (h && tb) setMarks({ head: h.offsetTop + h.offsetHeight, tabs: tb.offsetTop });
  }, [d, guidance, adjustment]);
  const selectTab = k => {
    setTab(k);
    const s = scrollRef.current;
    if (s && s.scrollTop > marks.tabs) s.scrollTop = marks.tabs;
  };
  const conf = d.confirmations + (confirmed ? 1 : 0);
  const ordered = commentSort === 'helpful'
    ? comments.slice().sort((a, b) => ((b.helpfulCount || 0) + (helpful[b.id] ? 1 : 0)) - ((a.helpfulCount || 0) + (helpful[a.id] ? 1 : 0)))
    : comments.slice().reverse();
  const sortedComments = ordered.filter(c => c.agency).concat(ordered.filter(c => !c.agency));
  const commentIssue = /(https?:\/\/|www\.|\b[a-z0-9-]+\.(com|id|net|org|co|ly|me)\b)/i.test(draft) ? 'Tautan tidak diizinkan di komentar.'
    : /(\+?62|0)8[\d\s.-]{7,}/.test(draft) ? 'Nomor HP tidak diizinkan di komentar.' : null;
  const ownCount = comments.filter(c => String(c.id).indexOf('own-') === 0).length;
  const rateLimited = ownCount >= 5;
  const postComment = () => {
    const text = draft.trim();
    if (text.length < 3 || commentIssue || rateLimited) return;
    setComments(list => list.concat([{ id: 'own-' + list.length, name: anonComment ? 'Warga (anonim)' : 'Rina S.', distance: '250 m dari lokasi', text: text, time: '17.24', helpfulCount: 0 }]));
    setDraft('');
    setCommentSort('newest');
    setLocalToast('Komentar terkirim. Komentar tidak menambah jumlah laporan.');
  };
  const shownToast = localToast || toast;
  const canChangeStatus = !officer || !officer.scope || officer.scope.indexOf(cat) !== -1;
  const latest = officialList[0];
  const reportsInline = d.reports <= 2;
  const missing = [!officialList.length && 'informasi resmi', !media.length && 'foto', !d.ai && 'Ringkasan SIGAP AI'].filter(Boolean);
  const missingText = missing.length ? 'Belum ada ' + (missing.length > 1 ? missing.slice(0, -1).join(', ') + ' atau ' + missing[missing.length - 1] : missing[0]) + '.' : null;
  const pinned = !fullLength && scrollY > marks.tabs;
  const compact = !fullLength && scrollY > marks.head;
  const showComposer = tab === 'comments' && !commentsClosed;
  const menu = [{ icon: 'share', label: 'Bagikan' }]
    .concat(!officer && !d.redirectFrom ? [{ icon: 'call_split', label: 'Ada laporan yang tidak cocok?', on: () => setSheet('merge') }] : [])
    .concat(officer && onSplit && canChangeStatus ? [{ icon: 'call_split', label: 'Pisahkan laporan', on: onSplit }] : [])
    .concat([{ icon: 'help', label: 'Cara SIGAP RI bekerja', on: () => setSheet('guide') }]);
  const reportRows = list => list.map((r, i) => (
    <React.Fragment key={i}>
      {i > 0 ? <div style={{ height: 1, background: 'var(--line)', marginLeft: 48 }}></div> : null}
      <ReportItem {...r} onReport={() => setSheet('abuse')} />
    </React.Fragment>
  ));

  const infoPane = (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 24 }}>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
        <div style={{ display: 'flex', gap: 8 }}>
          {[['description', d.reports, 'laporan warga'], ['groups', conf, 'orang di sekitar mengonfirmasi']].map(([ic, n, lb]) => (
            <div key={ic} style={{ flex: 1, background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: '12px 14px', display: 'flex', flexDirection: 'column', gap: 2 }}>
              <Icon name={ic} size={20} color="var(--brand-800)" />
              <span style={{ font: 'var(--type-headline-m)', color: 'var(--ink-1)' }}>{n}</span>
              <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>{lb}</span>
            </div>
          ))}
        </div>
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Sinyal warga, bukan verifikasi resmi.</span>
      </div>
      {inconsistency ? <SystemNote kind="inconsistency" title={inconsistency.title} body={inconsistency.body} time={inconsistency.time} actionLabel={officer ? 'Tinjau laporan' : undefined} onAction={() => setSheet('merge')} /> : null}
      {latest ? (
        <section style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <SectionHead title="Informasi Resmi" aside={officialList.length > 1 ? officialList.length + ' update' : null} />
          {(officialOpen ? officialList : [latest]).map((o, i) => (
            <div key={i} className={officialOpen ? '' : 'sg-clamp3'}><OfficialNotice agency={o.agency} time={o.time} body={o.body} /></div>
          ))}
          {officialList.length > 1 || (latest.body || '').length > 150 ? (
            <div style={{ marginLeft: -12 }}><Button variant="text" trailingIcon={officialOpen ? 'expand_less' : 'expand_more'} onClick={() => setOfficialOpen(v => !v)}>{officialOpen ? 'Tutup' : officialList.length > 1 ? 'Lihat semua ' + officialList.length + ' update' : 'Baca selengkapnya'}</Button></div>
          ) : null}
        </section>
      ) : null}
      {d.ai ? (
        <div className={aiOpen ? '' : 'sg-clamp2'} onClick={() => setAiOpen(v => !v)} style={{ cursor: 'pointer' }}>
          <AISummaryCard summary={d.ai.summary} updatedText={d.ai.updated} basis={d.ai.basis} />
          {!aiOpen ? <div style={{ font: 'var(--type-label-l)', color: 'var(--brand-800)', marginTop: 6 }}>Baca selengkapnya</div> : null}
        </div>
      ) : null}
      {media.length ? (
        <section style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <SectionHead title="Foto" aside={d.mediaCount ? d.mediaCount + ' item' : null} />
          <div style={{ display: 'flex', gap: 8, overflowX: 'auto', margin: '0 -16px', padding: '0 16px', scrollbarWidth: 'none' }}>
            {media.map((m, i) => <MediaTile key={i} kind={m.kind} sensitive={m.sensitive} caption={m.caption} duration={m.duration} onOpen={() => onOpenMedia && onOpenMedia(i)} />)}
          </div>
        </section>
      ) : null}
      {missingText ? (
        <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '12px 14px', borderRadius: 12, background: 'var(--paper-2)', font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>
          <Icon name="schedule" size={18} color="var(--ink-3)" />
          <span style={{ textWrap: 'pretty' }}>{missingText}{!d.ai ? ' Ringkasan dibuat setelah ada minimal 3 laporan.' : ''}</span>
        </div>
      ) : null}
      {reportsInline && reportsList.length ? (
        <section style={{ display: 'flex', flexDirection: 'column' }}>
          <SectionHead title="Laporan warga" aside={d.reports + ' laporan'} />
          {reportRows(reportsList.slice(0, 2))}
        </section>
      ) : null}
      {!reportsInline || changes.length ? (
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, overflow: 'hidden' }}>
          {!reportsInline ? <DetailNavRow icon="description" label="Laporan warga" value={d.reports} onClick={() => setSheet('reports')} /> : null}
          {changes.length ? <DetailNavRow icon="history" label="Riwayat perubahan" value={changes.length + ' catatan'} divider={!reportsInline} onClick={() => setSheet('changes')} /> : null}
        </div>
      ) : null}
    </div>
  );

  const commentsPane = (
    <section style={{ display: 'flex', flexDirection: 'column' }}>
      <div style={{ display: 'flex', alignItems: 'flex-start', gap: 8, padding: '10px 12px', borderRadius: 12, background: 'var(--paper-2)', font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>
        <Icon name="gavel" size={16} color="var(--ink-3)" />
        <span style={{ flex: 1, textWrap: 'pretty' }}>Untuk tanya-jawab dan info tambahan. Tidak menambah jumlah laporan · maks 5/jam · tanpa tautan &amp; nomor HP.</span>
      </div>
      <div style={{ display: 'flex', gap: 4, marginTop: 8, marginLeft: -8 }}>
        <Button variant="text" onClick={() => setCommentSort('helpful')} style={{ color: commentSort === 'helpful' ? 'var(--brand-800)' : 'var(--ink-3)' }}>Paling membantu</Button>
        <Button variant="text" onClick={() => setCommentSort('newest')} style={{ color: commentSort === 'newest' ? 'var(--brand-800)' : 'var(--ink-3)' }}>Terbaru</Button>
      </div>
      {sortedComments.length ? sortedComments.map((cm, i) => (
        <React.Fragment key={cm.id}>
          {i > 0 ? <div style={{ height: 1, background: 'var(--line)', marginLeft: 44 }}></div> : null}
          <CommentItem {...cm} helpful={!!helpful[cm.id]} helpfulCount={(cm.helpfulCount || 0) + (helpful[cm.id] ? 1 : 0)}
            onHelpful={() => setHelpful(h => ({ ...h, [cm.id]: !h[cm.id] }))} onReport={() => setSheet('abuse')} />
        </React.Fragment>
      )) : <div style={{ padding: '24px 0', textAlign: 'center', font: 'var(--type-body-m)', color: 'var(--ink-3)' }}>Belum ada komentar.</div>}
      {commentsClosed ? (
        <div style={{ marginTop: 12 }}>
          <SystemNote kind="moderation" title="Komentar ditutup sementara" body="Komentar sedang ramai sehingga ditutup moderator untuk sementara. Laporan, konfirmasi, dan update resmi tetap berjalan. Komentar lama masih bisa dibaca." />
        </div>
      ) : null}
    </section>
  );

  const note = (icon, text) => (
    <div style={{ display: 'flex', gap: 6, alignItems: 'flex-start', font: 'var(--type-body-s)', color: 'var(--ink-3)' }}><Icon name={icon} size={16} /><span>{text}</span></div>
  );

  return (
    <div style={{ position: 'relative', width: 360, height: fullLength ? 'auto' : 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <style>{'.sg-clamp3 p,.sg-clamp2 p{display:-webkit-box;-webkit-box-orient:vertical;overflow:hidden}.sg-clamp3 p{-webkit-line-clamp:3}.sg-clamp2 p{-webkit-line-clamp:2}'}</style>
      <TopAppBar title={compact ? (
          <span style={{ display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
            <span style={{ overflow: 'hidden', textOverflow: 'ellipsis' }}>{d.title}</span>
            <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>{statusLabel + ' · ' + distance}</span>
          </span>) : 'Detail kejadian'} onBack={onBack || (() => {})} divider={scrollY > 4 && !pinned}
        actions={[{ icon: 'share', label: 'Bagikan' }, { icon: 'more_vert', label: 'Lainnya', onClick: () => setSheet('menu') }]} />
      {officer ? <OfficerModeBar agency={officer.agency} officer={officer.name} /> : null}
      {pinned ? (
        <div style={{ position: 'relative', zIndex: 3, padding: '8px 16px', background: 'var(--paper)', borderBottom: '1px solid var(--line)' }}>
          <DetailTabs tab={tab} onChange={selectTab} commentCount={comments.length} />
        </div>
      ) : null}
      <div ref={scrollRef} onScroll={e => setScrollY(e.currentTarget.scrollTop)} style={{ flex: 1, minHeight: 0, overflowY: fullLength ? 'visible' : 'auto', overflowX: 'hidden', scrollbarWidth: 'none', padding: '4px 16px 24px', display: 'flex', flexDirection: 'column', gap: 20 }}>
        {d.redirectFrom ? (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 2, padding: '12px 14px 4px', borderRadius: 12, background: 'var(--brand-50)', border: '1px solid var(--brand-100)' }}>
            <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', font: 'var(--type-body-s)', color: 'var(--ink-1)' }}>
              <Icon name="call_merge" size={20} color="var(--brand-800)" />
              <span><b style={{ fontWeight: 700 }}>{'“' + d.redirectFrom + '”'}</b> sudah digabung ke kejadian ini. Laporan dan konfirmasi dari kejadian itu ikut dipindahkan.</span>
            </div>
            <Button variant="text" onClick={() => setSheet('merge')}>Bukan kejadian yang sama?</Button>
          </div>
        ) : null}
        {adjustment ? <SystemNote kind="adjustment" title={adjustment.title} body={adjustment.body} time={adjustment.time} actionLabel="Kategori ini keliru" onAction={() => setSheet('category')} /> : null}
        <div ref={headRef} style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <CategoryGlyph category={cat} status={st} size={28} />
            <span style={{ font: 'var(--type-label-l)', color: 'var(--cat-' + catVar + '-ink)' }}>{catLabel}</span>
            <StatusChip status={st} />
          </div>
          <h2 style={{ margin: '4px 0 0', font: 'var(--type-headline-m)', color: 'var(--ink-1)', textWrap: 'pretty' }}>{d.title}</h2>
          <div style={{ display: 'flex', gap: 6, alignItems: 'flex-start', font: 'var(--type-body-s)', color: 'var(--ink-3)' }}><Icon name="location_on" size={16} /><span>{meta}</span></div>
        </div>
        {guidance ? <GuidanceBar text={guidance.text} source={guidance.source} /> : null}
        <div ref={tabsRef} style={{ visibility: pinned ? 'hidden' : 'visible' }}>
          <DetailTabs tab={tab} onChange={selectTab} commentCount={comments.length} />
        </div>
        {tab === 'info' ? infoPane : commentsPane}
      </div>
      {showComposer ? (
        <div style={{ background: 'var(--white)', borderTop: '1px solid var(--line)', padding: '8px 12px 12px', display: 'flex', flexDirection: 'column', gap: 6, flexShrink: 0 }}>
          {commentIssue || rateLimited ? (
            <div role="alert" style={{ display: 'flex', gap: 6, alignItems: 'flex-start', font: 'var(--type-body-s)', color: 'var(--error)' }}>
              <Icon name="error" size={16} />
              <span>{commentIssue || 'Batas 5 komentar per jam tercapai. Coba lagi nanti.'}</span>
            </div>
          ) : null}
          <TextArea value={draft} onChange={setDraft} rows={1} maxLength={280} placeholder="Info tambahan atau pertanyaan" />
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <button type="button" role="switch" aria-checked={anonComment} onClick={() => setAnonComment(a => !a)}
              style={{ flex: 1, minHeight: 48, display: 'flex', alignItems: 'center', gap: 8, border: 0, background: 'none', textAlign: 'left', cursor: 'pointer', font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>
              <Icon name={anonComment ? 'visibility_off' : 'person'} size={18} color="var(--brand-800)" />
              {anonComment ? 'Sebagai Anonim' : 'Sebagai Rina S.'}
            </button>
            <Button icon="send" disabled={draft.trim().length < 3 || !!commentIssue || rateLimited} onClick={postComment}>Kirim</Button>
          </div>
        </div>
      ) : (
        <div style={{ background: 'var(--white)', borderTop: '1px solid var(--line)', padding: '10px 16px 16px', display: 'flex', flexDirection: 'column', gap: 10, flexShrink: 0 }}>
          {officer ? note('shield_person', canChangeStatus ? 'Update dan perubahan status tercatat atas nama ' + officer.agency + '.' : catLabel + ' di luar kewenangan ' + officer.agency + '. Kamu masih bisa menulis update resmi.')
            : outside ? note('near_me', 'Hanya warga dalam radius 500 m yang bisa mengonfirmasi.') : null}
          {officer ? (
            <div style={{ display: 'flex', gap: 8 }}>
              <Button variant="secondary" disabled={!canChangeStatus} onClick={onChangeStatus}>Ubah status</Button>
              <Button fullWidth icon="edit_note" onClick={onWriteUpdate} style={{ flex: 1 }}>Update Resmi</Button>
            </div>
          ) : outside ? (
            <Button fullWidth variant={following ? 'tonal' : 'primary'} icon={following ? 'notifications_active' : 'notifications'} onClick={() => setFollowing(f => !f)}>{following ? 'Mengikuti' : 'Ikuti'}</Button>
          ) : (
            <div style={{ display: 'flex', gap: 8 }}>
              <Button variant={following ? 'tonal' : 'secondary'} icon={following ? 'notifications_active' : 'notifications'} onClick={() => setFollowing(f => !f)}>{following ? 'Diikuti' : 'Ikuti'}</Button>
              <Button fullWidth variant={confirmed ? 'tonal' : 'primary'} icon={confirmed ? 'check' : 'visibility'} onClick={() => setConfirmed(c => !c)} style={{ flex: 1 }}>{confirmed ? 'Sudah dikonfirmasi' : 'Saya lihat'}</Button>
            </div>
          )}
        </div>
      )}
      {sheet === 'menu' ? (
        <DetailSheet onDismiss={() => setSheet(null)}>
          <div role="menu" style={{ display: 'flex', flexDirection: 'column', margin: '0 -12px' }}>
            {menu.map(m => (
              <button key={m.label} type="button" role="menuitem" onClick={() => { setSheet(null); if (m.on) m.on(); }}
                style={{ minHeight: 52, display: 'flex', alignItems: 'center', gap: 14, padding: '0 12px', border: 0, background: 'none', cursor: 'pointer', textAlign: 'left', font: 'var(--type-body-l)', color: 'var(--ink-1)' }}>
                <Icon name={m.icon} size={22} color="var(--ink-2)" />{m.label}
              </button>
            ))}
          </div>
        </DetailSheet>
      ) : null}
      {sheet === 'guide' ? (
        <DetailSheet title="Cara SIGAP RI bekerja" onDismiss={() => setSheet(null)}>
          <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Informasi Resmi datang dari instansi. Ringkasan SIGAP AI dibuat otomatis dan bisa keliru. Laporan warga adalah sinyal, bukan bukti.</p>
          <Button fullWidth onClick={() => setSheet(null)}>Mengerti</Button>
        </DetailSheet>
      ) : null}
      {sheet === 'reports' ? (
        <DetailSheet title={'Laporan warga · ' + d.reports} onDismiss={() => setSheet(null)}>
          <div>{reportRows(reportsList)}</div>
        </DetailSheet>
      ) : null}
      {sheet === 'changes' ? (
        <DetailSheet title="Riwayat perubahan" onDismiss={() => setSheet(null)}>
          <div>{changes.map((ch, i) => <AuditItem key={i} {...ch} last={i === changes.length - 1} />)}</div>
        </DetailSheet>
      ) : null}
      {sheet === 'merge' ? (
        <ReasonSheet title="Laporan tidak cocok?" body="Laporan tentang kejadian yang sama digabung otomatis. Beri tahu kami jika penggabungan ini keliru — petugas akan memeriksa dan bisa memisahkannya."
          options={['Ini kejadian yang berbeda', 'Lokasinya terlalu jauh', 'Kategorinya salah', 'Ada laporan yang tidak relevan']} placeholder="Laporan mana yang tidak cocok?"
          confirmLabel="Kirim masukan" onCancel={() => setSheet(null)} onConfirm={() => { setSheet(null); setLocalToast('Terima kasih. Petugas akan memeriksa penggabungan ini.'); }} />
      ) : null}
      {sheet === 'category' ? (
        <ReasonSheet title="Kategori ini keliru?" body="Sistem menyesuaikan kategori dari lokasi, waktu, dan isi laporan. Beri tahu kategori yang menurutmu benar — petugas akan memeriksa."
          options={['Banjir', 'Kebakaran', 'Jalan tertutup', 'Longsor', 'Lainnya']} placeholder="Jelaskan singkat kalau perlu"
          confirmLabel="Kirim masukan" onCancel={() => setSheet(null)} onConfirm={() => { setSheet(null); setLocalToast('Terima kasih. Petugas akan memeriksa kategori kejadian ini.'); }} />
      ) : null}
      {sheet === 'abuse' ? (
        <ReasonSheet title="Laporkan penyalahgunaan" body="Laporan ini akan diperiksa moderator. Konten yang melanggar disembunyikan sementara selama pemeriksaan."
          options={['Tidak benar atau menyesatkan', 'Spam atau iklan', 'Menampilkan wajah korban atau anak', 'Kasar atau menyinggung']} placeholder="Tambahkan keterangan"
          confirmLabel="Laporkan" onCancel={() => setSheet(null)} onConfirm={() => { setSheet(null); setLocalToast('Laporan diterima. Moderator akan memeriksa dalam 2×24 jam kerja.'); }} />
      ) : null}
      {shownToast ? <div style={{ position: 'absolute', left: 12, right: 12, bottom: 132, zIndex: 14 }}><Snackbar message={shownToast} /></div> : null}
    </div>
  );
}
Object.assign(window, { DetailScreen, DetailTabs, DetailNavRow, DetailSheet, SectionHead, SignalRow, ReasonSheet });
