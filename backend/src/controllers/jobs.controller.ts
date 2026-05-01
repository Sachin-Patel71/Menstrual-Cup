import { Request, Response } from "express";
import { getJob } from "../models/job.model.js";

export function getJobStatus(req: Request, res: Response): void {
  const job = getJob(req.params.jobId);
  if (!job) {
    res.status(404).json({ error: "Job not found" });
    return;
  }

  res.json({
    jobId: job.jobId,
    status: job.status,
    progress: job.progress,
    stage: job.stage,
    outputUrl: job.outputUrl,
    meta: job.meta,
    error: job.error
  });
}

export function getJobResult(req: Request, res: Response): void {
  const job = getJob(req.params.jobId);
  if (!job) {
    res.status(404).json({ error: "Job not found" });
    return;
  }
  if (job.status !== "completed" || !job.outputUrl) {
    res.status(409).json({ error: "Job is not completed yet" });
    return;
  }

  res.json({
    jobId: job.jobId,
    outputUrl: job.outputUrl
  });
}

