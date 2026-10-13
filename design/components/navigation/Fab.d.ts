/** Material 3 FAB (56dp, 16dp corners). The single "Lapor" entry point on the map. */
export interface FabProps {
  label?: string;
  icon?: string;
  /** Show label next to icon. Default true */
  extended?: boolean;
  onClick?: () => void;
  style?: React.CSSProperties;
}
export declare function Fab(props: FabProps): JSX.Element;
