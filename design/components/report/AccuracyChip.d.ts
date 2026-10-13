/** Location accuracy indicator. ≤25 m = good (navy tint); larger = neutral outline. Never amber. */
export interface AccuracyChipProps {
  /** Radius of uncertainty in metres → "Akurasi ±15 m" */
  meters?: number;
  label?: string;
  source?: 'gps' | 'network';
}
export declare function AccuracyChip(props: AccuracyChipProps): JSX.Element;
