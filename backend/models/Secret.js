const mongoose = require('mongoose');

const secretSchema = new mongoose.Schema({
    roomId: {
        type: mongoose.Schema.Types.ObjectId,
        ref: 'Room',
        required: true
    },
    userId: {
        type: mongoose.Schema.Types.ObjectId,
        ref: 'User',
        required: true
    },
    username: String,
    type: {
        type: String,
        enum: ['text', 'voice', 'video'],
        required: true
    },
    content: {
        type: String,
        default: null // for text secrets
    },
    mediaUrl: {
        type: String,
        default: null // for voice/video
    },
    isAI: {
        type: Boolean,
        default: false
    },
    isRevealed: {
        type: Boolean,
        default: false
    },
    roundNumber: {
        type: Number,
        required: true
    }
}, { timestamps: true });

module.exports = mongoose.model('Secret', secretSchema);
