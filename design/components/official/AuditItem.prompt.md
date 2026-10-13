Timeline row for the Incident change log — who changed what, when, and why.

```jsx
<AuditItem kind="status" official actor="BPBD DKI Jakarta · Andi P." action="Status diubah Berlangsung → Mereda" reason="Air mulai surut" time="17.10" />
<AuditItem kind="merge" actor="Sistem SIGAP" action="3 laporan digabung ke kejadian ini" time="14.48" last />
```

Status changes always carry a reason; render them in reverse-chronological order.
