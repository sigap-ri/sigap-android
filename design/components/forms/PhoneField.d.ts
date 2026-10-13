/** Indonesian phone number field with fixed +62 prefix; formats digits as 812 3456 7890 and strips a leading 0. */
export interface PhoneFieldProps {
  label?: string;
  /** Digits only, without prefix */
  value?: string;
  defaultValue?: string;
  prefix?: string;
  placeholder?: string;
  helper?: string;
  error?: string;
  onChange?: (digits: string) => void;
}
export declare function PhoneField(props: PhoneFieldProps): JSX.Element;
