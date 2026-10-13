export interface IconButtonProps {
  /** Material Symbols name */
  icon: string;
  /** Required accessible label (Bahasa Indonesia), e.g. "Kembali" */
  label: string;
  /** surface = white round button floating on the map */
  variant?: 'standard' | 'filled' | 'tonal' | 'outlined' | 'surface';
  selected?: boolean;
  disabled?: boolean;
  /** Unread count (number) or dot (true). Navy, never red — red is the fire category */
  badge?: number | boolean;
  color?: string;
  onClick?: () => void;
  style?: React.CSSProperties;
}
export declare function IconButton(props: IconButtonProps): JSX.Element;
