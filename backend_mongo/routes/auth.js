const express = require('express');
const jwt = require('jsonwebtoken');
const User = require('../models/User');

const router = express.Router();


const generateToken = (userId) => {
    return jwt.sign({ id: userId }, process.env.JWT_SECRET, { expiresIn: '7d' });
};


router.post('/signup', async (req, res) => {
    try {
        console.log('📝 Signup attempt body:', req.body);
        const { name, email, password, age, lastPeriodDate, cycleDuration } = req.body;

        
        const existingUser = await User.findOne({ email });
        if (existingUser) {
            console.log('⚠️ Signup failed: User already exists');
            return res.status(400).json({ message: 'User already exists with this email' });
        }

        
        const user = await User.create({
            name,
            email,
            password,
            age,
            lastPeriodDate,
            cycleDuration: cycleDuration || 28,
        });

        
        const token = generateToken(user._id);

        res.status(201).json({
            message: 'User registered successfully',
            token,
            user: {
                id: user._id,
                name: user.name,
                email: user.email,
                age: user.age,
                lastPeriodDate: user.lastPeriodDate,
                cycleDuration: user.cycleDuration,
            },
        });
        console.log('✅ Signup successful, response sent to client');
    } catch (error) {
        console.error('❌ Signup detail error:', error);

        
        if (error.name === 'ValidationError') {
            const messages = Object.values(error.errors).map((err) => err.message);
            return res.status(400).json({ message: messages.join(', ') });
        }

        
        if (error.code === 11000) {
            return res.status(400).json({ message: 'User already exists with this email' });
        }

        res.status(500).json({ message: 'Server error: ' + error.message });
    }
});


router.post('/login', async (req, res) => {
    try {
        console.log('🔑 Login attempt:', req.body.email);
        const { email, password } = req.body;

        
        const user = await User.findOne({ email });
        if (!user) {
            console.log('⚠️ Login failed: User not found');
            return res.status(400).json({ message: 'Invalid email or password' });
        }

        
        const isMatch = await user.comparePassword(password);
        if (!isMatch) {
            console.log('⚠️ Login failed: Invalid password');
            return res.status(400).json({ message: 'Invalid email or password' });
        }

        
        const token = generateToken(user._id);

        console.log('✅ Login successful for:', email);
        res.status(200).json({
            message: 'Login successful',
            token,
            user: {
                id: user._id,
                name: user.name,
                email: user.email,
                age: user.age,
                lastPeriodDate: user.lastPeriodDate,
                cycleDuration: user.cycleDuration,
            },
        });
    } catch (error) {
        console.error('❌ Login error:', error);
        res.status(500).json({ message: 'Server error. Please try again.' });
    }
});


const authenticate = (req, res, next) => {
    const authHeader = req.headers.authorization;
    if (!authHeader || !authHeader.startsWith('Bearer ')) return res.status(401).json({ message: 'Unauthorized' });
    try {
        const token = authHeader.split(' ')[1];
        const decoded = jwt.verify(token, process.env.JWT_SECRET);
        req.userId = decoded.id;
        next();
    } catch (err) { return res.status(401).json({ message: 'Invalid token' }); }
};


router.put('/update', authenticate, async (req, res) => {
    try {
        const { name, age, cycleDuration } = req.body;
        const updatedUser = await User.findByIdAndUpdate(
            req.userId,
            { name, age, cycleDuration },
            { new: true }
        );
        res.json({ message: "Profile updated successfully", user: updatedUser });
    } catch (error) {
        res.status(500).json({ message: "Update failed: " + error.message });
    }
});

module.exports = router;
