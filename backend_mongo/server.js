const express = require('express');
const mongoose = require('mongoose');
const cors = require('cors');
require('dotenv').config();

const authRoutes = require('./routes/auth');
const periodRoutes = require('./routes/period');
const videoRoutes = require('./routes/video');
const feedbackRoutes = require('./routes/feedback');
const forumRoutes = require('./routes/forum');
const path = require('path');

const app = express();


app.use(cors());
app.use(express.json());

app.use('/media', express.static(path.resolve(__dirname, 'storage')));


app.use((req, res, next) => {
    console.log(`📥 ${req.method} ${req.url}`);
    next();
});


app.use('/api/auth', authRoutes);
app.use('/api/period', periodRoutes);
app.use('/api/video', videoRoutes);
app.use('/api/feedback', feedbackRoutes);
app.use('/api/forum', forumRoutes);
app.use('/api/job', videoRoutes);

app.post('/api/compose', (req, res, next) => {
    req.url = '/compose';
    videoRoutes(req, res, next);
});

app.get('/api/transcript/:videoId', async (req, res) => {
    try {
        const response = await fetch(`https://youtube-transcriptor.p.rapidapi.com/transcript?video_id=${req.params.videoId}&lang=en`, {
            method: 'GET',
            headers: {
                'X-RapidAPI-Key': '5224f3629cmsh7223cd04b052afap169205jsn593b2de9881d',
                'X-RapidAPI-Host': 'youtube-transcriptor.p.rapidapi.com'
            }
        });

        const data = await response.json();

        
        if (!data || !Array.isArray(data) || data.length === 0 || !data[0].transcription) {
            console.log(`ℹ️ No transcript for ${req.params.videoId}`);
            return res.json({ transcript: [] });
        }

        const formatted = data[0].transcription.map(t => ({
            text: t.text || "",
            start: parseFloat(t.start || 0),
            duration: parseFloat(t.duration || 0)
        }));

        res.json({ transcript: formatted });
    } catch (err) {
        console.error("Transcript Error:", err.message);
        res.json({ transcript: [] }); 
    }
});


app.get('/', (req, res) => {
    res.json({ message: 'Menstrual Cup Awareness API is running' });
});


app.use((err, req, res, next) => {
    console.error('💥 Global error:', err);
    res.status(err.status || 500).json({
        message: err.message || 'An unexpected server error occurred',
    });
});


const PORT = process.env.PORT || 5000;

mongoose
    .connect(process.env.MONGO_URI)
    .then(() => {
        console.log('✅ MongoDB connected successfully');
        app.listen(PORT, '0.0.0.0', () => {
            console.log(`🚀 Server running on port ${PORT} (all interfaces)`);
        });
    })
    .catch((err) => {
        console.error('❌ MongoDB connection error:', err.message);
        process.exit(1);
    });
