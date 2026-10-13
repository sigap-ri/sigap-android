Material 3 filter chip for incident categories — always icon + label, never color alone.

```jsx
<CategoryChip category="flood" selected onMap onClick={toggle} />
<CategoryChip label="Riwayat" icon="history" onMap />
```

Selected = navy fill + white text; the category dot keeps its color with a white ring.
