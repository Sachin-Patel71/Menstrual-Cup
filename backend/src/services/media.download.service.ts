import fs from "node:fs";
import path from "node:path";
import { RankedClip } from "./clip.rank.service.js";
import { runCommand } from "../utils/command.js";

export interface DownloadedSource {
  videoId: string;
  sourcePath: string;
}

export async function downloadVideoSources(jobId: string, clips: RankedClip[]): Promise<DownloadedSource[]> {
  const sourcesDir = path.resolve("storage", "jobs", jobId, "sources");
  fs.mkdirSync(sourcesDir, { recursive: true });

  const uniqueVideoIds = [...new Set(clips.map((clip) => clip.videoId))];
  const downloaded: DownloadedSource[] = [];

  for (const videoId of uniqueVideoIds) {
    const outTemplate = path.join(sourcesDir, `${videoId}.%(ext)s`);
    const videoUrl = `https://www.youtube.com/watch?v=${videoId}`;

    await runCommand("yt-dlp", [
      "-f",
      "mp4/best[ext=mp4]/best",
      "--no-playlist",
      "--merge-output-format",
      "mp4",
      "-o",
      outTemplate,
      videoUrl
    ]);

    const mp4Path = path.join(sourcesDir, `${videoId}.mp4`);
    if (!fs.existsSync(mp4Path)) {
      throw new Error(`Downloaded file not found for video ${videoId}`);
    }

    downloaded.push({
      videoId,
      sourcePath: mp4Path
    });
  }

  return downloaded;
}
