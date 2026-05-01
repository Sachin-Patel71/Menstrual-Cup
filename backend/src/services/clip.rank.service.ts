import { TranscriptLine } from "./transcript.service.js";
import { YouTubeVideo } from "./youtube.search.service.js";

export interface RankedClip {
  videoId: string;
  title: string;
  startSec: number;
  endSec: number;
  score: number;
}

export function rankAndSelectClips(
  query: string,
  videos: YouTubeVideo[],
  transcripts: Map<string, TranscriptLine[]>,
  maxClips: number,
  maxDurationSec: number
): RankedClip[] {
  const queryLower = query.toLowerCase();
  const terms = queryLower.split(/\s+/).filter((w) => w.length > 2);
  const clips: RankedClip[] = [];

  for (const video of (videos || [])) {
    const lines = transcripts.get(video.videoId) ?? [];
    if (lines.length === 0) continue;

    // Iterate through lines and group high-relevance chunks
    let i = 0;
    while (i < lines.length) {
      const line = lines[i];
      const lower = line.text.toLowerCase();
      
      // Strict Scoring: 5 pts for exact query, 1 pt for each term
      let score = lower.includes(queryLower) ? 5 : 0;
      score += terms.reduce((acc, term) => (lower.includes(term) ? acc + 1 : acc), 0);

      if (score >= 2) {
        // Look ahead to merge consecutive relevant lines into 1 coherent clip
        let endLineIndex = i;
        let combinedScore = score;
        while (endLineIndex + 1 < lines.size && endLineIndex + 1 < i + 5) {
          const nextLine = lines[endLineIndex + 1];
          const nextLower = nextLine.text.toLowerCase();
          const nextScore = terms.reduce((acc, t) => (nextLower.includes(t) ? acc + 1 : acc), 0);
          if (nextScore > 0) {
            endLineIndex++;
            combinedScore += nextScore;
          } else break;
        }

        const start = Math.max(0, Math.floor(lines[i].start) - 1);
        const end = Math.ceil(lines[endLineIndex].start + lines[endLineIndex].duration + 1);

        clips.push({
          videoId: video.videoId,
          title: video.title,
          startSec: start,
          endSec: end,
          score: combinedScore
        });
        i = endLineIndex + 1; // Skip the merged lines
      } else {
        i++;
      }
    }
  }

  // Sort by highest score first (The "Highest Quality" clips)
  clips.sort((a, b) => b.score - a.score);

  const selected: RankedClip[] = [];
  let currentDuration = 0;
  for (const clip of clips) {
    const duration = clip.endSec - clip.startSec;
    if (selected.length < maxClips && (currentDuration + duration) <= maxDurationSec) {
      selected.push(clip);
      currentDuration += duration;
    }
  }
  return selected;
}

