function CameraScreen({ onCancel, onCaptured, allowVideo = false, photoCount = 1 }) {
  const { Icon, IconButton, Snackbar } = window.SIGAPRIDesignSystem_796cd8;
  const [mode, setMode] = React.useState('photo');
  const [rec, setRec] = React.useState(0);
  React.useEffect(() => {
    if (rec === 0) return;
    if (rec >= 30) { setRec(0); return; }
    const t = setTimeout(() => setRec(r => r + 1), 300);
    return () => clearTimeout(t);
  }, [rec]);
  const recording = rec > 0;
  return (
    <div style={{ position: 'relative', width: 360, height: 800, overflow: 'hidden', background: '#0B0F15', display: 'flex', flexDirection: 'column' }}>
      <div style={{ position: 'absolute', inset: 0, background: 'repeating-linear-gradient(135deg,#171E27 0 14px,#1C242F 14px 28px)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
        <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 8, color: '#5E6673' }}>
          <Icon name="photo_camera" size={44} />
          <span style={{ font: 'var(--type-body-s)' }}>Pratinjau kamera</span>
        </div>
      </div>
      <div style={{ position: 'relative', zIndex: 2, display: 'flex', alignItems: 'center', gap: 4, padding: '8px 4px' }}>
        <IconButton icon="close" label="Tutup kamera" onClick={onCancel} color="#FFFFFF" />
        <span style={{ flex: 1, display: 'flex', justifyContent: 'center' }}>
          {recording ? (
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, height: 28, padding: '0 12px', borderRadius: 999, background: 'var(--cat-fire)', color: '#fff', font: 'var(--type-label-m)' }}>
              <span style={{ width: 8, height: 8, borderRadius: '50%', background: '#fff' }}></span>{'0:' + String(rec).padStart(2, '0')} / 0:30
            </span>
          ) : (
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, height: 28, padding: '0 12px', borderRadius: 999, background: 'rgba(255,255,255,.14)', color: '#fff', font: 'var(--type-label-m)' }}>
              <Icon name="gps_fixed" size={14} />Lokasi & waktu ikut tersimpan
            </span>
          )}
        </span>
        <IconButton icon="flash_off" label="Lampu kilat" color="#FFFFFF" />
      </div>
      <div style={{ flex: 1 }}></div>
      <div style={{ position: 'relative', zIndex: 2, display: 'flex', flexDirection: 'column', gap: 14, padding: '16px 20px 20px', background: 'linear-gradient(to top, rgba(11,15,21,.92), rgba(11,15,21,0))' }}>
        <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '10px 12px', borderRadius: 12, background: 'rgba(255,255,255,.12)', color: '#fff', font: 'var(--type-body-s)' }}>
          <Icon name="privacy_tip" size={18} />
          <span>Hindari menampilkan wajah korban atau anak. Jangan mendekat ke lokasi berbahaya hanya untuk mengambil gambar.</span>
        </div>
        {allowVideo ? (
          <div style={{ display: 'flex', gap: 8, justifyContent: 'center' }}>
            {[['photo', 'Foto'], ['video', 'Video maks 30 detik']].map(m => (
              <button key={m[0]} type="button" onClick={() => { setMode(m[0]); setRec(0); }}
                style={{ minHeight: 48, padding: '0 14px', border: 0, background: 'none', color: mode === m[0] ? '#fff' : 'rgba(255,255,255,.62)', font: mode === m[0] ? 'var(--type-label-l)' : 'var(--type-body-m)', cursor: 'pointer' }}>{m[1]}</button>
            ))}
          </div>
        ) : (
          <span style={{ alignSelf: 'center', minHeight: 48, display: 'inline-flex', alignItems: 'center', font: 'var(--type-label-l)', color: '#fff' }}>{'Foto ' + photoCount + ' dari 3'}</span>
        )}
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
          <IconButton icon="photo_library" label="Pilih dari galeri" color="#FFFFFF" onClick={onCaptured} />
          <button type="button" aria-label={mode === 'video' ? (recording ? 'Hentikan rekaman' : 'Mulai merekam') : 'Ambil foto'}
            onClick={() => { if (mode === 'video') { recording ? (setRec(0), onCaptured && onCaptured()) : setRec(1); } else onCaptured && onCaptured(); }}
            style={{ width: 72, height: 72, borderRadius: '50%', border: '4px solid #fff', background: mode === 'video' ? 'var(--cat-fire)' : 'rgba(255,255,255,.22)', display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer' }}>
            {mode === 'video' ? <span style={{ width: recording ? 22 : 30, height: recording ? 22 : 30, borderRadius: recording ? 4 : '50%', background: '#fff' }}></span> : <span style={{ width: 54, height: 54, borderRadius: '50%', background: '#fff' }}></span>}
          </button>
          <IconButton icon="cameraswitch" label="Ganti kamera" color="#FFFFFF" />
        </div>
      </div>
    </div>
  );
}

function PhotoViewer({ index = 0, onClose }) {
  const { Icon, IconButton, Button } = window.SIGAPRIDesignSystem_796cd8;
  const items = window.SIGAP_T5.gallery.items;
  const [i, setI] = React.useState(index);
  const [revealed, setRevealed] = React.useState({});
  const it = items[i];
  const hidden = it.sensitive && !revealed[i];
  return (
    <div style={{ position: 'relative', width: 360, height: 800, overflow: 'hidden', background: '#0B0F15', display: 'flex', flexDirection: 'column' }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 4, padding: '8px 4px', flexShrink: 0 }}>
        <IconButton icon="arrow_back" label="Kembali" onClick={onClose} color="#FFFFFF" />
        <span style={{ flex: 1, font: 'var(--type-title-s)', color: '#fff' }}>{(i + 1) + ' dari ' + items.length}</span>
        <IconButton icon="flag" label="Laporkan penyalahgunaan" color="#FFFFFF" />
        <IconButton icon="download" label="Simpan ke galeri" color="#FFFFFF" />
      </div>
      <div style={{ flex: 1, minHeight: 0, position: 'relative', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
        <div style={{ position: 'absolute', inset: 0, background: hidden ? 'repeating-linear-gradient(135deg,#2B3442 0 12px,#323C4B 12px 24px)' : 'repeating-linear-gradient(135deg,#1A222D 0 16px,#202935 16px 32px)' }}></div>
        {hidden ? (
          <div style={{ position: 'relative', display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 12, padding: 32, textAlign: 'center', color: '#fff' }}>
            <Icon name="visibility_off" size={34} />
            <span style={{ font: 'var(--type-title-m)' }}>Konten sensitif</span>
            <span style={{ font: 'var(--type-body-m)', color: 'rgba(255,255,255,.78)', textWrap: 'pretty' }}>Foto ini ditandai berisi kondisi korban. Ketuk untuk melihat.</span>
            <Button onClick={() => setRevealed(r => ({ ...r, [i]: true }))}>Tampilkan foto</Button>
          </div>
        ) : (
          <div style={{ position: 'relative', display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 8, color: '#5E6673' }}>
            <Icon name={it.kind === 'video' ? 'videocam' : 'image'} size={44} />
            <span style={{ font: 'var(--type-body-s)' }}>{it.kind === 'video' ? 'Video ' + it.duration : 'Foto'}</span>
          </div>
        )}
        {i > 0 ? <div style={{ position: 'absolute', left: 4, top: '50%', transform: 'translateY(-50%)' }}><IconButton icon="chevron_left" label="Sebelumnya" variant="standard" color="#FFFFFF" onClick={() => setI(i - 1)} /></div> : null}
        {i < items.length - 1 ? <div style={{ position: 'absolute', right: 4, top: '50%', transform: 'translateY(-50%)' }}><IconButton icon="chevron_right" label="Berikutnya" variant="standard" color="#FFFFFF" onClick={() => setI(i + 1)} /></div> : null}
      </div>
      <div style={{ flexShrink: 0, padding: '14px 16px 16px', display: 'flex', flexDirection: 'column', gap: 10 }}>
        <span style={{ font: 'var(--type-body-m)', color: '#fff' }}>{it.caption}</span>
        <span style={{ font: 'var(--type-body-s)', color: 'rgba(255,255,255,.66)' }}>Banjir di Jl. Jatinegara Barat · Kampung Melayu</span>
        <div style={{ display: 'flex', gap: 6, overflowX: 'auto', scrollbarWidth: 'none', paddingTop: 2 }}>
          {items.map((m, n) => (
            <button key={n} type="button" aria-label={'Lihat item ' + (n + 1)} onClick={() => setI(n)}
              style={{ width: 52, height: 52, flexShrink: 0, borderRadius: 8, border: n === i ? '2px solid #fff' : '2px solid transparent', padding: 0, background: m.sensitive ? 'repeating-linear-gradient(135deg,#2B3442 0 6px,#323C4B 6px 12px)' : 'repeating-linear-gradient(135deg,#1A222D 0 8px,#202935 8px 16px)', color: 'rgba(255,255,255,.6)', display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer' }}>
              <Icon name={m.sensitive ? 'visibility_off' : (m.kind === 'video' ? 'play_arrow' : 'image')} size={18} />
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}
Object.assign(window, { CameraScreen, PhotoViewer });
