import { processComposeJob } from "../workers/compose.worker.js";
import { logger } from "../utils/logger.js";

const queue: string[] = [];
let running = false;

async function runNext(): Promise<void> {
  if (running) {
    return;
  }
  const jobId = queue.shift();
  if (!jobId) {
    return;
  }

  running = true;
  try {
    await processComposeJob(jobId);
  } catch (error) {
    logger.error("Unhandled worker error", error);
  } finally {
    running = false;
    void runNext();
  }
}

export function enqueueJob(jobId: string): void {
  queue.push(jobId);
  void runNext();
}

