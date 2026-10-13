Pill action button (Material 3 common button) — primary for the one main action per screen, secondary/tonal/text for the rest.

```jsx
<Button variant="primary" icon="visibility" fullWidth>Saya melihat ini</Button>
<Button variant="secondary" icon="notifications">Ikuti</Button>
```

- Sizes: `md` 48dp, `lg` 56dp for bottom-sheet choices ("Masih terjadi" / "Sudah selesai").
- Pressed = 12% currentColor state layer. No hover lift, no shadow.
- Label stays 14px (md) / 16px (lg); buttons WITH an icon get tighter side padding (18px). Labels never truncate — an overlong one visibly overflows so you fix the copy, not hide it.
- **Two-button row at 360dp:** the 328px row fits roughly one icon+text button plus one text-only button. Give the icon to the primary action only, keep the primary label ≤ 13 characters and the secondary ≤ 12, or stack the buttons vertically.
- Never color a button amber/orange/yellow — those belong to map categories.
