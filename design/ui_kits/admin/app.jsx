function AdminApp() {
  const { Snackbar } = window.SIGAPRIDesignSystem_796cd8;
  const D = window.SIGAP_ADMIN;
  const [roleKey, setRoleKey] = React.useState('moderator');
  const role = D.roles.find(r => r.key === roleKey);
  const [section, setSection] = React.useState(role.sections[0]);
  const [content, setContent] = React.useState(D.content);
  const [related, setRelated] = React.useState(D.related);
  const [disputes, setDisputes] = React.useState(D.disputes);
  const [accounts, setAccounts] = React.useState(D.accounts);
  const [audit, setAudit] = React.useState(D.audit);
  const [appeals, setAppeals] = React.useState(D.appeals);
  const [incidents, setIncidents] = React.useState(D.incidents);
  const [signedIn, setSignedIn] = React.useState(false);
  const [toast, setToast] = React.useState(null);
  React.useEffect(() => { if (!toast) return; const t = setTimeout(() => setToast(null), 3200); return () => clearTimeout(t); }, [toast]);
  const now = () => { const d = new Date(); return String(d.getHours()).padStart(2, '0') + '.' + String(d.getMinutes()).padStart(2, '0'); };
  const log = (actorType, action, target, reason) => setAudit(a => [{ id: 'n' + a.length + Date.now(), time: now(), actorType, actor: role.org === 'Tim SIGAP RI' ? role.name + ' · ' + role.title : role.org + ' · ' + role.name, action, target, reason, fresh: true }].concat(a));
  const switchRole = k => { setRoleKey(k); setSection(D.roles.find(r => r.key === k).sections[0]); };
  const scopedRelated = role.scope ? related.filter(r => role.scope.indexOf(r.category) !== -1) : related;
  const counts = { appeals: appeals.length, controls: incidents.filter(i => i.surge && i.open).length, content: content.length, related: scopedRelated.length, disputes: disputes.length, accounts: accounts.length };

  const decideContent = (item, k, reason) => {
    setContent(list => list.filter(i => i.id !== item.id));
    const label = { restore: 'Konten ditampilkan lagi', remove: 'Konten dihapus', remove_warn: 'Konten dihapus + peringatan akun' }[k];
    log('moderator', label, (item.type === 'comment' ? 'Komentar · ' : 'Laporan · ') + item.incident, reason);
    setToast(label + '. Pelapor dan pembuat konten diberi tahu.');
  };
  const decideRelated = (item, k, reason) => {
    setRelated(list => list.filter(i => i.id !== item.id));
    log('instansi', k === 'merge' ? 'Laporan digabung manual' : 'Laporan dibiarkan terpisah', item.place + ' → ' + item.incident, reason);
    setToast(k === 'merge' ? 'Laporan digabung ke ' + item.incident + '.' : 'Laporan tetap kejadian sendiri.');
  };
  const decideDispute = (item, k, reason) => {
    setDisputes(list => list.filter(i => i.id !== item.id));
    log('instansi', k === 'keep' ? 'Kategori ' + ADMIN_CAT[item.canonical] + ' dipertahankan' : 'Kategori kanonik ' + ADMIN_CAT[item.canonical] + ' → ' + ADMIN_CAT[item.suggested], item.subject, reason);
    setToast(k === 'keep' ? 'Kategori dipertahankan. Pembantah diberi tahu.' : 'Kategori diubah. Pencocokan dijalankan ulang.');
  };
  const approve = (item, extra) => {
    const at = 'Hari ini, ' + now();
    const second = item.approvals.length >= 1;
    if (second) setAccounts(list => list.filter(i => i.id !== item.id));
    else setAccounts(list => list.map(i => i.id === item.id ? { ...i, phoneCheck: i.phoneCheck || { ...extra.phone, at: at }, approvals: i.approvals.concat([{ by: role.name, at: at }]) } : i));
    log('admin', second ? 'Persetujuan 2 dari 2 · akun aktif' : 'Persetujuan 1 dari 2', 'Pengajuan ' + item.agency + ' · ' + item.applicant, second ? 'Disetujui dua admin berbeda' : 'Dokumen dan nomor resmi dikonfirmasi');
    setToast(second ? 'Akun ' + item.agency + ' aktif. Pemohon diberi tahu.' : 'Persetujuan pertama tercatat. Menunggu admin lain.');
  };
  const reject = (item, reason) => {
    setAccounts(list => list.filter(i => i.id !== item.id));
    log('admin', 'Pengajuan ditolak', 'Pengajuan ' + item.agency + ' · ' + item.applicant, reason);
    setToast('Pengajuan ditolak. Pemohon diberi tahu alasannya.');
  };

  const decideAppeal = (item, k, reason) => {
    setAppeals(list => list.filter(i => i.id !== item.id));
    log('moderator', k === 'accept' ? 'Banding diterima · konten ditampilkan lagi' : 'Banding ditolak', (item.type === 'comment' ? 'Komentar · ' : 'Laporan · ') + item.incident, reason);
    setToast(k === 'accept' ? 'Banding diterima. Konten tampil lagi.' : 'Banding ditolak. Pembuat konten diberi tahu.');
  };
  const toggleComments = (item, open, reason) => {
    setIncidents(list => list.map(i => i.id === item.id ? { ...i, open: open, surge: open ? i.surge : false, closedBy: role.name, closedAt: 'Hari ini, ' + now(), closedReason: reason } : i));
    log('moderator', open ? 'Komentar dibuka lagi' : 'Komentar ditutup sementara (6 jam)', item.title, reason);
    setToast(open ? 'Komentar dibuka lagi.' : 'Komentar ditutup sementara. Laporan tetap berjalan.');
  };
  if (!signedIn) return <AdminLogin onDone={() => setSignedIn(true)} />;

  let page = null;
  if (section === 'appeals') page = <AppealsQueue key="p" items={appeals} me={role} onDecide={decideAppeal} />;
  else if (section === 'controls') page = <CommentControls key="k" items={incidents} onToggle={toggleComments} />;
  else if (section === 'content') page = <ContentQueue key="c" items={content} onDecide={decideContent} />;
  else if (section === 'related') page = <RelatedQueue key="r" items={scopedRelated} onDecide={decideRelated} />;
  else if (section === 'disputes') page = <DisputesQueue key="d" items={disputes} outOfScope={D.disputesOutOfScope} onDecide={decideDispute} />;
  else if (section === 'accounts') page = <AccountsQueue key="a" items={accounts} me={role} onApprove={approve} onReject={reject} />;
  else page = <AuditLog key={'l' + roleKey} entries={audit} role={role} />;

  return (
    <div className="adm-root">
      <AdminSidebar role={role} roles={D.roles} section={section} counts={counts} onSection={setSection} onRole={switchRole} />
      <main className="adm-main" style={{ minWidth: 0 }}>{page}</main>
      {toast ? <div style={{ position: 'fixed', left: '50%', bottom: 24, transform: 'translateX(-50%)', width: 'min(460px, calc(100vw - 32px))', zIndex: 30 }}><Snackbar message={toast} /></div> : null}
    </div>
  );
}
Object.assign(window, { AdminApp });
const __sigapAdminRoot = document.body && document.body.getAttribute('data-sigap-board') === 'admin' ? document.getElementById('root') : null;
if (__sigapAdminRoot) ReactDOM.createRoot(__sigapAdminRoot).render(<AdminApp />);
