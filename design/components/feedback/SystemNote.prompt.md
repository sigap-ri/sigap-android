Neutral note explaining a machine decision — category adjusted by matching, reports that disagree, or an automatic merge.

```jsx
<SystemNote kind="adjustment" title="Kategori disesuaikan menjadi Banjir" body="Kamu memilih Lainnya. Lokasi dan isi laporan lebih cocok dengan kejadian banjir di sekitarnya." time="17.14" actionLabel="Ini keliru" onAction={dispute} />
<SystemNote kind="inconsistency" title="Laporan belum sejalan soal lokasi" body="Beberapa laporan menyebut Jl. Jatinegara Barat, sebagian menyebut Kampung Pulo. Petugas sedang meninjau." />
```

Never colour this red or amber, and never attach it to one citizen's report — inconsistency belongs to the Incident, not to a person.
