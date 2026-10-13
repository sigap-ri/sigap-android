/** Outlined multi-line text field, 16px text (no zoom on focus), character counter. */
export interface TextAreaProps {
  label?: string;
  /** Controlled value; omit to use defaultValue */
  value?: string;
  defaultValue?: string;
  placeholder?: string;
  /** Default 500 */
  maxLength?: number;
  rows?: number;
  helper?: string;
  disabled?: boolean;
  onChange?: (value: string) => void;
}
export declare function TextArea(props: TextAreaProps): JSX.Element;
