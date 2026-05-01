const express = require('express');
const jwt = require('jsonwebtoken');
const ForumPost = require('../models/ForumPost');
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


const getAnonName = (userId) => {
    
    const hash = userId.toString().substring(userId.toString().length - 4);
    return `User #${hash}`;
};


router.get('/posts', authenticate, async (req, res) => {
    try {
        const { category } = req.query;
        const query = category && category !== 'All' ? { category } : {};
        const posts = await ForumPost.find(query).sort({ createdAt: -1 });
        res.status(200).json({ posts });
    } catch (err) {
        res.status(500).json({ message: 'Failed to fetch posts' });
    }
});


router.post('/post', authenticate, async (req, res) => {
    try {
        const { question, category, isAnonymous } = req.body;
        const user = await User.findById(req.userId);
        const displayName = isAnonymous === false ? user.name : getAnonName(req.userId);

        const post = await ForumPost.create({
            question,
            askedBy: req.userId,
            anonymousName: displayName,
            category: category || 'General'
        });
        res.status(201).json({ message: 'Post created', data: post });
    } catch (err) {
        res.status(500).json({ message: 'Failed to create post' });
    }
});


router.post('/reply/:postId', authenticate, async (req, res) => {
    try {
        const { text, isAnonymous } = req.body;
        const user = await User.findById(req.userId);
        const displayName = isAnonymous === false ? user.name : getAnonName(req.userId);

        const post = await ForumPost.findById(req.params.postId);
        if (!post) {
            return res.status(404).json({ message: 'Post not found' });
        }
        
        post.replies.push({
            text,
            repliedBy: req.userId,
            anonymousName: displayName
        });
        
        await post.save();
        res.status(200).json({ message: 'Reply added', data: post });
    } catch (err) {
        res.status(500).json({ message: 'Failed to add reply' });
    }
});


router.delete('/post/:postId', authenticate, async (req, res) => {
    try {
        const post = await ForumPost.findById(req.params.postId);
        if (!post) {
            return res.status(404).json({ message: 'Post not found' });
        }

        // Security: Check if original author
        if (post.askedBy.toString() !== req.userId) {
            return res.status(403).json({ message: 'Unauthorized: You can only delete your own posts' });
        }

        await ForumPost.findByIdAndDelete(req.params.postId);
        res.status(200).json({ message: 'Post deleted successfully' });
    } catch (err) {
        res.status(500).json({ message: 'Failed to delete post' });
    }
});


router.get('/moderator', authenticate, async (req, res) => {
    res.status(200).json({
        email: 'moderator@menstrualcupapp.com',
        phone: '+1-800-555-0199', 
        hours: 'Mon-Fri, 9AM-5PM'
    });
});

module.exports = router;
