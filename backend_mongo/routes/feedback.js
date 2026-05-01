const express = require('express');
const jwt = require('jsonwebtoken');
const CupFeedback = require('../models/CupFeedback');
const User = require('../models/User');
const Period = require('../models/Period');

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

router.post('/submit', authenticate, async (req, res) => {
    try {
        const { periodId, usedCup, insertionEase, removalEase, comfortLevel, otherIssues } = req.body;

        const feedback = await CupFeedback.create({
            userId: req.userId,
            periodId,
            usedCup,
            insertionEase: insertionEase || 0,
            removalEase: removalEase || 0,
            comfortLevel: comfortLevel || 0,
            otherIssues: otherIssues || ""
        });

        
        if (periodId) {
            await Period.findByIdAndUpdate(periodId, { usedCup });
        }

        const user = await User.findById(req.userId);
        
        let newBadge = user.currentBadge;
        let consecutiveMonths = user.consecutiveCupMonths;

        if (usedCup) {
            if (!user.cupStartDate) {
                user.cupStartDate = new Date();
            }
            consecutiveMonths += 1; 
            
            
            
            
            if (consecutiveMonths >= 6) {
                newBadge = "eco-warrior";
            } else if (consecutiveMonths >= 4) {
                newBadge = "master";
            } else if (consecutiveMonths >= 2) {
                newBadge = "beginner";
            }

        } else {
            
            consecutiveMonths = 0;
            
        }

        await User.findByIdAndUpdate(req.userId, {
            consecutiveCupMonths: consecutiveMonths,
            currentBadge: newBadge,
            ...(usedCup && !user.cupStartDate ? { cupStartDate: new Date() } : {})
        });

        res.status(201).json({ message: 'Feedback submitted successfully', data: feedback, badge: newBadge });
    } catch (err) {
        console.error(err);
        res.status(500).json({ message: 'Failed to submit feedback' });
    }
});

router.get('/history', authenticate, async (req, res) => {
    try {
        const history = await CupFeedback.find({ userId: req.userId }).sort({ createdAt: -1 });
        res.status(200).json({ history });
    } catch (err) {
        res.status(500).json({ message: 'Failed to fetch feedback history' });
    }
});

router.get('/impact', authenticate, async (req, res) => {
    try {
        
        const count = await CupFeedback.countDocuments({ userId: req.userId, usedCup: true });
        
        
        
        const padsSaved = count * 15;
        
        const plasticSavedKg = (padsSaved * 5) / 1000;
        
        const moneySavedRs = padsSaved * 5;

        res.status(200).json({
            cupCycles: count,
            padsSaved,
            plasticSavedKg,
            moneySavedRs
        });
    } catch (err) {
        res.status(500).json({ message: 'Failed to calculate impact' });
    }
});

router.get('/badge', authenticate, async (req, res) => {
    try {
        const user = await User.findById(req.userId);
        res.status(200).json({
            currentBadge: user.currentBadge || "none",
            consecutiveCupMonths: user.consecutiveCupMonths || 0,
            cupStartDate: user.cupStartDate
        });
    } catch (err) {
        res.status(500).json({ message: 'Failed to fetch badge info' });
    }
});

module.exports = router;
