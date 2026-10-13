/**
 * One citizen report inside an Incident.
 */
export interface ReportItemProps {
  /** Display name, e.g. "Rina S." or "Warga (anonim)" */
  name: string;
  /** e.g. "250 m dari lokasi" */
  distance?: string;
  text: string;
  /** Time the user made the report on-device, "14.05" */
  reportedAt: string;
  /** Time the server received it. If different, shows "Dilaporkan 14.05 · terkirim 16.40" (offline queue) */
  sentAt?: string;
  /** e.g. "2 foto" */
  media?: string;
  /** Shows a flag button for abuse reporting (spam, hoax, sensitive content) */
  onReport?: () => void;
}
export declare function ReportItem(props: ReportItemProps): JSX.Element;
