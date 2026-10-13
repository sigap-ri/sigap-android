/** In-app notification row. Unread = white row + bold title + navy dot. */
export interface NotificationItemProps {
  /** Incident notifications show the category glyph */
  category?: 'fire' | 'flood' | 'road' | 'landslide' | 'other';
  status?: 'single_report' | 'active' | 'monitoring' | 'resolved';
  /** Used when no category: account_balance (official), call_merge (merged), assignment_turned_in (my report) */
  icon?: string;
  title: string;
  body?: string;
  /** e.g. "17.02" or "Kemarin, 21.40" */
  time?: string;
  /** Why the user got it, e.g. "Area Pantau · Rumah" */
  context?: string;
  /** Shows the Resmi badge */
  agency?: string;
  unread?: boolean;
  onClick?: () => void;
}
export declare function NotificationItem(props: NotificationItemProps): JSX.Element;
