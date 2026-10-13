Incident status label — shows lifecycle state with a glyph that mirrors the pin style. "Berlangsung" uses the brand live/broadcast glyph (`assets/icon-live.png`, inlined as a CSS mask so it inherits the chip's text color); the others use outline / faded dots and a check.

```jsx
<StatusChip status="monitoring" meta="diperbarui 3 jam lalu" />
<StatusChip status="single_report" />
```

Labels: Belum terkonfirmasi · Berlangsung · Mereda · Selesai. Never write "Terverifikasi".
