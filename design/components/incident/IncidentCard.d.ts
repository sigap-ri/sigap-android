/**
 * One Incident (a cluster of reports). row = list item in sheets; card = standalone surface.
 * @startingPoint section="Incident" subtitle="Incident list row and card" viewport="700x620"
 */
export interface IncidentCardProps {
  category: 'fire' | 'flood' | 'road' | 'landslide' | 'other';
  status?: 'single_report' | 'active' | 'monitoring' | 'resolved';
  /** e.g. "diperbarui 3 jam lalu" */
  statusMeta?: string;
  /** e.g. "Banjir · Jl. Jatinegara Barat" or offline "Banjir · 800 m ke utara · 2 jam lalu" */
  title: string;
  subtitle?: string;
  reports?: number;
  /** Rendered as "N orang di sekitar lokasi mengonfirmasi" (card variant) */
  confirmations?: number;
  /** Agency name if official info exists */
  official?: string;
  variant?: 'row' | 'card';
  showStatus?: boolean;
  onClick?: () => void;
}
export declare function IncidentCard(props: IncidentCardProps): JSX.Element;
