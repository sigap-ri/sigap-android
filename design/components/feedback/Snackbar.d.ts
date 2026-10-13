export interface SnackbarProps {
  message: string;
  actionLabel?: string;
  onAction?: () => void;
  style?: React.CSSProperties;
}
export declare function Snackbar(props: SnackbarProps): JSX.Element;
