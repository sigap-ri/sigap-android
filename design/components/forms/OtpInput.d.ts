/** 6-box one-time-code input (44×56dp boxes). A single hidden input keeps SMS autofill (autocomplete="one-time-code") working. */
export interface OtpInputProps {
  /** Default 6 */
  length?: number;
  value?: string;
  defaultValue?: string;
  error?: boolean;
  disabled?: boolean;
  onChange?: (code: string) => void;
  onComplete?: (code: string) => void;
}
export declare function OtpInput(props: OtpInputProps): JSX.Element;
