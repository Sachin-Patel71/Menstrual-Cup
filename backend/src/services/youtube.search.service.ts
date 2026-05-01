export interface YouTubeVideo {
  videoId: string;
  title: string;
  description: string;
}

export async function searchYouTubeVideos(query: string, maxVideos: number): Promise<YouTubeVideo[]> {
  const apiKey = process.env.YOUTUBE_API_KEY;
  if (!apiKey) {
    throw new Error("YOUTUBE_API_KEY missing. Set it in backend environment.");
  }

  const params = new URLSearchParams({
    part: "snippet",
    q: query.trim(),
    type: "video",
    maxResults: String(Math.max(1, Math.min(maxVideos, 20))),
    key: apiKey
  });

  const url = `https://www.googleapis.com/youtube/v3/search?${params.toString()}`;
  const response = await fetch(url);
  if (!response.ok) {
    const body = await response.text();
    throw new Error(`YouTube search failed (${response.status}): ${body}`);
  }

  const json = (await response.json()) as {
    items?: Array<{
      id?: { videoId?: string };
      snippet?: { title?: string; description?: string };
    }>;
  };

  const items = json.items ?? [];
  return items
    .map((item) => ({
      videoId: item.id?.videoId ?? "",
      title: item.snippet?.title ?? "Untitled",
      description: item.snippet?.description ?? ""
    }))
    .filter((video) => video.videoId.length > 0);
}
