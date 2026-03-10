const mongoose = require('mongoose');

const playerSchema = new mongoose.Schema({
    userId: { type: mongoose.Schema.Types.ObjectId, ref: 'User' },
    username: String,
    avatar: String,
    score: { type: Number, default: 0 },
    isHost: { type: Boolean, default: false },
    hasSubmitted: { type: Boolean, default: false },
    socketId: String
});

const roomSchema = new mongoose.Schema({
    roomCode: {
        type: String,
        required: true,
        unique: true,
        uppercase: true,
        length: 6
    },
    hostId: {
        type: mongoose.Schema.Types.ObjectId,
        ref: 'User',
        required: true
    },
    players: [playerSchema],
    maxPlayers: {
        type: Number,
        default: 8,
        min: 4,
        max: 10
    },
    gameStatus: {
        type: String,
        enum: ['waiting', 'submitting', 'guessing', 'truth_dare', 'results', 'finished'],
        default: 'waiting'
    },
    currentRound: {
        type: Number,
        default: 0
    },
    totalRounds: {
        type: Number,
        default: 0
    },
    currentSecretIndex: {
        type: Number,
        default: 0
    },
    currentPhase: {
        type: String,
        enum: ['submission', 'reveal', 'guessing', 'result'],
        default: 'submission'
    },
    submissionDeadline: Date,
    guessingDeadline: Date
}, { timestamps: true });

module.exports = mongoose.model('Room', roomSchema);
