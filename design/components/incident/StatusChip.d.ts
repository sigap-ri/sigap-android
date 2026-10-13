/**
 * Non-interactive incident status label. Status is neutral (navy/grey), never category-colored.
 */
export interface StatusChipProps {
  /** single_report = 1 report; active = ongoing; monitoring = subsiding; resolved = history only */
  status?: 'single_report' | 'active' | 'monitoring' | 'resolved';
  /** Appended after " · ", e.g. "diperbarui 3 jam lalu" */
  meta?: string;
  label?: string;
}
export declare function StatusChip(props: StatusChipProps): JSX.Element;
