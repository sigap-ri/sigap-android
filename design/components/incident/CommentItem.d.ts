/**
 * A comment on an Incident — the place for context that is not itself a report
 * ("jalan alternatif lewat Otista", "posko GOR sudah buka"). Distinct from ReportItem:
 * comments never add to the report count and never affect status.
 */
export interface CommentItemProps {
  /** Citizen display name; ignored when agency is set */
  name?: string;
  /** Set for agency comments — renders the navy "Resmi · …" badge instead of a name */
  agency?: string;
  text: string;
  /** e.g. "17.02" */
  time: string;
  distance?: string;
  helpfulCount?: number;
  helpful?: boolean;
  onHelpful?: () => void;
  onReport?: () => void;
}
export declare function CommentItem(props: CommentItemProps): JSX.Element;
