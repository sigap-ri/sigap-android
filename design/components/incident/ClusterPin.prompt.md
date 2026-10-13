Cluster marker for overlapping Incidents — navy circle with the count and up to three category dots.

```jsx
<ClusterPin count={4} categories={['flood', 'road', 'fire']} x={210} y={300} onClick={zoomIn} />
```

Rule: cluster whenever pin centres are closer than 48dp. Never render more than ~12 individual pins on a 360dp map.
