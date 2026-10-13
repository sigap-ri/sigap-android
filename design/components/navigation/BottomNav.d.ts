export interface BottomNavItem { key: string; label: string; icon: string; }
/** Material 3 navigation bar, 80dp. Defaults: Beranda, Laporan Saya, Area Pantau, Profil. */
export interface BottomNavProps {
  items?: BottomNavItem[];
  active?: string;
  onChange?: (key: string) => void;
}
export declare function BottomNav(props: BottomNavProps): JSX.Element;
