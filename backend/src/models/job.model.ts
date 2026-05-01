import { JobRecord } from "../types/job.types.js";

const jobs = new Map<string, JobRecord>();

export function saveJob(job: JobRecord): void {
  jobs.set(job.jobId, job);
}

export function getJob(jobId: string): JobRecord | undefined {
  return jobs.get(jobId);
}

export function updateJob(jobId: string, patch: Partial<JobRecord>): JobRecord | undefined {
  const current = jobs.get(jobId);
  if (!current) {
    return undefined;
  }
  const updated: JobRecord = {
    ...current,
    ...patch,
    updatedAt: new Date().toISOString()
  };
  jobs.set(jobId, updated);
  return updated;
}

