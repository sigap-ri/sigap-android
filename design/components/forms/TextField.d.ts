/** Outlined single-line text field, 56dp, 16px text. */
export interface TextFieldProps {
  label?: string;
  value?: string;
  defaultValue?: string;
  placeholder?: string;
  helper?: string;
  error?: string;
  /** Material Symbols name */
  leadingIcon?: string;
  type?: string;
  disabled?: boolean;
  onChange?: (value: string) => void;
}
export declare function TextField(props: TextFieldProps): JSX.Element;
