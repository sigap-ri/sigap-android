/**
 * One pin = one Incident (not one report). Status is shown by pin STYLE, category by color + icon.
 */
export interface MapPinProps {
  category: 'fire' | 'flood' | 'road' | 'landslide' | 'other';
  /** active = filled; single_report = white outline + "Belum terkonfirmasi"; monitoring = faded 50%; resolved = grey (Riwayat only) */
  status?: 'single_report' | 'active' | 'monitoring' | 'resolved';
  /** Reports merged into this incident; badge shown when > 1 */
  count?: number;
  /** Caption under the pin, e.g. "Mereda · 3 jam lalu". single_report defaults to "Belum terkonfirmasi" */
  label?: string | null;
  selected?: boolean;
  /** If x/y given, pin is absolutely positioned with its TIP at (x, y) */
  x?: number;
  y?: number;
  onClick?: () => void;
}
export declare function MapPin(props: MapPinProps): JSX.Element;
