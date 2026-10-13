export interface OfficialBadgeProps {
  /** Agency short name, e.g. "BPBD DKI Jakarta", "Damkar Jakarta Timur" */
  agency: string;
  size?: 'sm' | 'md';
}
export declare function OfficialBadge(props: OfficialBadgeProps): JSX.Element;
