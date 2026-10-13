/** Dashed "add media" tile for the report form's attachment strip. */
export interface MediaAddTileProps {
  label?: string;
  /** Default "Video maks 30 detik" */
  hint?: string;
  size?: number;
  onClick?: () => void;
  disabled?: boolean;
}
export declare function MediaAddTile(props: MediaAddTileProps): JSX.Element;
