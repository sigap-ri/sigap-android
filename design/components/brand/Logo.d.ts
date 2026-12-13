/** Logo sigapRI (2026-12-06): ikon peta + pin dan wordmark "sigapRI", merah bata #C43C1E di atas krem #F9F7DC. */
export interface LogoProps {
  /** full = ikon + wordmark berdampingan; stacked = ikon di atas wordmark (komposisi asli); appIcon = ikon merah di tile krem */
  variant?: 'full' | 'stacked' | 'mark' | 'wordmark' | 'appIcon';
  /** Krem #F9F7DC di atas latar gelap */
  onDark?: boolean;
  /** Tinggi ikon dalam px (wordmark: tinggi huruf kapital; appIcon: ukuran tile). Default 32 */
  height?: number;
  /** Menambahkan "Banyak laporan, satu gambaran." di bawah wordmark */
  tagline?: boolean;
}
export declare function Logo(props: LogoProps): JSX.Element;
