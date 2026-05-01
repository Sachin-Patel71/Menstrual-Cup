import fs from "node:fs";
import path from "node:path";
import { CutClipFile } from "./media.cut.service.js";
import { runCommand } from "../utils/command.js";

export async function mergeClipsIntoSingleVideo(jobId: string, clips: CutClipFile[]): Promise<string> {
  const outDir = path.resolve("storage", "jobs", jobId);
  fs.mkdirSync(outDir, { recursive: true });

  if (clips.length === 0) {
    throw new Error("No clips to merge.");
  }

  const listFile = path.join(outDir, "concat_list.txt");
  const listContent = clips
    .map((clip) => `file '${clip.path.replace(/\\/g, "/").replace(/'/g, "'\\''")}'`)
    .join("\n");
  fs.writeFileSync(listFile, listContent, "utf-8");

  const outPath = path.join(outDir, "final.mp4");
  await runCommand("ffmpeg", [
    "-y",
    "-f",
    "concat",
    "-safe",
    "0",
    "-i",
    listFile,
    "-c:v",
    "libx264",
    "-preset",
    "veryfast",
    "-crf",
    "18",
    "-c:a",
    "aac",
    "-b:a",
    "192k",
    "-movflags",
    "+faststart",
    outPath
  ]);

  return outPath;
}
