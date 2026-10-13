/**
 * Cluster marker for Incidents that overlap at the current zoom. Tap zooms in and splits the cluster.
 * Use whenever two pins would sit closer than 48dp — overlapping pins are untappable.
 */
export interface ClusterPinProps {
  count: number;
  /** Category keys inside the cluster; up to 3 dots are shown */
  categories?: Array<'fire' | 'flood' | 'road' | 'landslide' | 'other'>;
  /** Centre position (cluster has no tip) */
  x?: number;
  y?: number;
  selected?: boolean;
  onClick?: () => void;
}
export declare function ClusterPin(props: ClusterPinProps): JSX.Element;
