Incident summary as a list row (bottom-sheet lists, offline cache) or a card — one item per Incident, never per report.

```jsx
<IncidentCard category="flood" status="active" title="Banjir · Jl. Jatinegara Barat" subtitle="Kampung Melayu · 350 m" reports={23} official="BPBD DKI Jakarta" />
<IncidentCard variant="card" category="fire" status="active" title="Kebakaran rumah tinggal" subtitle="Jl. Tegalan, Palmeriam" confirmations={8} reports={9} />
```

Offline lists: put distance + direction + age in the title ("Banjir · 800 m ke utara · 2 jam lalu").
