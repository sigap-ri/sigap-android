/**
 * Filter chip for incident categories. 36dp visual pill inside a 48dp touch target.
 */
export interface CategoryChipProps {
  /** Omit for non-category chips such as "Riwayat" (then pass label + icon) */
  category?: 'fire' | 'flood' | 'road' | 'landslide' | 'other';
  /** Overrides the default Bahasa Indonesia category label */
  label?: string;
  /** Leading icon for non-category chips */
  icon?: string;
  selected?: boolean;
  /** Adds elevation when floating over the map */
  onMap?: boolean;
  count?: number;
  onClick?: () => void;
}
export declare function CategoryChip(props: CategoryChipProps): JSX.Element;
