/** Logo sigapRI (2026-12-30): huruf S + titik dan wordmark "sigapRI", biru #0B5CE6. */
export interface LogoProps {
  /** full = ikon + wordmark berdampingan; stacked = ikon di atas wordmark ; appIcon = ikon putih di tile biru */
  variant?: 'full' | 'stacked' | 'mark' | 'wordmark' | 'appIcon';
  /** Putih di atas latar gelap */
  onDark?: boolean;
  /** Tinggi ikon dalam px (wordmark: tinggi huruf kapital; appIcon: ukuran tile). Default 32 */
  height?: number;
  /** Menambahkan "Banyak laporan, satu gambaran." di bawah wordmark */
  tagline?: boolean;
}
export declare function Logo(props: LogoProps): JSX.Element;
