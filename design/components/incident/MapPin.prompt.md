Map marker for one Incident — tip anchored at (x, y); style encodes status, color+icon encodes category, badge counts merged reports.

```jsx
<MapPin category="flood" status="active" count={23} x={158} y={300} />
<MapPin category="road" status="single_report" x={300} y={330} />
<MapPin category="flood" status="monitoring" label="Mereda · 3 jam lalu" x={190} y={175} />
```

RESOLVED incidents are not rendered on the main map — only under the "Riwayat" filter.
