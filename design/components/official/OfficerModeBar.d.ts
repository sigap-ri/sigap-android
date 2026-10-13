/** Persistent bar shown only to approved agency accounts, so officers always know they act on behalf of the agency. */
export interface OfficerModeBarProps {
  /** e.g. "BPBD DKI Jakarta" */
  agency: string;
  /** e.g. "Andi Pratama" */
  officer?: string;
}
export declare function OfficerModeBar(props: OfficerModeBarProps): JSX.Element;
