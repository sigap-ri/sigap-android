Slider for numeric ranges such as the Area Pantau radius.

```jsx
<Slider label="Radius" min={500} max={3000} step={500} defaultValue={1000}
  format={v => v < 1000 ? v + ' m' : (v / 1000).toString().replace('.', ',') + ' km'}
  marks={[{ value: 500, label: '500 m' }, { value: 3000, label: '3 km' }]} />
```
