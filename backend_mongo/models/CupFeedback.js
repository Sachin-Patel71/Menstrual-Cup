const mongoose = require('mongoose');

const cupFeedbackSchema = new mongoose.Schema({
    userId: {
        type: mongoose.Schema.Types.ObjectId,
        ref: 'User',
        required: true
    },
    periodId: {
        type: mongoose.Schema.Types.ObjectId,
        ref: 'Period',
        required: false 
    },
    usedCup: {
        type: Boolean,
        required: true
    },
    insertionEase: {
        type: Number,
        min: 1,
        max: 5,
        default: 0
    },
    removalEase: {
        type: Number,
        min: 1,
        max: 5,
        default: 0
    },
    comfortLevel: {
        type: Number,
        min: 1,
        max: 5,
        default: 0
    },
    otherIssues: {
        type: String,
        default: ""
    },
    createdAt: {
        type: Date,
        default: Date.now
    }
});

module.exports = mongoose.model('CupFeedback', cupFeedbackSchema);
