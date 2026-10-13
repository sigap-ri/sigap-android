export interface TopAppBarAction { icon: string; label: string; onClick?: () => void; }
/** Material 3 small top app bar, 64dp. */
export interface TopAppBarProps {
  title?: string;
  /** Shows the back arrow when set */
  onBack?: () => void;
  /** Default "arrow_back"; use "close" for full-screen tasks (form Lapor) */
  navIcon?: string;
  /** Default "Kembali" */
  navLabel?: string;
  /** Up to 2 trailing actions */
  actions?: TopAppBarAction[];
  background?: string;
  /** Show hairline when content is scrolled under */
  divider?: boolean;
}
export declare function TopAppBar(props: TopAppBarProps): JSX.Element;
