const mongoose = require('mongoose');
const bcrypt = require('bcryptjs');

const userSchema = new mongoose.Schema(
    {
        name: {
            type: String,
            required: [true, 'Name is required'],
            trim: true,
        },
        email: {
            type: String,
            required: [true, 'Email is required'],
            unique: true,
            lowercase: true,
            trim: true,
            match: [/^\S+@\S+\.\S+$/, 'Please enter a valid email'],
        },
        password: {
            type: String,
            required: [true, 'Password is required'],
            minlength: [6, 'Password must be at least 6 characters'],
        },
        age: {
            type: Number,
            required: [true, 'Age is required'],
            min: [10, 'Age must be at least 10'],
            max: [60, 'Age must be at most 60'],
        },
        lastPeriodDate: {
            type: Date,
            required: [true, 'Last period date is required'],
        },
        cycleDuration: {
            type: Number,
            required: [true, 'Cycle duration is required'],
            min: [15, 'Cycle duration must be at least 15 days'],
            max: [45, 'Cycle duration must be at most 45 days'],
            default: 28,
        },
        cupStartDate: {
            type: Date,
            default: null
        },
        consecutiveCupMonths: {
            type: Number,
            default: 0
        },
        currentBadge: {
            type: String,
            default: "none" 
        },
        periodLength: {
            type: Number,
            default: 5
        }
    },
    { timestamps: true }
);


userSchema.pre('save', async function (next) {
    if (!this.isModified('password')) return next();
    const salt = await bcrypt.genSalt(10);
    this.password = await bcrypt.hash(this.password, salt);
    next();
});


userSchema.methods.comparePassword = async function (candidatePassword) {
    return await bcrypt.compare(candidatePassword, this.password);
};

module.exports = mongoose.model('User', userSchema);
