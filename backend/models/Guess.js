const mongoose = require('mongoose');

const guessSchema = new mongoose.Schema({
    secretId: {
        type: mongoose.Schema.Types.ObjectId,
        ref: 'Secret',
        required: true
    },
    roomId: {
        type: mongoose.Schema.Types.ObjectId,
        ref: 'Room',
        required: true
    },
    guessingUserId: {
        type: mongoose.Schema.Types.ObjectId,
        ref: 'User',
        required: true
    },
    guessedUserId: {
        type: mongoose.Schema.Types.ObjectId,
        ref: 'User'
    },
    isCorrect: {
        type: Boolean,
        required: true
    },
    pointsEarned: {
        type: Number,
        default: 0
    },
    roundNumber: Number
}, { timestamps: true });

module.exports = mongoose.model('Guess', guessSchema);
