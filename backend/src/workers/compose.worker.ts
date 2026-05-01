import path from "node:path";
import { updateJob } from "../models/job.model.js";
import { rankAndSelectClips } from "../services/clip.rank.service.js";
import { downloadVideoSources } from "../services/media.download.service.js";
import { cutClipsWithFfmpeg } from "../services/media.cut.service.js";
import { mergeClipsIntoSingleVideo } from "../services/media.merge.service.js";
import { fetchTranscript } from "../services/transcript.service.js";
import { searchYouTubeVideos } from "../services/youtube.search.service.js";
import { logger } from "../utils/logger.js";

export async function processComposeJob(jobId: string): Promise<void> {
  const job = updateJob(jobId, { status: "processing", progress: 5, stage: "starting" });
  if (!job) {
    return;
  }

  try {
    updateJob(jobId, { progress: 10, stage: "searching_videos" });
    const videos = await searchYouTubeVideos(job.query, job.maxVideos);

    updateJob(jobId, { progress: 25, stage: "fetching_transcripts" });
    const transcripts = new Map<string, Awaited<ReturnType<typeof fetchTranscript>>>();
    for (const video of videos) {
      const lines = await fetchTranscript(video.videoId);
      transcripts.set(video.videoId, lines);
    }

    updateJob(jobId, { progress: 45, stage: "ranking_segments" });
    const selected = rankAndSelectClips(
      job.query,
      videos,
      transcripts,
      job.maxClips,
      job.maxDurationSec
    );

    if (selected.length === 0) {
      // Fallback: if transcripts are unavailable, still build a useful composed output
      // from the first few videos using default short segments.
      for (const video of videos.slice(0, job.maxClips)) {
        selected.push({
          videoId: video.videoId,
          title: video.title,
          startSec: 0,
          endSec: Math.min(25, job.maxDurationSec),
          score: 0
        });
      }
    }

    if (selected.length === 0) {
      throw new Error("No videos or transcript segments available for composition.");
    }

    updateJob(jobId, { progress: 60, stage: "downloading_sources" });
    const sources = await downloadVideoSources(jobId, selected);

    updateJob(jobId, { progress: 75, stage: "extracting_clips" });
    const cutClips = await cutClipsWithFfmpeg(jobId, selected, sources);

    updateJob(jobId, { progress: 90, stage: "merging_final_video" });
    const finalPath = await mergeClipsIntoSingleVideo(jobId, cutClips);

    const publicPath = `/media/jobs/${jobId}/${path.basename(finalPath)}`;
    updateJob(jobId, {
      status: "completed",
      progress: 100,
      stage: "done",
      outputUrl: publicPath,
      meta: {
        clipsUsed: selected.length,
        durationSec: selected.reduce((sum, clip) => sum + (clip.endSec - clip.startSec), 0)
      }
    });
  } catch (error) {
    logger.error("Job failed", error);
    const message = error instanceof Error ? error.message : "Unknown pipeline error";
    updateJob(jobId, {
      status: "failed",
      progress: 100,
      stage: "done",
      error: `Pipeline failed: ${message}`
    });
  }
}
