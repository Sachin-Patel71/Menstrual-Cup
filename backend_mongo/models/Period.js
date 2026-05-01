const mongoose = require('mongoose');

const periodSchema = new mongoose.Schema({
    userId: {
        type: mongoose.Schema.Types.ObjectId,
        ref: 'User',
        required: true
    },
    startDate: {
        type: String, 
        required: true
    },
    endDate: {
        type: String 
    },
    expectedDate: {
        type: String 
    },
    differenceDays: {
        type: Number, 
        default: 0
    },
    status: {
        type: String, 
        required: true
    },
    flow: {
        type: String, 
        enum: ["Light", "Medium", "Heavy", "None"],
        default: "None"
    },
    symptoms: {
        type: [String], 
        default: []
    },
    isActive: {
        type: Boolean,
        default: true
    },
    usedCup: {
        type: Boolean,
        default: false
    },
    createdAt: {
        type: Date,
        default: Date.now
    }
});

module.exports = mongoose.model('Period', periodSchema);
