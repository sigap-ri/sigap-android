/** Material 3 switch; with label it renders a full-width tappable row (min 56dp). */
export interface SwitchProps {
  checked?: boolean;
  defaultChecked?: boolean;
  onChange?: (checked: boolean) => void;
  label?: string;
  description?: string;
  disabled?: boolean;
}
export declare function Switch(props: SwitchProps): JSX.Element;
