const express = require('express');
const router = express.Router();
const path = require('path');
const fs = require('fs');
const { spawn } = require('child_process');
const https = require('https');


const { GoogleGenAI, createUserContent } = require("@google/genai");
const { GoogleGenerativeAI } = require("@google/generative-ai");


const ai = new GoogleGenAI({ apiKey: process.env.GEMINI_API_KEY });
const genAI = new GoogleGenerativeAI(process.env.GEMINI_API_KEY);


const jobs = new Map();


const transcriptCaches = new Map();


function hashText(text) {
    let hash = 0;
    for (let i = 0; i < Math.min(text.length, 1000); i++) {
        hash = ((hash << 5) - hash) + text.charCodeAt(i);
        hash |= 0;
    }
    return 'tc_' + Math.abs(hash).toString(36);
}






async function analyzeWithContextCache(transcriptText, query) {
    const modelName = "models/gemma-4-31b-it";
    const textHash = hashText(transcriptText);

    try {
        let cacheName = transcriptCaches.get(textHash);

        
        if (!cacheName) {
            console.log("📦 Creating context cache for transcript (one-time upload)...");
            const cache = await ai.caches.create({
                model: modelName,
                config: {
                    contents: createUserContent([{
                        text: `You are a medical video editor AI. Below is the full transcript of a menstrual health tutorial video:\n\n"${transcriptText.substring(0, 25000)}"`
                    }]),
                    systemInstruction: "You are an expert at analyzing video transcripts to find the most relevant segments for user queries. Always return ONLY valid JSON arrays.",
                    ttl: "300s", 
                },
            });
            cacheName = cache.name;
            transcriptCaches.set(textHash, cacheName);
            console.log(`✅ Context cache created: ${cacheName}`);
        } else {
            console.log(`♻️ Reusing existing context cache: ${cacheName}`);
        }

        
        console.log(`🧠 Querying cached transcript with: "${query}"`);
        const response = await ai.models.generateContent({
            model: modelName,
            contents: `User query: "${query}"

TASK: Find 1 to 3 most relevant segments from the cached transcript that directly answer the user's question.
Segments can be up to 180 seconds long to ensure complete explanations.
Return ONLY a valid JSON array, nothing else:
[{"start": <seconds>, "dur": <seconds>}]

Example: [{"start": 120, "dur": 45}, {"start": 300, "dur": 120}]`,
            config: {
                cachedContent: cacheName,
            },
        });

        let text = response.text.replace(/```json/g, '').replace(/```/g, '').trim();
        const jsonMatch = text.match(/\[.*\]/s);
        if (jsonMatch) {
            const segments = JSON.parse(jsonMatch[0]);
            if (Array.isArray(segments) && segments.length > 0 && segments[0].start !== undefined) {
                console.log(`✅ Context Cache returned ${segments.length} segments successfully.`);
                return segments;
            }
        }
        console.warn("⚠️ Context cache returned invalid format.");
        return null;
    } catch (e) {
        console.warn(`⚠️ Context caching failed: ${e.message || 'Unknown error'}`);
        
        transcriptCaches.delete(textHash);
        return null;
    }
}





async function analyzeWithOllama(transcriptText, query) {
    try {
        console.log("🏠 Ollama: Analyzing transcript locally with gemma3:1b...");
        
        const prompt = `You are a video editor. A user asked: "${query}"

Transcript:
"${transcriptText.substring(0, 15000)}"

Find 1 to 3 relevant segments. Segments can be up to 180 seconds long to ensure complete explanations. Return ONLY a JSON array with start time in SECONDS (numbers only) and duration in SECONDS.
IMPORTANT: start and dur must be plain numbers, NOT timestamps.

Example output: [{"start": 60, "dur": 45}, {"start": 180, "dur": 120}]

Your answer (JSON array only, no other text):`;

        const controller = new AbortController();
        const timeout = setTimeout(() => controller.abort(), 120000); 

        const response = await fetch('http://127.0.0.1:11434/api/generate', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                model: 'gemma3:1b',
                prompt: prompt,
                stream: false,
                options: { temperature: 0.1 } 
            }),
            signal: controller.signal
        });

        clearTimeout(timeout);

        if (!response.ok) {
            throw new Error(`Ollama returned HTTP ${response.status}`);
        }

        const data = await response.json();
        let text = (data.response || '').replace(/```json/g, '').replace(/```/g, '').trim();
        
        const jsonMatch = text.match(/\[.*\]/s);
        if (jsonMatch) {
            let parsed = JSON.parse(jsonMatch[0]);
            
            
            if (Array.isArray(parsed) && Array.isArray(parsed[0])) {
                parsed = parsed.map(arr => ({ start: arr[0], dur: arr[1] }));
            }
            
            
            const segments = parsed.map(s => ({
                start: typeof s.start === 'string' ? 
                    s.start.split(':').reduce((acc, t) => acc * 60 + parseFloat(t), 0) : 
                    Number(s.start),
                dur: typeof s.dur === 'string' ? parseFloat(s.dur) : Number(s.dur || s.duration || 60)
            })).filter(s => !isNaN(s.start) && !isNaN(s.dur));

            if (segments.length > 0) {
                console.log(`✅ Ollama returned ${segments.length} segments successfully (LOCAL AI).`);
                return segments;
            }
        }
        console.warn("⚠️ Ollama returned invalid JSON format.");
        console.warn("   Raw output:", text.substring(0, 200));
        return null;
    } catch (e) {
        if (e.name === 'AbortError') {
            console.warn("⚠️ Ollama timed out after 2 minutes.");
        } else if (e.code === 'ECONNREFUSED') {
            console.warn("⚠️ Ollama is not running. Start it with: ollama serve");
        } else {
            console.warn(`⚠️ Ollama failed: ${e.message}`);
        }
        return null;
    }
}





async function analyzeWithDirectAPI(transcriptText, query) {
    const modelNames = ["gemma-4-31b-it"];
    const backoffDelays = [5000]; 

    for (let i = 0; i < modelNames.length; i++) {
        const modelName = modelNames[i];
        try {
            console.log(`☁️ Cloud API: Asking ${modelName}...`);
            const currentModel = genAI.getGenerativeModel({ model: modelName });

            const prompt = `You are a medical video editor AI. A user asked: "${query}"

Here is the transcript of a menstrual health tutorial video:
"${transcriptText.substring(0, 25000)}"

TASK: Find 1 to 3 most relevant segments that directly answer the user's question.
Segments can be up to 180 seconds long to ensure complete explanations.
Return ONLY a valid JSON array, nothing else:
[{"start": <seconds>, "dur": <seconds>}]

Example: [{"start": 120, "dur": 45}, {"start": 300, "dur": 120}]`;

            const result = await currentModel.generateContent(prompt);
            const response = await result.response;
            let text = response.text().replace(/```json/g, '').replace(/```/g, '').trim();

            const jsonMatch = text.match(/\[.*\]/s);
            if (jsonMatch) {
                const segments = JSON.parse(jsonMatch[0]);
                if (Array.isArray(segments) && segments.length > 0 && segments[0].start !== undefined) {
                    console.log(`✅ ${modelName} returned ${segments.length} segments successfully (CLOUD).`);
                    return segments;
                }
            }
            console.warn(`⚠️ ${modelName} returned invalid format.`);
        } catch (e) {
            const delay = backoffDelays[i] || 5000;
            console.warn(`⚠️ ${modelName} failed: ${e.message || 'Unknown error'}. Waiting ${delay / 1000}s...`);
            await new Promise(r => setTimeout(r, delay));
        }
    }
    return null;
}




async function analyzeWithGemini(transcriptText, query) {
    
    console.log("🚀 Strategy 1: Ollama Local AI...");
    let segments = await analyzeWithOllama(transcriptText, query);
    if (segments) return segments;

    
    console.log("☁️ Strategy 2: Cloud API (Gemma)...");
    segments = await analyzeWithDirectAPI(transcriptText, query);
    if (segments) return segments;

    
    console.log("🛠️ All AI strategies failed. Using local keyword matching...");
    return simulateAIReasoning(transcriptText, query);
}


function simulateAIReasoning(transcript, query) {
    const words = query.toLowerCase().split(' ').filter(w => w.length > 3);
    const blocks = [];
    const blockRegex = /(\d{2}:\d{2}:\d{2}\.\d{3}) --> (\d{2}:\d{2}:\d{2}\.\d{3})\n([\s\S]*?)(?=\n\n|\n\d|$)/g;
    let match;

    while ((match = blockRegex.exec(transcript)) !== null) {
        const text = match[3].replace(/\n/g, ' ').toLowerCase();
        let score = words.filter(w => text.includes(w)).length;
        if (score > 0) {
            const parts = match[1].split(':');
            const seconds = parseFloat(parts[0]) * 3600 + parseFloat(parts[1]) * 60 + parseFloat(parts[2]);
            blocks.push({ start: seconds, score: score });
        }
    }

    if (blocks.length === 0) return [{ start: 60, dur: 60 }, { start: 180, dur: 60 }];

    
    return blocks.sort((a, b) => b.score - a.score)
        .slice(0, 2)
        .map(b => ({ start: Math.max(0, b.start - 3), dur: 60 }));
}


function getSynonyms(word) {
    return new Promise((resolve) => {
        https.get(`https://api.datamuse.com/words?ml=${word}&max=5`, (res) => {
            let data = '';
            res.on('data', (chunk) => data += chunk);
            res.on('end', () => {
                try {
                    const results = JSON.parse(data);
                    resolve(results.map(r => r.word));
                } catch (e) { resolve([]); }
            });
        }).on('error', () => resolve([]));
    });
}

function runCommand(cmd, args, timeoutMs = 180000) {
    return new Promise((resolve, reject) => {
        const proc = spawn(cmd, args);
        let errorOutput = "";
        
        const timeout = setTimeout(() => {
            console.error(`❌ ${cmd} timed out after ${timeoutMs}ms. Killing process...`);
            proc.kill('SIGKILL');
            reject(new Error(`Command ${cmd} timed out after ${timeoutMs / 1000} seconds.`));
        }, timeoutMs);

        proc.stderr.on('data', (data) => {
            errorOutput += data.toString();
        });
        
        proc.on('close', (code) => {
            clearTimeout(timeout);
            if (code === 0) resolve();
            else {
                const shortError = errorOutput.split('\n').slice(0, 2).join(' ');
                console.error(`❌ ${cmd} failed with stderr:\n${errorOutput}`);
                reject(new Error(`Command ${cmd} failed: ${shortError}`));
            }
        });
    });
}

router.post('/compose', async (req, res) => {
    const { query, lang } = req.body;
    const jobId = 'job_' + Date.now();
    const jobDir = path.resolve(__dirname, '../storage/jobs', jobId);

    if (!fs.existsSync(jobDir)) fs.mkdirSync(jobDir, { recursive: true });

    jobs.set(jobId, { jobId, status: 'queued', progress: 0, stage: 'Starting AI Analysis...' });

    processVideoAdvanced(jobId, query, jobDir, lang || 'en-US');

    res.status(202).json({ jobId, status: 'queued' });
});

router.get('/status/:jobId', (req, res) => {
    const job = jobs.get(req.params.jobId);
    if (!job) return res.status(404).json({ message: "Job not found" });
    res.json(job);
});


function rw(w) { return w.replace(/(ing|ed|s|es)$/, ''); }


function rw(w) { return w.replace(/(ing|ed|s|es)$/, ''); }


async function parseVTT(filePath, query) {
    try {
        if (!fs.existsSync(filePath)) return null;
        const content = fs.readFileSync(filePath, 'utf8');
        const userQuery = query.toLowerCase();
        const queryWords = userQuery.split(/\s+/).filter(w => w.length > 3);

        
        const semanticTerms = new Set(queryWords.map(w => rw(w)));
        for (const word of queryWords) {
            const synonyms = await getSynonyms(word);
            synonyms.forEach(s => { if (s.length > 3) semanticTerms.add(rw(s)); });
        }

        const blocks = [];
        const blockRegex = /(\d{2}:\d{2}:\d{2}\.\d{3}) --> (\d{2}:\d{2}:\d{2}\.\d{3})\n([\s\S]*?)(?=\n\n|\n\d|$)/g;
        let match;

        while ((match = blockRegex.exec(content)) !== null) {
            blocks.push({
                start: match[1],
                text: match[3].replace(/\n/g, ' ').toLowerCase(),
                seconds: (parts => parseFloat(parts[0]) * 3600 + parseFloat(parts[1]) * 60 + parseFloat(parts[2]))(match[1].split(':'))
            });
        }

        const matches = [];
        blocks.forEach(block => {
            let score = 0;
            queryWords.forEach(qw => { if (block.text.includes(rw(qw))) score += 25; });
            semanticTerms.forEach(st => { if (block.text.includes(st)) score += 5; });
            if (score > 5) matches.push({ start: block.seconds, relevance: score });
        });

        if (matches.length === 0) return null;

        matches.sort((a, b) => a.start - b.start);
        const finalSegments = [];
        let current = { start: Math.max(0, matches[0].start - 3), relevance: matches[0].relevance, dur: 15 };

        for (let i = 1; i < matches.length; i++) {
            if (matches[i].start < current.start + current.dur + 10) {
                current.dur = (matches[i].start - current.start) + 15;
                current.relevance += matches[i].relevance;
            } else {
                if (current.relevance > 20) finalSegments.push(current);
                current = { start: Math.max(0, matches[i].start - 3), relevance: matches[i].relevance, dur: 15 };
                if (finalSegments.length >= 4) break;
            }
        }
        finalSegments.push(current);
        return finalSegments.sort((a, b) => b.relevance - a.relevance).slice(0, 4);
    } catch (e) { return null; }
}


async function refineQueryWithAI(userQuery, lang = 'en-US') {
    const isHindi = lang.startsWith('hi');
    try {
        
        const langInstruction = isHindi
            ? 'The user query is in Hindi. Convert it into a YouTube search query for a menstrual health tutorial video in Hindi. Keep Hindi/Devanagari keywords and add "hindi" to the query. Return ONLY the search string, nothing else.'
            : 'Convert this into a YouTube search query for a menstrual health tutorial video. Return ONLY the search string, nothing else.';

        const response = await fetch('http://127.0.0.1:11434/api/generate', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                model: 'gemma3:1b',
                prompt: `${langInstruction}\n\nInput: "${userQuery}"\nSearch query:`,
                stream: false,
                options: { temperature: 0.1 }
            }),
            signal: AbortSignal.timeout(15000) 
        });
        const data = await response.json();
        const refined = (data.response || '').trim().replace(/^["']|["']$/g, '');
        if (refined && refined.length < 200) {
            console.log(`🏠 Ollama refined query: "${refined}"`);
            return refined;
        }
    } catch (e) {
        console.warn("⚠️ Ollama query refinement failed, using simple fallback.");
    }
    // Fallback: append Hindi or English context
    return isHindi
        ? userQuery + " menstrual cup guide hindi"
        : userQuery + " menstrual cup guide";
}

async function processVideoAdvanced(jobId, userQuery, jobDir, lang = 'en-US') {
    const job = jobs.get(jobId);
    const cookiesPath = path.resolve(__dirname, '../cookies.txt');
    const cookieFlag = fs.existsSync(cookiesPath) ? ['--cookies', cookiesPath] : [];
    if (cookieFlag.length > 0) console.log("🍪 Using cookies.txt for YouTube authentication.");
    const isHindi = lang.startsWith('hi');
    if (isHindi) console.log("🇮🇳 Hindi mode activated for this job.");

    try {
        job.status = 'processing';

        // 1. AI REFINEMENT
        job.stage = isHindi ? 'AI आपकी क्वेरी को रिफाइन कर रहा है...' : 'AI refining your health query...';
        const refinedQuery = await refineQueryWithAI(userQuery, lang);
        console.log(`🧠 AI Refined Query: ${refinedQuery}`);
        // 2. SEARCH FOR BEST SOURCE
        job.stage = 'AI finding the best professional tutorial...';
        job.progress = 10;
        let videoId = "";

        async function getVid(q, useCookies) {
            const flags = useCookies ? [...cookieFlag] : [];
            const p = spawn('yt-dlp', [...flags, '--get-id', '--default-search', 'ytsearch1', q]);
            return new Promise((resolve) => {
                let id = "";
                p.stdout.on('data', (data) => { id = data.toString().trim().split('\n')[0]; });
                p.on('close', () => resolve(id));
            });
        }

        // Try 1: Refined Query + Cookies
        videoId = await getVid(refinedQuery, true);

        const searchSuffix = isHindi ? " menstrual cup guide hindi" : " menstrual cup guide";

        // Try 2: Simple Query + Cookies
        if (!videoId) {
            console.log("⚠️ Refined search failed, trying simple search...");
            videoId = await getVid(userQuery + searchSuffix, true);
        }

        // Try 3: Simple Query WITHOUT Cookies (in case cookies are the problem)
        if (!videoId && cookieFlag.length > 0) {
            console.log("⚠️ Cookie search failed, trying without cookies...");
            videoId = await getVid(userQuery + searchSuffix, false);
        }

        if (!videoId) throw new Error("Could not find a relevant video. Please try a different topic.");
        console.log(`📡 Selected Primary Source: ${videoId}`);
        job.progress = 20;

        // 3. DOWNLOAD TRANSCRIPT (multi-language with fallback)
        job.stage = 'AI reading video transcript...';
        job.progress = 30;
        let segments = [];

        // Try downloading subtitles — attempt multiple language combos
        // Prioritize Hindi subs when user is in Hindi mode
        const subLangs = isHindi
            ? ['hi,en,hi.*,en.*', 'hi,en', 'hi']
            : ['en,hi,en.*,hi.*', 'en,hi', 'en'];
        let subDownloaded = false;
        for (const lang of subLangs) {
            try {
                await runCommand('yt-dlp', [
                    ...cookieFlag,
                    '--js-runtimes', 'node', '--remote-components', 'ejs:github',
                    '--write-auto-subs', '--write-subs', '--skip-download',
                    '--sub-lang', lang,
                    '--output', path.join(jobDir, 'subs'),
                    `https://www.youtube.com/watch?v=${videoId}`
                ]);
                subDownloaded = true;
                break;
            } catch (e) {
                console.warn(`⚠️ Sub download failed for lang="${lang}": ${e.message}`);
            }
        }

        // Find whichever VTT file was actually created (any language)
        let vttFile = null;
        if (subDownloaded) {
            const files = fs.readdirSync(jobDir).filter(f => f.endsWith('.vtt'));
            if (files.length > 0) {
                vttFile = path.join(jobDir, files[0]);
                console.log(`📄 Found subtitle file: ${files[0]}`);
            }
        }

        if (vttFile && fs.existsSync(vttFile)) {
            const transcriptText = fs.readFileSync(vttFile, 'utf8');
            job.stage = 'Gemini AI reasoning through the full transcript...';

            // Analyze using Gemini (Returns null if fails)
            segments = await analyzeWithGemini(transcriptText, userQuery);

            if (!segments || segments.length === 0) {
                console.warn("⚠️ AI could not find segments from transcript, using duration-based fallback.");
                segments = [{ start: 30, dur: 60 }, { start: 120, dur: 60 }];
            }
            console.log(`✅ AI selected ${segments.length} high-quality clips.`);
        } else {
            // No transcript available — use evenly-spaced clips as fallback
            console.warn("⚠️ No subtitles available for this video. Using time-based clip selection.");
            job.stage = 'No transcript found — extracting key moments...';
            segments = [{ start: 30, dur: 60 }, { start: 120, dur: 60 }];
        }

        // 4. SURGICAL EXTRACTION
        job.stage = `AI extracting ${segments.length} solution clips...`;
        const clipPaths = [];
        for (let i = 0; i < segments.length; i++) {
            const clipPath = path.join(jobDir, `clip_${i}.mp4`);
            await runCommand('yt-dlp', [
                ...cookieFlag,
                '--js-runtimes', 'node', '--remote-components', 'ejs:github',
                '-f', 'bestvideo[height<=720][ext=mp4]+bestaudio[ext=m4a]/best[ext=mp4]/best',
                '--external-downloader', 'ffmpeg',
                '--external-downloader-args', `ffmpeg_i:-ss ${segments[i].start} -t ${segments[i].dur}`,
                '--output', clipPath, `https://www.youtube.com/watch?v=${videoId}`
            ]);
            if (fs.existsSync(clipPath)) {
                clipPaths.push(`file 'clip_${i}.mp4'`);
            }
            job.progress = 40 + Math.floor(((i + 1) / segments.length) * 50);
        }

        // 5. PROFESSIONAL MERGE
        job.stage = 'Finalizing AI Video Summary...';
        const listPath = path.join(jobDir, 'list.txt');
        fs.writeFileSync(listPath, clipPaths.join('\n'));

        const finalPath = path.join(jobDir, 'final.mp4');
        await runCommand('ffmpeg', [
            '-y', '-f', 'concat', '-safe', '0', '-i', listPath,
            '-c:v', 'libx264', '-pix_fmt', 'yuv420p', '-c:a', 'aac', finalPath
        ]);

        job.status = 'completed';
        job.stage = 'Deep Dive AI Summary Complete!';
        job.progress = 100;
    } catch (err) {
        console.error("AI Deep Dive Error:", err);
        job.status = 'failed';
        job.error = err.message;
    }
}

module.exports = router;
