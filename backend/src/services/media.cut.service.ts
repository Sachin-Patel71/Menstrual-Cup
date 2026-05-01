import fs from "node:fs";
import path from "node:path";
import { RankedClip } from "./clip.rank.service.js";
import { DownloadedSource } from "./media.download.service.js";
import { runCommand } from "../utils/command.js";

export interface CutClipFile {
  path: string;
}

export async function cutClipsWithFfmpeg(
  jobId: string,
  clips: RankedClip[],
  sources: DownloadedSource[]
): Promise<CutClipFile[]> {
  const sourceMap = new Map(sources.map((source) => [source.videoId, source.sourcePath]));
  const outDir = path.resolve("storage", "jobs", jobId, "clips");
  fs.mkdirSync(outDir, { recursive: true });

  const output: CutClipFile[] = [];
  for (let idx = 0; idx < clips.length; idx += 1) {
    const clip = clips[idx];
    const source = sourceMap.get(clip.videoId);
    if (!source) {
      throw new Error(`Missing source video for ${clip.videoId}`);
    }

    const out = path.join(outDir, `clip_${idx + 1}.mp4`);
    const start = String(Math.max(0, clip.startSec));
    const duration = String(Math.max(1, clip.endSec - clip.startSec));

    await runCommand("ffmpeg", [
      "-y",
      "-ss",
      start,
      "-i",
      source,
      "-t",
      duration,
      "-c:v",
      "libx264",
      "-preset",
      "veryfast",
      "-crf",
      "18", // Higher quality (18 is visually lossless)
      "-vf", "scale=1280:720:force_original_aspect_ratio=decrease,pad=1280:720:(ow-iw)/2:(oh-ih)/2", // Force consistent HD
      "-c:a", "aac",
      "-b:a", "192k",
      "-movflags",
      "+faststart",
      out
    ]);

    output.push({ path: out });
  }

  return output;
}
