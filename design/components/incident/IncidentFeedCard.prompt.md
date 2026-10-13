Rich Incident card for the Feed — one card per Incident (never per report), with the AI summary snippet and inline confirm/comment actions.

```jsx
<IncidentFeedCard category="flood" status="active" title="Banjir di Jl. Jatinegara Barat" area="Kampung Melayu"
  distance="350 m" age="25 mnt lalu" reports={23} confirmations={18} comments={7} official="BPBD DKI Jakarta"
  summary="Genangan 50–70 cm…" summaryUpdated="diperbarui 6 menit lalu" media={[{}, { kind: 'video' }, { sensitive: true }]} />
```

Use `IncidentCard` (row) for dense lists inside sheets, this card for the Feed. Confirm is only enabled for users inside the radius.

The root carries `flex-shrink: 0` on purpose: the card clips its own corners with `overflow: hidden`, which would otherwise let a flex column shrink it below its content height. Do not remove it.
