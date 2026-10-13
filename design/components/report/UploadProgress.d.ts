/** Per-file media upload status — shown SEPARATELY from the report's text status. */
export interface UploadProgressProps {
  kind?: 'photo' | 'video';
  /** e.g. "Foto 1" or "Video 0:18" */
  name: string;
  state?: 'waiting' | 'uploading' | 'retrying' | 'done';
  /** 0–1 */
  progress?: number;
  /** e.g. "2,1 dari 3,3 MB" */
  sizeText?: string;
}
export declare function UploadProgress(props: UploadProgressProps): JSX.Element;
