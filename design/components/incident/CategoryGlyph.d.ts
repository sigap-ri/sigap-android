export interface CategoryGlyphProps {
  category: 'fire' | 'flood' | 'road' | 'landslide' | 'other';
  /** Mirrors the map pin style: active = filled, single_report = outline, monitoring = faded, resolved = grey */
  status?: 'single_report' | 'active' | 'monitoring' | 'resolved';
  /** Diameter in dp. Default 40 */
  size?: number;
}
export declare function CategoryGlyph(props: CategoryGlyphProps): JSX.Element;
