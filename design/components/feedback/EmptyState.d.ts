/** Empty or error state. center = whole screen/sheet; inline = inside a section (e.g. "Belum ada informasi resmi"). */
export interface EmptyStateProps {
  variant?: 'empty' | 'error';
  layout?: 'center' | 'inline';
  /** Material Symbols name; defaults check_circle (empty) / cloud_alert (error) */
  icon?: string;
  title: string;
  body?: string;
  primaryLabel?: string;
  onPrimary?: () => void;
  secondaryLabel?: string;
  onSecondary?: () => void;
}
export declare function EmptyState(props: EmptyStateProps): JSX.Element;
