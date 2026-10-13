/**
 * Ordered text-status stepper for one report:
 * 0 Menunggu jaringan → 1 Terkirim → 2 Sedang dicocokkan → 3 Tergabung / Kejadian baru.
 */
export interface ReportStatusTrackProps {
  /** 0–3 */
  step?: 0 | 1 | 2 | 3;
  /** Final step label: merged = "Tergabung", new = "Kejadian baru" */
  outcome?: 'merged' | 'new';
}
export declare function ReportStatusTrack(props: ReportStatusTrackProps): JSX.Element;
