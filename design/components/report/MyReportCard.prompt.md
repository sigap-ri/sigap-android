Card for one report in "Laporan Saya" — status stepper for the text, separate progress rows for each media file, and the merge outcome.

```jsx
<MyReportCard category="flood" place="Jl. Kemanggisan Raya" reportedAt="17.12" step={0}
  media={[{ kind: 'photo', name: 'Foto 1', state: 'waiting' }]} />
<MyReportCard category="flood" place="Jl. Kemanggisan Ilir" reportedAt="14.05" sentAt="14.20" step={3}
  incidentTitle="Banjir Jalan Kemanggisan Raya" outcomeDetail="Bersama 14 laporan warga lain" />
```
