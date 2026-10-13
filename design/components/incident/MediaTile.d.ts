/**
 * Gallery tile for incident photo/video. Sensitive media is obscured until tapped.
 */
export interface MediaTileProps {
  kind?: 'photo' | 'video';
  /** Obscures the tile with "Konten sensitif — ketuk untuk melihat" */
  sensitive?: boolean;
  /** Video length, e.g. "0:24" */
  duration?: string;
  /** Placeholder caption when no src */
  caption?: string;
  src?: string;
  width?: number;
  height?: number;
  onOpen?: () => void;
}
export declare function MediaTile(props: MediaTileProps): JSX.Element;
