/**
 * Agency statement, shown in its own "Informasi Resmi" section — never mixed with citizen reports.
 */
export interface OfficialNoticeProps {
  agency: string;
  /** e.g. "15.20" or "Hari ini, 15.20" */
  time?: string;
  title?: string;
  body: string;
  sourceLabel?: string;
  onSource?: () => void;
}
export declare function OfficialNotice(props: OfficialNoticeProps): JSX.Element;
