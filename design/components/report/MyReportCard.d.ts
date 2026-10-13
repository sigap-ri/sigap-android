import type { UploadProgressProps } from './UploadProgress';
/** One of the user's own reports in "Laporan Saya": text status stepper + separate media upload rows. */
export interface MyReportCardProps {
  category: 'fire' | 'flood' | 'road' | 'landslide' | 'other';
  /** e.g. "Jl. Kemanggisan Raya" */
  place: string;
  text?: string;
  reportedAt: string;
  /** Delivery time, if already sent */
  sentAt?: string;
  step?: 0 | 1 | 2 | 3;
  outcome?: 'merged' | 'new';
  /** Incident name when step = 3, e.g. "Banjir Jalan Kemanggisan Raya" */
  incidentTitle?: string;
  outcomeDetail?: string;
  media?: UploadProgressProps[];
  /** System note when incident matching changed this report's category */
  adjustment?: { title: string; body?: string; time?: string };
  onDisputeCategory?: () => void;
  /** Report hidden from the public feed pending moderator review. The author still sees it; never delete silently. */
  moderation?: { time?: string; due?: string; removed?: boolean; reason?: string; appealed?: boolean };
  onModerationInfo?: () => void;
  /** Shown when moderation.removed and not yet appealed — one appeal per item */
  onAppeal?: () => void;
  /** Subtle navy border for the just-submitted report */
  highlight?: boolean;
  onOpenIncident?: () => void;
}
export declare function MyReportCard(props: MyReportCardProps): JSX.Element;
