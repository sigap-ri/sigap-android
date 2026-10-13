export interface SliderMark { value: number; label: string; }
/** Material 3 continuous/discrete slider, 48dp touch height, keyboard accessible. */
export interface SliderProps {
  label?: string;
  min?: number;
  max?: number;
  step?: number;
  value?: number;
  defaultValue?: number;
  /** Tick labels under the track, e.g. 500 m / 1 km / 2 km / 3 km */
  marks?: SliderMark[];
  /** Formats the value shown at the right of the label */
  format?: (v: number) => string;
  onChange?: (v: number) => void;
}
export declare function Slider(props: SliderProps): JSX.Element;
