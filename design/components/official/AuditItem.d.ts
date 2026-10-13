/**
 * One entry in an Incident's change log ("Riwayat perubahan"), visible to citizens and officers alike —
 * every status change, official update, merge and split is attributable.
 */
export interface AuditItemProps {
  kind?: 'status' | 'update' | 'merge' | 'split' | 'create';
  /** Who did it, e.g. "BPBD DKI Jakarta · Andi P." or "Sistem SIGAP" */
  actor: string;
  /** Navy icon for agency actions */
  official?: boolean;
  /** What happened, e.g. "Status diubah Berlangsung → Mereda" */
  action: string;
  /** Required for status changes */
  reason?: string;
  time?: string;
  /** Hides the connector line on the last row */
  last?: boolean;
}
export declare function AuditItem(props: AuditItemProps): JSX.Element;
