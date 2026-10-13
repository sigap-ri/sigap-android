/** Material 3 bottom sheet (28dp top corners, drag handle). Modal variant adds a scrim; parent must be position:relative. */
export interface BottomSheetProps {
  children?: React.ReactNode;
  modal?: boolean;
  onDismiss?: () => void;
  style?: React.CSSProperties;
}
export declare function BottomSheet(props: BottomSheetProps): JSX.Element;
