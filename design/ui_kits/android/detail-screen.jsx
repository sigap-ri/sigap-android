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

function DetailScreen({ outside = false, fullLength = false, onBack, data, officer, extraOfficial = [], extraChanges = [], toast, tip = false, initialSheet = null, inconsistency, adjustment, focusComments = false, commentsClosed = false, onOpenMedia, onWriteUpdate, onChangeStatus, onSplit, statusOverride }) {
  const { TopAppBar, CategoryGlyph, StatusChip, Icon, OfficialNotice, AISummaryCard, MediaTile, ReportItem, Button, OfficerModeBar, EmptyState, Snackbar, GuidanceBar, AuditItem, SystemNote, CommentItem, TextArea, Switch } = window.SIGAPRIDesignSystem_796cd8;
  const T4 = window.SIGAP_T4;
  const d = data || window.SIGAP_DATA.detail;
  const cat = d.category || 'flood';
  const st = statusOverride || d.status || 'active';
  const catLabel = window.SIGAP_CATEGORY_LABELS[cat];
  const catVar = cat === 'landslide' ? 'slide' : cat;
  const officialList = extraOfficial.concat(d.official);
  const guidance = d.guidance !== undefined ? d.guidance : (data ? null : T4.guidance);
  const changes = extraChanges.concat(d.changes || (data ? [] : T4.changes));
  const [confirmed, setConfirmed] = React.useState(false);
  const [following, setFollowing] = React.useState(false);
  const [scrolled, setScrolled] = React.useState(false);
  const [sheet, setSheet] = React.useState(initialSheet);
  const [localToast, setLocalToast] = React.useState(null);
  const [showLog, setShowLog] = React.useState(false);
  const [showTip, setShowTip] = React.useState(tip);
  const [comments, setComments] = React.useState(() => (window.SIGAP_T7 ? window.SIGAP_T7.comments : []));
  const [draft, setDraft] = React.useState('');
  const [anonComment, setAnonComment] = React.useState(true);
  const [helpful, setHelpful] = React.useState({});
  const [commentSort, setCommentSort] = React.useState('helpful');
  const commentsRef = React.useRef(null);
  const scrollRef = React.useRef(null);
  React.useEffect(() => { if (!localToast) return; const t = setTimeout(() => setLocalToast(null), 3500); return () => clearTimeout(t); }, [localToast]);
  React.useEffect(() => {
    if (!focusComments) return;
    const t = setTimeout(() => {
      const c = commentsRef.current, s = scrollRef.current;
      if (c && s) s.scrollTop += c.getBoundingClientRect().top - s.getBoundingClientRect().top - 12;
    }, 60);
    return () => clearTimeout(t);
  }, [focusComments]);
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
  const logList = showLog ? changes : changes.slice(0, 2);
  const canChangeStatus = !officer || !officer.scope || officer.scope.indexOf(cat) !== -1;
  return (
    <div style={{ position: 'relative', width: 360, height: fullLength ? 'auto' : 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <TopAppBar title="Detail kejadian" onBack={onBack || (() => {})} divider={scrolled} actions={[{ icon: 'share', label: 'Bagikan' }, { icon: 'more_vert', label: 'Lainnya' }]} />
      {officer ? <OfficerModeBar agency={officer.agency} officer={officer.name} /> : null}
      <div ref={scrollRef} onScroll={e => setScrolled(e.currentTarget.scrollTop > 4)} style={{ flex: 1, minHeight: 0, overflowY: fullLength ? 'visible' : 'auto', overflowX: 'hidden', scrollbarWidth: 'none', padding: '4px 16px 24px', display: 'flex', flexDirection: 'column', gap: 24 }}>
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
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <CategoryGlyph category={cat} status={st} size={28} />
            <span style={{ font: 'var(--type-label-l)', color: 'var(--cat-' + catVar + '-ink)' }}>{catLabel}</span>
            <StatusChip status={st} />
          </div>
          <h2 style={{ margin: '4px 0 0', font: 'var(--type-headline-m)', color: 'var(--ink-1)', textWrap: 'pretty' }}>{d.title}</h2>
          <div style={{ display: 'flex', gap: 6, alignItems: 'flex-start', font: 'var(--type-body-m)', color: 'var(--ink-2)' }}><Icon name="location_on" size={18} />{d.area}</div>
          <div style={{ display: 'flex', gap: 6, alignItems: 'center', font: 'var(--type-body-s)', color: 'var(--ink-3)' }}><Icon name="schedule" size={16} />{d.time}</div>
        </div>
        {guidance ? <GuidanceBar text={guidance.text} source={guidance.source} /> : null}
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: '4px 16px 12px' }}>
          <SignalRow icon="description" strong={d.reports + ' laporan warga'} rest=" digabung jadi satu kejadian" />
          <div style={{ height: 1, background: 'var(--line)' }}></div>
          {conf > 0 ? <SignalRow icon="groups" strong={conf + ' orang'} rest=" di sekitar lokasi mengonfirmasi" /> : <SignalRow icon="groups" strong="Belum ada konfirmasi" rest=" dari warga sekitar" />}
          <div style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', paddingLeft: 34 }}>Konfirmasi adalah sinyal dari warga, bukan verifikasi resmi.</div>
        </div>
        {inconsistency ? <SystemNote kind="inconsistency" title={inconsistency.title} body={inconsistency.body} time={inconsistency.time} actionLabel={officer ? 'Tinjau laporan' : undefined} onAction={() => setSheet('merge')} /> : null}
        {showTip ? (
          <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '12px 4px 12px 14px', borderRadius: 12, background: 'var(--brand-50)', border: '1px solid var(--brand-100)' }}>
            <Icon name="lightbulb" size={20} color="var(--brand-800)" />
            <span style={{ flex: 1, font: 'var(--type-body-s)', color: 'var(--ink-1)', textWrap: 'pretty' }}>
              <b style={{ fontWeight: 700 }}>Cara membaca halaman ini:</b> Informasi Resmi datang dari instansi. Ringkasan SIGAP AI dibuat otomatis dan bisa keliru. Laporan warga adalah sinyal, bukan bukti.
            </span>
            <button type="button" onClick={() => setShowTip(false)} aria-label="Tutup petunjuk" style={{ width: 48, height: 48, flexShrink: 0, border: 0, background: 'none', borderRadius: '50%', color: 'var(--ink-2)', cursor: 'pointer' }}><Icon name="close" size={18} /></button>
          </div>
        ) : null}
        <section style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <SectionHead title="Informasi Resmi" aside="Dari instansi" />
          {officialList.length ? officialList.map((o, i) => <OfficialNotice key={i} agency={o.agency} time={o.time} body={o.body} />) : <EmptyState layout="inline" icon="account_balance" title="Belum ada informasi resmi" body="Akan tampil di sini saat instansi memberi update." />}
        </section>
        {d.ai ? <AISummaryCard summary={d.ai.summary} updatedText={d.ai.updated} basis={d.ai.basis} /> : <EmptyState layout="inline" icon="auto_awesome" title="Ringkasan SIGAP AI belum tersedia" body="Ringkasan dibuat setelah ada minimal 3 laporan." />}
        <section style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <SectionHead title="Foto & video" aside={d.mediaCount ? d.mediaCount + ' item' : null} />
          {d.media.length ? (
          <div style={{ display: 'flex', gap: 8, overflowX: 'auto', margin: '0 -16px', padding: '0 16px', scrollbarWidth: 'none' }}>
            {d.media.map((m, i) => <MediaTile key={i} kind={m.kind} sensitive={m.sensitive} caption={m.caption} duration={m.duration} onOpen={() => onOpenMedia && onOpenMedia(i)} />)}
          </div>) : <EmptyState layout="inline" icon="image" title="Belum ada foto atau video" />}
        </section>
        <section style={{ display: 'flex', flexDirection: 'column' }}>
          <SectionHead title="Laporan warga" aside={d.reports + ' laporan'} />
          {d.reportsList.map((r, i) => (
            <React.Fragment key={i}>
              {i > 0 ? <div style={{ height: 1, background: 'var(--line)', marginLeft: 48 }}></div> : null}
              <ReportItem {...r} onReport={() => setSheet('abuse')} />
            </React.Fragment>
          ))}
          {d.reports > d.reportsList.length ? <div><Button variant="text" trailingIcon="chevron_right" style={{ marginLeft: -12 }}>{'Lihat semua ' + d.reports + ' laporan'}</Button></div> : null}
        </section>
        <section ref={commentsRef} style={{ display: 'flex', flexDirection: 'column' }}>
          <SectionHead title="Komentar" aside={comments.length + ' komentar'} />
          <div style={{ display: 'flex', alignItems: 'center', gap: 6, marginTop: 2 }}>
            <Icon name="chat_bubble" size={16} color="var(--ink-3)" />
            <span style={{ flex: 1, font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Untuk tanya-jawab dan info tambahan. Tidak menambah jumlah laporan.</span>
          </div>
          <div style={{ display: 'flex', gap: 4, marginTop: 4, marginLeft: -8 }}>
            <Button variant="text" onClick={() => setCommentSort('helpful')} style={{ color: commentSort === 'helpful' ? 'var(--brand-800)' : 'var(--ink-3)' }}>Paling membantu</Button>
            <Button variant="text" onClick={() => setCommentSort('newest')} style={{ color: commentSort === 'newest' ? 'var(--brand-800)' : 'var(--ink-3)' }}>Terbaru</Button>
          </div>
          {sortedComments.map((cm, i) => (
            <React.Fragment key={cm.id}>
              {i > 0 ? <div style={{ height: 1, background: 'var(--line)', marginLeft: 44 }}></div> : null}
              <CommentItem {...cm} helpful={!!helpful[cm.id]} helpfulCount={(cm.helpfulCount || 0) + (helpful[cm.id] ? 1 : 0)}
                onHelpful={() => setHelpful(h => ({ ...h, [cm.id]: !h[cm.id] }))} onReport={() => setSheet('abuse')} />
            </React.Fragment>
          ))}
          {commentsClosed ? (
            <div style={{ marginTop: 12 }}>
              <SystemNote kind="moderation" title="Komentar ditutup sementara" body="Komentar sedang ramai sehingga ditutup moderator untuk sementara. Laporan, konfirmasi, dan update resmi tetap berjalan. Komentar lama masih bisa dibaca." />
            </div>
          ) : (
          <div style={{ marginTop: 12, background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: 12, display: 'flex', flexDirection: 'column', gap: 10 }}>
            <TextArea value={draft} onChange={setDraft} rows={2} maxLength={280} placeholder="Tulis info tambahan atau pertanyaan" helper="Jangan bagikan alamat lengkap atau nomor HP orang lain." />
            {commentIssue || rateLimited ? (
              <div role="alert" style={{ display: 'flex', gap: 6, alignItems: 'flex-start', font: 'var(--type-body-s)', color: 'var(--error)' }}>
                <Icon name="error" size={16} />
                <span>{commentIssue || 'Batas 5 komentar per jam tercapai. Coba lagi nanti.'}</span>
              </div>
            ) : null}
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <button type="button" role="switch" aria-checked={anonComment} onClick={() => setAnonComment(a => !a)}
                style={{ flex: 1, minHeight: 48, display: 'flex', alignItems: 'center', gap: 8, border: 0, background: 'none', textAlign: 'left', cursor: 'pointer', font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>
                <Icon name={anonComment ? 'visibility_off' : 'person'} size={18} color="var(--brand-800)" />
                {anonComment ? 'Sebagai Anonim' : 'Sebagai Rina S.'}
              </button>
              <Button icon="send" disabled={draft.trim().length < 3 || !!commentIssue || rateLimited} onClick={postComment}>Kirim</Button>
            </div>
            <div style={{ display: 'flex', gap: 6, alignItems: 'flex-start', font: 'var(--type-body-s)', color: 'var(--ink-3)', borderTop: '1px solid var(--line)', paddingTop: 10 }}>
              <Icon name="gavel" size={16} />
              <span style={{ textWrap: 'pretty' }}>Akun dengan nomor HP terdaftar · maks 5 komentar per jam · tanpa tautan atau nomor HP · disembunyikan otomatis setelah 3 laporan warga.</span>
            </div>
          </div>
          )}
        </section>
        {changes.length ? (
          <section style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            <SectionHead title="Riwayat perubahan" aside={changes.length + ' catatan'} />
            <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: 16 }}>
              {logList.map((ch, i) => <AuditItem key={i} {...ch} last={i === logList.length - 1} />)}
            </div>
            {changes.length > 2 ? <div style={{ marginLeft: -12 }}><Button variant="text" trailingIcon={showLog ? 'expand_less' : 'expand_more'} onClick={() => setShowLog(v => !v)}>{showLog ? 'Sembunyikan riwayat' : 'Lihat semua ' + changes.length + ' catatan'}</Button></div> : null}
          </section>
        ) : null}
        {!officer && !d.redirectFrom ? (
          <div style={{ marginLeft: -12 }}><Button variant="text" icon="call_split" onClick={() => setSheet('merge')}>Ada laporan yang tidak cocok?</Button></div>
        ) : null}
      </div>
      <div style={{ background: 'var(--white)', borderTop: '1px solid var(--line)', padding: '10px 16px 16px', display: 'flex', flexDirection: 'column', gap: 10, flexShrink: 0 }}>
        <div style={{ display: 'flex', gap: 6, alignItems: 'flex-start', font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>
          <Icon name={officer ? 'shield_person' : 'near_me'} size={16} />
          <span>{officer ? (canChangeStatus ? 'Update dan perubahan status tercatat atas nama ' + officer.agency + '.' : catLabel + ' di luar kewenangan ' + officer.agency + '. Kamu masih bisa menulis update resmi.') : outside ? 'Kamu berada 4,2 km dari lokasi. Hanya warga dalam radius 500 m yang bisa mengonfirmasi.' : 'Kamu berada 250 m dari lokasi.'}</span>
        </div>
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
            <Button fullWidth variant={confirmed ? 'tonal' : 'primary'} icon={confirmed ? 'check' : 'visibility'} onClick={() => setConfirmed(c => !c)} style={{ flex: 1 }}>{confirmed ? 'Sudah dikonfirmasi' : 'Saya melihat ini'}</Button>
          </div>
        )}
      </div>
      {officer && onSplit ? <div style={{ position: 'absolute', right: 16, bottom: 148, zIndex: 9 }}><Button variant="tonal" icon="call_split" onClick={onSplit}>Pisahkan laporan</Button></div> : null}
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
          confirmLabel="Laporkan" onCancel={() => setSheet(null)} onConfirm={() => { setSheet(null); setLocalToast('Laporan diterima. Moderator akan memeriksa dalam 1×24 jam.'); }} />
      ) : null}
      {shownToast ? <div style={{ position: 'absolute', left: 12, right: 12, bottom: 132, zIndex: 14 }}><Snackbar message={shownToast} /></div> : null}
    </div>
  );
}
Object.assign(window, { DetailScreen, SectionHead, SignalRow, ReasonSheet });
