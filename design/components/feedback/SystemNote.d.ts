/**
 * Neutral, system-attributed note about what SIGAP did to an Incident or Report.
 * Deliberately grey (never red or amber): the system reports a machine observation,
 * it does not accuse a citizen of being wrong.
 */
export interface SystemNoteProps {
  /** adjustment = category/location changed by matching; inconsistency = reports disagree; merge = reports joined; moderation = hidden from public while a moderator reviews (only the author and moderators still see it) */
  kind?: 'adjustment' | 'inconsistency' | 'merge' | 'moderation';
  /** One-line statement of what happened, e.g. "Kategori disesuaikan menjadi Banjir" */
  title: string;
  /** Why, in plain language */
  body?: string;
  time?: string;
  actionLabel?: string;
  onAction?: () => void;
}
export declare function SystemNote(props: SystemNoteProps): JSX.Element;
