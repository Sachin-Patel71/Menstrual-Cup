export type JobStatus = "queued" | "processing" | "completed" | "failed";

export interface ComposeRequestBody {
  query: string;
  maxVideos?: number;
  maxClips?: number;
  maxDurationSec?: number;
}

export interface JobRecord {
  jobId: string;
  status: JobStatus;
  progress: number;
  stage: string;
  query: string;
  maxVideos: number;
  maxClips: number;
  maxDurationSec: number;
  outputUrl?: string;
  error?: string;
  meta?: {
    clipsUsed: number;
    durationSec: number;
  };
  createdAt: string;
  updatedAt: string;
}

