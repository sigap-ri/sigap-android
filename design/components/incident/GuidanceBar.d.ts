/**
 * One-line "what to do now" bar at the very top of Detail kejadian.
 * Only ever carries agency guidance or a mechanical fact — never an AI inference.
 */
export interface GuidanceBarProps {
  /** Short imperative, e.g. "Hindari Jl. Jatinegara Barat · genangan 50–70 cm" */
  text: string;
  /** Attribution, e.g. "Imbauan BPBD DKI Jakarta · 15.20" */
  source?: string;
  icon?: string;
  /** official = navy bar (agency guidance); neutral = paper bar (app-generated fact) */
  tone?: 'official' | 'neutral';
}
export declare function GuidanceBar(props: GuidanceBarProps): JSX.Element;
