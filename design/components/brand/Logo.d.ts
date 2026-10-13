/** SIGAP RI logo, Konsep C "Sinyal Siaga": navy pin with a round hole emitting two amber signal arcs on each side; wordmark with amber "RI". Amber appears ONLY in the logo. */
export interface LogoProps {
  /** full = mark + wordmark; appIcon = white mark on navy rounded square (launcher icon) */
  variant?: 'full' | 'mark' | 'wordmark' | 'appIcon';
  /** White pin + #F5A623 amber on navy/dark backgrounds */
  onDark?: boolean;
  /** Mark height in px (appIcon: tile size). Default 32 */
  height?: number;
  /** Adds "Banyak laporan, satu gambaran." under the wordmark */
  tagline?: boolean;
}
export declare function Logo(props: LogoProps): JSX.Element;
