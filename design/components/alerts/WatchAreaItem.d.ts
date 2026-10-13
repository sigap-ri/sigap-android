/** One Area Pantau row: tap to edit, switch to mute/unmute its notifications. */
export interface WatchAreaItemProps {
  kind?: 'current' | 'home' | 'work' | 'other';
  name: string;
  address?: string;
  /** e.g. "1 km" */
  radiusText?: string;
  activeCount?: number;
  /** e.g. "Diperbarui 16.52 saat aplikasi dibuka" */
  note?: string;
  enabled?: boolean;
  onToggle?: (enabled: boolean) => void;
  onEdit?: () => void;
}
export declare function WatchAreaItem(props: WatchAreaItemProps): JSX.Element;
