/** Card-style radio row (min 56dp). Group several inside role="radiogroup". */
export interface RadioOptionProps {
  label: string;
  description?: string;
  selected?: boolean;
  disabled?: boolean;
  /** e.g. a StatusChip or "Saat ini" tag */
  trailing?: React.ReactNode;
  onSelect?: () => void;
}
export declare function RadioOption(props: RadioOptionProps): JSX.Element;
