# Technical Architecture and API Report: Menstrual Cup Awareness App

## 1. Overview
The Menstrual Cup Awareness App is a comprehensive platform designed to help users track their menstrual cycles, transition to using menstrual cups, gauge their environmental/financial impact, engage with a supportive community, and get AI-curated video tutorials for specific cup-related issues.

## 1.1 Work Done Till Date / Result Achieved
* Developed a complete user authentication flow with signup, login, JWT-based access control, and profile management.
* Built menstrual cycle tracking features for logging periods, calculating cycle duration, and generating cycle analysis.
* Implemented the dashboard and statistics view to present cycle data, usage insights, and impact metrics.
* Added community forum features for posting questions, replying, browsing discussions, and deleting own posts securely.
* Integrated the AI video pipeline using YouTube search, `yt-dlp`, `ffmpeg`, Gemini, and Ollama for query refinement and transcript analysis.
* Added feedback, badge, and environmental impact features to show progress in cup usage and saved resources.

### Result Achieved
* The full menstrual cup awareness application has been developed, covering authentication, period tracking, dashboard insights, community features, and AI-assisted video guidance.
* The backend modules have been integrated with the frontend to provide an end-to-end working system.

### Stack
*   **Frontend Mobile App:** Android (Native Kotlin)
*   **Database:** MongoDB
*   **Backend Framework:** Node.js with Express.js
*   **Authentication:** JSON Web Tokens (JWT)
*   **AI/Video Pipeline:** Google Gemini (Cloud LLM), Ollama (Local AI), `yt-dlp` (Video/Subtitle extraction), `ffmpeg` (Video processing) 
*   **Build System:** Gradle (`build.gradle.kts`)

---

## 2. Frontend Architecture (Android / Kotlin)

The client-side application is a native Android app built entirely in Kotlin. By architecting as a native Android app via Gradle, the platform directly accesses device capabilities and provides a smooth mobile experience. 

While the backend handles the heavy lifting (data processing, AI logic), the Kotlin frontend is responsible for:
*   **User Interface (UI):** Navigating the user cleanly through authentication guards. 
*   **State Management:** Holding the JWT token provided by the Node.js backend safely on the device to make authorized calls to the REST API.
*   **Calendar & Log Interactivity:** Presenting interactive date pickers for the user to securely log their period events (`/api/period/log`), flow metrics, and symptoms.
*   **Gamification & Badges:** Rendering real-time feedback scores, calculated saved-pad counts, and dynamically unlocking visual badges (eco-warrior, master) using HTTP requests.
*   **Community Forums:** Enabling scrolling Lists/RecyclerViews for viewing anonymous and named forum posts in real-time.
*   **Live Video Player:** When the user requests an AI video tutorial, the Kotlin frontend pings the `video/compose` route and runs a background polling loop checking `/api/video/status/:jobId` to animate a precise loading bar before instantiating a native media player to render the final `.mp4` delivered by Express static routing.

---

## 3. Core Modules & Backend Functionality (Deep Dive)

### 2.1 User Authentication & Profiles
Handles user onboarding, secure login, and profile management using JSON Web Tokens (JWT).
*   **Sign Up (`POST /api/auth/signup`)**: Validates the payload and creates a new user. It captures essential baseline data: `age`, `lastPeriodDate`, and `cycleDuration` (defaults to 28 days). Passwords are cryptographically hashed before saving to the database. A 7-day JWT token is issued.
*   **Login (`POST /api/auth/login`)**: Compares the provided password hash against the database. Returns user profile data alongside the JWT token for state management on the frontend.
*   **Profile Update (`PUT /api/auth/update`)**: A protected route that allows the user to update their `name`, `age`, and baseline `cycleDuration`.

### 2.2 Period & Cycle Tracking (Algorithmic Analysis)
The heart of the tracking system. It doesn't just store dates; it mathematically evaluates the user's cycle health.
*   **Logging a Period (`POST /api/period/log`)**: 
    *   **Timeliness Calculation**: Compares `startDate` against `expectedDate` in milliseconds to classify the period as "Early", "Late", or "On Time".
    *   **Rolling Average Adjustment**: Fetches the last 4 periods. It calculates the days between consecutive periods. If the difference falls within a biologically plausible range (15 to 45 days), it calculates a new average `cycleDuration` and updates the `User` profile automatically.
*   **Ending a Period (`POST /api/period/end`)**: Closes an active period log. Crucially, it captures a boolean flag (`usedCup`) indicating if the user successfully used a menstrual cup during this cycle.
*   **Cycle Health Analysis (`GET /api/period/analysis`)**: 
    *   **Standard Deviation Algorithm**: Retrieves all historical cycles. It calculates the lengths of all valid cycles (15-45 days), finds the mean (average), and then computes the **variance** and **standard deviation**.
    *   **Health Status**: 
        *   `StdDev > 5`: Classified as "Irregular" (triggering a medical advisory message).
        *   `StdDev > 2`: Classified as "Slightly Irregular" (normal slight variations).
        *   `StdDev <= 2`: Classified as "Regular" (excellent hormonal balance).

### 2.3 Environmental Impact & Gamification
Tracks how the transition to a menstrual cup is positively impacting the environment and their wallet, incentivizing adoption with badges.
*   **Feedback Submission (`POST /api/feedback/submit`)**: 
    *   Evaluates metrics like `insertionEase`, `removalEase`, and `comfortLevel`. 
    *   **Streak Tracking**: If the user indicates they used a cup (`usedCup: true`), their `consecutiveCupMonths` streak increments. If they didn't, the streak resets to 0.
    *   **Badge Assignment**: Based on the streak, the user's `currentBadge` is instantly upgraded: 2 months = "beginner", 4 months = "master", 6+ months = "eco-warrior".
*   **Impact Calculator (`GET /api/feedback/impact`)**: Quantifies environmental impact using hard metrics:
    *   `cupCycles`: Total number of periods the cup was used.
    *   `padsSaved`: `cupCycles * 15` (assuming 15 pads/tampons per cycle).
    *   `plasticSavedKg`: `(padsSaved * 5) / 1000` (assuming 5 grams of plastic per pad).
    *   `moneySavedRs`: `padsSaved * 5` (assuming 5 currency units per pad).

### 2.4 Community Forum (Anonymous Support)
An integrated Q&A message board to allow users to ask questions about menstrual health safely.
*   **Anonymous Posting (`POST /api/forum/post` & `reply`)**: Users can toggle `isAnonymous`. When enabled, the backend masks their identity by hashing the last 4 characters of their `userId` (e.g., generating a display name like "User #1a2b"). This encourages open discussion about sensitive topics.
*   **Ownership Security (`DELETE /api/forum/post/:postId`)**: Strict backend verification ensures that only the original author matching the JWT `userId` can delete a post.

### 2.5 Advanced AI Video Summarization (The AI Pipeline)
This represents the most complex engineering module in the application. It acts as an autonomous AI video editor.

*   **Endpoint (`POST /api/video/compose`)**: Asynchronous endpoint. It assigns a `jobId`, creates an isolated folder in `/storage/jobs/`, kicks off the advanced pipeline in the background, and returns `HTTP 202 Accepted`. Clients poll `GET /api/video/status/:jobId` to get real-time progress updates.

#### Deep Dive into the Pipeline (`processVideoAdvanced`):
1.  **AI Query Refinement**: The user's query (e.g., "cup hurt") is sent to a local Ollama LLM (`gemma3:1b`). The AI transforms it into an optimized YouTube search query (e.g., "menstrual cup hurts insertion pain guide"). If Hindi is detected (`lang=hi`), the AI translates and optimizes the query for Indian medical channels.
2.  **Source Identification (`yt-dlp`)**: The backend searches YouTube via CLI. It first tries the refined query with authenticated cookies. If it fails, it gracefully falls back to the unrefined query, and then a cookie-less query, ensuring it always finds a Video ID.
3.  **VTT Subtitle Extraction**: Downloads the video's auto-generated or manual WebVTT subtitles, prioritizing the requested language.
4.  **Multi-Tier AI Transcript Analysis**: 
    *   *Tier 1 (Context Caching - Gemini)*: Uploads the massive transcript to Gemini using Context Caching. It asks the LLM to locate 1 to 3 relevant segments (up to 180 seconds long) that directly answer the query, returning a rigid JSON array.
    *   *Tier 2 (Local LLM - Ollama)*: If Gemini fails, it chunks the transcript and feeds it to the local Ollama LLM as a fallback.
    *   *Tier 3 (Keyword Algorithmic Scoring)*: If all LLMs fail, a custom mathematical fallback algorithm scans the VTT file. This algorithm utilizes a custom stemming function, `rw(w)`, which manually strips suffixes (`ing`, `ed`, `s`, `es`). It then fetches contextual synonyms on-the-fly directly from the **Datamuse REST API** (`api.datamuse.com`) to score text blocks. The highest scoring 2-4 blocks are extracted as a failsafe to ensure the pipeline never breaks.
5.  **Surgical Extraction (`ffmpeg` + `yt-dlp`)**: Instead of wasting bandwidth downloading a 30-minute video, it pipes `ffmpeg` directly into the YouTube stream to extract exactly the 10-180 second clips the AI identified. 
6.  **Professional Merge (`ffmpeg`)**: The individual `clip_0.mp4`, `clip_1.mp4` isolated segments are concatenated using `ffmpeg -f concat` into a seamless `final.mp4` video summary. The job status is marked "completed".

#### Pipeline Latency & Bottlenecks (Why The Process Takes Time)
Generating a custom AI video is an extremely resource-intensive operation, typically taking between **45 seconds to over 2 minutes**. There are Several key bottlenecks and reasons for this latency:

1.  **AI Query Refinement (2 - 10 seconds)**: The initial step requires waking up the local Ollama instance (`gemma3:1b`). If the AI model isn't already loaded in memory (cold start), this introduces a brief delay.
2.  **Searching YouTube & Overcoming Rate Limits (3 - 15 seconds)**: `yt-dlp` must query YouTube's search engine. YouTube actively throttles automated scraping. The system tries multiple fallback methods (using cookies, then stripping cookies, then using unrefined queries) to punch through these blocks.
3.  **Subtitle Download (2 - 5 seconds)**: Fetching dynamic JSON/VTT subtitles from Google servers.
4.  **Massive LLM Context Processing (5 - 60+ seconds)**: Reading a raw 25,000+ character video transcript is the primary AI bottleneck.
    *   If **Cloud Gemini** is used, it takes 5-10s depending on Google's API network latency.
    *   If **Local Ollama** fallback triggers, the server's CPU/GPU is severely stressed scanning the massive `.vtt` file, which can block threads for up to 60+ seconds locally.
5.  **Surgical Video Slicing (15 - 45 seconds)**: The server commands `ffmpeg` to connect to YouTube streams, buffer the high-definition video data, and precisely slice out the 10-180 second micro-segments. Network bandwidth from Google servers directly dictates this speed. 
6.  **Video Transcoding & Merging (5 - 15 seconds)**: Concatenating three separate MP4 streams requires CPU cycles to stitch the audio/video formats cleanly together before finalizing `final.mp4`.

**How The Architecture Handles This Latency:**
If the backend attempted to force the mobile app to wait on a single `HTTP POST /compose` request for 2 minutes, the TCP connection would violently crash (timeout) on slow mobile networks. 

Instead, the backend uses **Asynchronous Polling Architectures**. It instantly responds with a `jobId` and `HTTP 202 Accepted`. This frees up the Kotlin App UI to run a `1000ms` polling loop (`GET /api/video/status/:jobId`), rendering an animated progress bar based on the exact backend bottleneck stage (e.g., *Job Progress 40% - "AI reading video transcript..."*) until the final asset drops.

---

## 4. Data Models (Database Schema)
The MongoDB database uses Mongoose schemas to safely structure your app data.

*   **Users:** Stores core authentication (`name`, `email`, hashed `password`) and dynamic tracking metrics (`age`, running `cycleDuration`, `lastPeriodDate`, `consecutiveCupMonths`, `currentBadge`, and `cupStartDate`).
*   **Periods:** Captures `userId`, active status flag `isActive`, exact timestamps (`startDate`, `endDate`, `expectedDate`), calculated properties (`differenceDays`, `status`), and arrays for period flow and `symptoms`.
*   **CupFeedback:** Associates with a specific `periodId` mapping the transition to cups (`usedCup`, `insertionEase`, `removalEase`, `comfortLevel`, `otherIssues`).
*   **ForumPosts:** Relational schemas for Q&A containing `question`, `category`, the original author's `askedBy` ID or `anonymousName`, and an array of nested `replies`.

## 5. Security & Static Media Delivery
*   **JWT Middleware Authenticator:** Virtually every `/api/period/`, `/api/forum/`, and `/api/feedback/` endpoint is locked behind the `authenticate(req, res, next)` function. It strictly intercepts requests, verifies the `Bearer <token>` against your `.env` `JWT_SECRET`, and securely injects the `req.userId` preventing cross-user data leaks.
*   **Static Media Hosting (`/media`)**: To allow the Kotlin frontend to actually stream the custom AI videos (`final.mp4`), your Express server binds `app.use('/media', express.static(.../storage))`. This safely exposes the `/storage/jobs/:jobId/final.mp4` file directory to the open web so Android ExoPlayer/MediaPlayer can fetch and buffer the video buffer stream.
*   **RapidAPI Bypass proxy (`/api/transcript/:videoId`)**: An isolated route configured to hide your RapidAPI keys (`youtube-transcriptor.p.rapidapi.com`) from the mobile client. It proxies transcript requests entirely server-side.
*   **Global Error Handling:** A centralized fallback middleware captures all `💥 Global errors` preventing unhandled promise rejections from crashing the Node.js Node process.
*   **Local Network Binding (`0.0.0.0`)**: The Express server explicitly binds to `0.0.0.0` instead of `localhost`. This is a critical architectural decision that allows physical Android devices and external emulators on the same Wi-Fi network to successfully communicate with the backend during development.

---

## 6. API Quick-Reference Sheet (For Kotlin Developers)

A quick mapping of all active endpoints to help the Android/Kotlin developers build Retrofit/OkHttp services.

| Endpoint | Method | Auth Req. | Payload / Params | Purpose |
| :--- | :--- | :--- | :--- | :--- |
| `/api/auth/signup` | `POST` | No | `{ name, email, password, age, lastPeriodDate, cycleDuration }` | Register new user |
| `/api/auth/login` | `POST` | No | `{ email, password }` | Login & receive JWT |
| `/api/auth/update` | `PUT` | Yes | `{ name, age, cycleDuration }` | Update profile settings |
| `/api/period/log` | `POST` | Yes | `{ startDate, expectedDate, flow, symptoms }` | Start a new period log |
| `/api/period/end` | `POST` | Yes | `{ endDate, usedCup }` | End an active period |
| `/api/period/history`| `GET` | Yes | None | List historical cycles |
| `/api/period/stats` | `GET` | Yes | None | Basic usage statistics |
| `/api/period/symptom`| `POST` | Yes | `{ symptom }` | Add symptom to active cycle |
| `/api/period/analysis`| `GET` | Yes | None | StdDev health regularity response |
| `/api/feedback/submit`| `POST` | Yes | `{ periodId, usedCup, insertionEase... }`| Submit cup experience feedback |
| `/api/feedback/impact`| `GET` | Yes | None | Returns `padsSaved`, `moneySavedRs` |
| `/api/feedback/badge` | `GET` | Yes | None | Returns `eco-warrior`, `master`, etc. |
| `/api/forum/post` | `POST` | Yes | `{ question, category, isAnonymous }` | Ask a community question |
| `/api/forum/reply/:id`| `POST` | Yes | `{ text, isAnonymous }` | Reply to a post |
| `/api/forum/posts` | `GET` | Yes | `?category=Optional` | Fetch community feed |
| `/api/forum/post/:id` | `DELETE`| Yes | None | Delete own post |
| `/api/forum/moderator`| `GET` | Yes | None | Contact info for app moderation |
| `*/compose` | `POST` | No | `{ query, lang }` | Trigger background AI video job |
| `/api/video/status/:id`| `GET` | No | (jobId in path) | Poll for processing % via `/video` |
| `/api/job/status/:id` | `GET` | No | (jobId in path) | Alternate alias for video polling |
| `/api/transcript/:id` | `GET` | No | (videoId in path) | Proxies RapidAPI transcripts |

*\*Note: `server.js` contains intelligent route aliasing so `POST /api/compose` instantly proxies directly into `videoRoutes`, bypassing the `/api/video` namespace standard temporarily. Additionally, `/api/job` functions as a full replica namespace pointing to `videoRoutes`.*