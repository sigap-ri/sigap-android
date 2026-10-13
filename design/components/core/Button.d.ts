/**
 * Pill button, 48dp (md) or 56dp (lg) tall. Navy only — never amber.
 */
export interface ButtonProps {
  /** primary = one per screen; secondary = outlined navy; tonal = low emphasis filled; text = inline actions */
  variant?: 'primary' | 'secondary' | 'tonal' | 'text';
  /** md = 48dp, lg = 56dp (bottom sheets, critical choices) */
  size?: 'md' | 'lg';
  /** Material Symbols name shown before the label */
  icon?: string;
  trailingIcon?: string;
  fullWidth?: boolean;
  disabled?: boolean;
  children?: React.ReactNode;
  onClick?: () => void;
  style?: React.CSSProperties;
}
export declare function Button(props: ButtonProps): JSX.Element;
