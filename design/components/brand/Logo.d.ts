/** Logo sigapRI (2026-12-30): huruf S + titik sinyal oranye dan wordmark "sigapRI", kobalt #1B3FD6. */
export interface LogoProps {
  /** full = ikon + wordmark berdampingan; stacked = ikon di atas wordmark ; appIcon = ikon putih di tile kobalt */
  variant?: 'full' | 'stacked' | 'mark' | 'wordmark' | 'appIcon';
  /** Putih di atas latar gelap */
  onDark?: boolean;
  /** Tinggi ikon dalam px (wordmark: tinggi huruf kapital; appIcon: ukuran tile). Default 32 */
  height?: number;
  /** Menambahkan "Banyak laporan, satu gambaran." di bawah wordmark */
  tagline?: boolean;
}
export declare function Logo(props: LogoProps): JSX.Element;
