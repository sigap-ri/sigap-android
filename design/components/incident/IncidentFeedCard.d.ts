/**
 * Feed card for one Incident — the forum/feed counterpart of the map pin.
 * Shows the AI summary snippet, evidence thumbnails and the two citizen actions inline.
 * @startingPoint section="Incident" subtitle="Feed card with summary, evidence and actions" viewport="360x420"
 */
export interface IncidentFeedCardProps {
  category: 'fire' | 'flood' | 'road' | 'landslide' | 'other';
  status?: 'single_report' | 'active' | 'monitoring' | 'resolved';
  statusMeta?: string;
  title: string;
  area?: string;
  /** e.g. "350 m" */
  distance?: string;
  /** e.g. "25 mnt lalu" */
  age?: string;
  reports?: number;
  confirmations?: number;
  comments?: number;
  official?: string;
  /** AI summary snippet, clamped to 3 lines */
  summary?: string;
  /** e.g. "diperbarui 6 menit lalu" */
  summaryUpdated?: string;
  /** Evidence thumbnails; sensitive items render obscured */
  media?: Array<{ kind?: 'photo' | 'video'; sensitive?: boolean }>;
  /** Shows the neutral "Belum sejalan" chip when reports disagree */
  inconsistent?: boolean;
  confirmed?: boolean;
  onOpen?: () => void;
  onConfirm?: () => void;
  onComment?: () => void;
}
export declare function IncidentFeedCard(props: IncidentFeedCardProps): JSX.Element;
