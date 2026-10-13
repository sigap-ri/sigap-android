/**
 * SIGAP AI summary. Dashed border = assistive, provisional content.
 */
export interface AISummaryCardProps {
  summary: string;
  /** e.g. "6 menit lalu" → "Ringkasan diperbarui 6 menit lalu" */
  updatedText?: string;
  /** e.g. "23 laporan warga" */
  basis?: string;
}
export declare function AISummaryCard(props: AISummaryCardProps): JSX.Element;
