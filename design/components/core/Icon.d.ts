export interface IconProps {
  /** Material Symbols Rounded ligature name, e.g. "flood", "local_fire_department" */
  name: string;
  /** px (dp). Default 24 */
  size?: number;
  /** Filled glyph (use for selected/active states). Default false */
  fill?: boolean;
  /** 300–700. Default 400 */
  weight?: number;
  color?: string;
  /** If set, icon is announced to screen readers */
  label?: string;
  style?: React.CSSProperties;
}
export declare function Icon(props: IconProps): JSX.Element;
