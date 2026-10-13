/**
 * Persistent offline indicator. Calm navy bar, not an error red.
 */
export interface OfflineBannerProps {
  /** Last sync time, "10.32" → "Offline · data terakhir 10.32" */
  lastSync: string;
  /** Secondary line, e.g. "1 laporan menunggu dikirim" */
  detail?: string;
  /** bar = full-width under app bar; floating = rounded, over the map */
  variant?: 'bar' | 'floating';
  onRetry?: () => void;
}
export declare function OfflineBanner(props: OfflineBannerProps): JSX.Element;
