/** Pulsing placeholder block for loading states (respects prefers-reduced-motion). Mirror the real layout's shapes. */
export interface SkeletonProps {
  width?: number | string;
  height?: number;
  radius?: number;
  circle?: boolean;
  style?: React.CSSProperties;
}
export declare function Skeleton(props: SkeletonProps): JSX.Element;
