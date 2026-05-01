const FAKE_TRANSCRIPT = `
00:00:10.000 --> 00:00:20.000
Welcome to our comprehensive guide on menstrual cups

00:00:25.000 --> 00:00:35.000
First lets talk about how to insert a menstrual cup properly

00:01:00.000 --> 00:01:15.000
The C-fold is the most common folding technique for beginners

00:01:30.000 --> 00:01:45.000
Hold the cup with the fold facing up and gently insert

00:02:00.000 --> 00:02:20.000
To remove the cup pinch the base and gently pull downward

00:03:00.000 --> 00:03:15.000
Cleaning your menstrual cup is essential for hygiene and safety
`;

async function testOllama() {
    console.log("🧪 Testing Ollama transcript analysis...\n");
    
    const query = "how to insert menstrual cup";
    const prompt = `You are a video editor. A user asked: "${query}"

Transcript:
"${FAKE_TRANSCRIPT}"

Find 3 relevant segments. Return ONLY a JSON array with start time in SECONDS (numbers only) and duration in SECONDS.
IMPORTANT: start and dur must be plain numbers, NOT timestamps.

Example output: [{"start": 60, "dur": 15}, {"start": 120, "dur": 20}, {"start": 180, "dur": 15}]

Your answer (JSON array only, no other text):`;

    try {
        console.log("📡 Sending to Ollama (gemma3:1b)...");
        const start = Date.now();
        
        const response = await fetch('http://127.0.0.1:11434/api/generate', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ model: 'gemma3:1b', prompt, stream: false, options: { temperature: 0.1 } })
        });

        const data = await response.json();
        const elapsed = ((Date.now() - start) / 1000).toFixed(1);

        console.log(`⏱️  Response time: ${elapsed}s`);
        console.log(`📝 Raw output: ${data.response}\n`);

        let text = (data.response || '').replace(/```json/g, '').replace(/```/g, '').trim();
        const jsonMatch = text.match(/\[.*\]/s);
        
        if (jsonMatch) {
            let parsed = JSON.parse(jsonMatch[0]);
            
            
            if (Array.isArray(parsed) && Array.isArray(parsed[0])) {
                parsed = parsed.map(arr => ({ start: arr[0], dur: arr[1] }));
            }
            
            
            const segments = parsed.map(s => ({
                start: typeof s.start === 'string' ? 
                    s.start.split(':').reduce((acc, t) => acc * 60 + parseFloat(t), 0) : Number(s.start),
                dur: typeof s.dur === 'string' ? parseFloat(s.dur) : Number(s.dur || s.duration || 15)
            })).filter(s => !isNaN(s.start) && !isNaN(s.dur));

            if (segments.length > 0) {
                console.log("✅ PASS — Valid segments:");
                segments.forEach((s, i) => console.log(`   Clip ${i+1}: start=${s.start}s, duration=${s.dur}s`));
            } else {
                console.log("❌ FAIL — No valid segments after normalization");
            }
        } else {
            console.log("❌ FAIL — Could not find JSON array in output");
        }
    } catch (e) {
        console.log("❌ FAIL:", e.message);
    }
}

testOllama();
