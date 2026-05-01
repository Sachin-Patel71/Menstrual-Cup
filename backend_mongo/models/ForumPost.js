const mongoose = require('mongoose');

const forumPostSchema = new mongoose.Schema({
    question: {
        type: String,
        required: true
    },
    askedBy: {
        type: mongoose.Schema.Types.ObjectId,
        ref: 'User',
        required: true
    },
    anonymousName: {
        type: String, 
        required: true
    },
    replies: [{
        text: String,
        repliedBy: {
            type: mongoose.Schema.Types.ObjectId,
            ref: 'User'
        },
        anonymousName: String,
        createdAt: {
            type: Date,
            default: Date.now
        }
    }],
    category: {
        type: String, 
        default: "General"
    },
    createdAt: {
        type: Date,
        default: Date.now
    }
});

module.exports = mongoose.model('ForumPost', forumPostSchema);
