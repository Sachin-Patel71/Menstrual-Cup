const express = require('express');
const jwt = require('jsonwebtoken');
const Period = require('../models/Period');
const User = require('../models/User');

const router = express.Router();


const authenticate = (req, res, next) => {
    const authHeader = req.headers.authorization;
    if (!authHeader || !authHeader.startsWith('Bearer ')) {
        return res.status(401).json({ message: 'Unauthorized' });
    }

    const token = authHeader.split(' ')[1];
    try {
        const decoded = jwt.verify(token, process.env.JWT_SECRET);
        req.userId = decoded.id;
        next();
    } catch (err) {
        return res.status(401).json({ message: 'Invalid token' });
    }
};


router.post('/log', authenticate, async (req, res) => {
    try {
        const { startDate, expectedDate, flow, symptoms } = req.body;

        
        const actual = new Date(startDate);
        const expected = new Date(expectedDate);
        const diffMs = actual - expected;
        const diffDays = Math.round(diffMs / (1000 * 60 * 60 * 24));

        let status = "On Time";
        if (diffDays < -1) status = `${Math.abs(diffDays)} Days Early`;
        else if (diffDays > 1) status = `${diffDays} Days Late`;
        else status = "On Time";

        const newPeriod = await Period.create({
            userId: req.userId,
            startDate,
            expectedDate,
            differenceDays: diffDays,
            status,
            flow: flow || "None",
            symptoms: symptoms || []
        });

        
        
        const lastPeriods = await Period.find({ userId: req.userId })
            .sort({ startDate: -1 })
            .limit(4); 

        if (lastPeriods.length >= 2) {
            let totalDays = 0;
            let count = 0;
            for (let i = 0; i < lastPeriods.length - 1; i++) {
                const d1 = new Date(lastPeriods[i+1].startDate);
                const d2 = new Date(lastPeriods[i].startDate);
                const diff = Math.round((d2 - d1) / (1000 * 60 * 60 * 24));
                if (diff >= 15 && diff <= 45) { 
                    totalDays += diff;
                    count++;
                }
            }
            if (count > 0) {
                const newAvg = Math.round(totalDays / count);
                await User.findByIdAndUpdate(req.userId, { 
                    lastPeriodDate: startDate,
                    cycleDuration: newAvg 
                });
                console.log(`📊 New cycle duration for ${req.userId}: ${newAvg} days`);
            } else {
                await User.findByIdAndUpdate(req.userId, { lastPeriodDate: startDate });
            }
        } else {
            await User.findByIdAndUpdate(req.userId, { lastPeriodDate: startDate });
        }

        res.status(201).json({
            message: 'Period logged successfully',
            data: newPeriod
        });
    } catch (err) {
        console.error("Log error:", err);
        res.status(500).json({ message: 'Failed to log period data' });
    }
});


router.post('/end', authenticate, async (req, res) => {
    try {
        const { endDate, usedCup } = req.body;
        const active = await Period.findOneAndUpdate(
            { userId: req.userId, isActive: true },
            { 
                endDate, 
                isActive: false, 
                usedCup: usedCup || false 
            },
            { new: true, sort: { startDate: -1 } }
        );

        if (!active) {
            return res.status(404).json({ message: "No active period to end." });
        }

        res.json({ message: "Period ended successfully.", data: active });
    } catch (err) {
        console.error("End period error:", err);
        res.status(500).json({ message: 'Failed to end period' });
    }
});


router.get('/history', authenticate, async (req, res) => {
    try {
        const history = await Period.find({ userId: req.userId }).sort({ startDate: -1 });
        res.status(200).json({ history });
    } catch (err) {
        console.error("History fetch error:", err);
        res.status(500).json({ message: 'Failed to fetch history' });
    }
});


router.get('/stats', authenticate, async (req, res) => {
    try {
        const periods = await Period.find({ userId: req.userId, isActive: false });
        const total = periods.length;
        const cupUsedCount = periods.filter(p => p.usedCup).length;
        
        res.json({
            totalPeriods: total,
            cupUsedCount: cupUsedCount,
            percentage: total > 0 ? Math.round((cupUsedCount / total) * 100) : 0
        });
    } catch (err) {
        res.status(500).json({ message: 'Failed to fetch stats' });
    }
});


router.post('/symptom', authenticate, async (req, res) => {
    try {
        const { symptom } = req.body;
        const active = await Period.findOneAndUpdate(
            { userId: req.userId, isActive: true },
            { $addToSet: { symptoms: symptom } },
            { new: true, sort: { startDate: -1 } }
        );

        if (!active) {
            return res.status(404).json({ message: "No active period to log symptoms." });
        }

        res.json({ message: "Symptom logged successfully.", data: active });
    } catch (err) {
        console.error("Symptom log error:", err);
        res.status(500).json({ message: 'Failed to log symptom' });
    }
});


router.get('/analysis', authenticate, async (req, res) => {
    try {
        const history = await Period.find({ userId: req.userId }).sort({ startDate: 1 });
        if (history.length < 2) {
            return res.json({ 
                status: "Insufficient Data", 
                message: "Log at least 2 cycles to see your health analysis.",
                regularity: "Calculating..."
            });
        }

        const cycleLengths = [];
        for (let i = 0; i < history.length - 1; i++) {
            const d1 = new Date(history[i].startDate);
            const d2 = new Date(history[i+1].startDate);
            const diff = Math.round((d2 - d1) / (1000 * 60 * 60 * 24));
            if (diff >= 15 && diff <= 45) cycleLengths.add(diff);
        }

        const avg = cycleLengths.reduce((a, b) => a + b, 0) / cycleLengths.length;
        const variance = cycleLengths.reduce((a, b) => a + Math.pow(b - avg, 2), 0) / cycleLengths.length;
        const stdDev = Math.sqrt(variance);

        let status = "Regular";
        let msg = "Your cycle is very consistent. This is a sign of good hormonal balance.";
        
        if (stdDev > 5) {
            status = "Irregular";
            msg = "Your cycle length varies significantly. This is common, but you may want to discuss it with a doctor if it persists.";
        } else if (stdDev > 2) {
            status = "Slightly Irregular";
            msg = "Small variations are normal and can be caused by stress, travel, or diet changes.";
        }

        res.json({
            avgLength: Math.round(avg),
            variation: stdDev.toFixed(1),
            status: status,
            message: msg,
            cycleCount: cycleLengths.length
        });
    } catch (err) {
        res.status(500).json({ message: 'Failed to analyze data' });
    }
});

module.exports = router;
