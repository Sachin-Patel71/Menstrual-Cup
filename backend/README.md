# Compose Backend (Starter)

This backend provides async APIs for generating one merged video from a user query.

## Endpoints
- `POST /api/compose`
- `GET /api/job/:jobId`
- `GET /api/job/:jobId/result`
- `GET /health`

## Run
```bash
cd backend
npm install
npm run dev
```

Server default port: `5001`

## Required setup
1. Install `ffmpeg` and ensure `ffmpeg` command works in terminal.
2. Install `yt-dlp` and ensure `yt-dlp` command works in terminal.
3. Set env var before running backend:
```bash
set YOUTUBE_API_KEY=YOUR_KEY_HERE
```

## Notes
- Pipeline now uses:
  - YouTube Data API v3 for video search
  - `youtube-transcript` for transcript retrieval
  - `yt-dlp` to download sources
  - `ffmpeg` to cut and merge clips
- Output videos are stored at `storage/jobs/<jobId>/final.mp4`.
