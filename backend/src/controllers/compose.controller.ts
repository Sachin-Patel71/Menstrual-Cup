import { Request, Response } from "express";
import { saveJob } from "../models/job.model.js";
import { enqueueJob } from "../queue/queue.js";
import { ComposeRequestBody, JobRecord } from "../types/job.types.js";
import { makeJobId } from "../utils/id.js";

export function createComposeJob(req: Request<unknown, unknown, ComposeRequestBody>, res: Response): void {
  const query = (req.body.query ?? "").trim();
  if (!query) {
    res.status(400).json({ error: "query is required" });
    return;
  }

  const maxVideos = clamp(req.body.maxVideos ?? 5, 1, 15);
  const maxClips = clamp(req.body.maxClips ?? 4, 1, 12);
  const maxDurationSec = clamp(req.body.maxDurationSec ?? 90, 20, 600);
  const jobId = makeJobId();

  const now = new Date().toISOString();
  const job: JobRecord = {
    jobId,
    status: "queued",
    progress: 0,
    stage: "queued",
    query,
    maxVideos,
    maxClips,
    maxDurationSec,
    createdAt: now,
    updatedAt: now
  };

  saveJob(job);
  enqueueJob(jobId);

  res.status(202).json({
    jobId,
    status: "queued"
  });
}

function clamp(value: number, min: number, max: number): number {
  return Math.max(min, Math.min(max, value));
}

