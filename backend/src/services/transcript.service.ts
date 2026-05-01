import { spawn } from "child_process";
import fs from "fs";

export interface TranscriptLine {
  text: string;
  start: number;
  duration: number;
}

export async function fetchTranscript(videoId: string): Promise<TranscriptLine[]> {
  return new Promise((resolve) => {
    const url = `https://www.youtube.com/watch?v=${videoId}`;

    const yt = spawn("python", [
      "-m",
      "yt_dlp",
      "--skip-download",
      "--write-auto-subs",
      "--sub-format",
      "json3",
      "-o",
      "subtitle.%(ext)s",
      url,
    ]);

    yt.on("close", () => {
      try {
        // ⚠️ file name may vary (check once)
        const fileName = fs.existsSync("subtitle.en.json3")
          ? "subtitle.en.json3"
          : "subtitle.json3";

        const data = JSON.parse(fs.readFileSync(fileName, "utf-8"));

        const transcript: TranscriptLine[] = data.events
          .filter((e: any) => e.segs)
          .map((e: any) => ({
            text: e.segs.map((s: any) => s.utf8).join(""),
            start: e.tStartMs / 1000,
            duration: e.dDurationMs / 1000,
          }));

        // optional cleanup
        fs.unlinkSync(fileName);

        resolve(transcript);
      } catch (err) {
        console.error("yt-dlp transcript error:", err);
        resolve([]);
      }
    });

    yt.on("error", (err) => {
      console.error("yt-dlp spawn error:", err);
      resolve([]);
    });
  });
}