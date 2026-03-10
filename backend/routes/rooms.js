const express = require('express');
const router = express.Router();
const Room = require('../models/Room');
const Secret = require('../models/Secret');
const User = require('../models/User');
const { v4: uuidv4 } = require('uuid');

function generateRoomCode() {
    const chars = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789';
    let code = '';
    for (let i = 0; i < 6; i++) {
        code += chars.charAt(Math.floor(Math.random() * chars.length));
    }
    return code;
}

// Create a new room (REST API alternative)
router.post('/', async (req, res) => {
    try {
        const { userId, username, avatar, maxPlayers } = req.body;
        if (!userId || !username) {
            return res.status(400).json({ success: false, message: 'Missing required fields' });
        }

        let roomCode;
        let exists = true;
        while (exists) {
            roomCode = generateRoomCode();
            const existing = await Room.findOne({ roomCode, gameStatus: { $ne: 'finished' } });
            exists = !!existing;
        }

        const room = new Room({
            roomCode,
            hostId: userId,
            maxPlayers: maxPlayers || 8,
            players: [{
                userId,
                username,
                avatar: avatar || 'avatar_1',
                score: 0,
                isHost: true,
                hasSubmitted: false
            }]
        });

        await room.save();
        res.json({
            success: true,
            roomCode,
            roomId: room._id,
            room
        });
    } catch (err) {
        console.error('POST /rooms error:', err);
        res.status(500).json({ success: false, message: 'Server error: ' + err.message });
    }
});

// Get room by code
router.get('/:code', async (req, res) => {
    try {
        const room = await Room.findOne({ roomCode: req.params.code.toUpperCase() })
            .populate('hostId', 'username avatar');
        if (!room) return res.status(404).json({ success: false, message: 'Room not found' });
        res.json({ success: true, room });
    } catch (err) {
        res.status(500).json({ success: false, message: 'Server error' });
    }
});

// Get room by ID
router.get('/id/:roomId', async (req, res) => {
    try {
        const room = await Room.findById(req.params.roomId)
            .populate('hostId', 'username avatar');
        if (!room) return res.status(404).json({ success: false, message: 'Room not found' });
        res.json({ success: true, room });
    } catch (err) {
        res.status(500).json({ success: false, message: 'Server error' });
    }
});

// Get secrets for a room & round (only after reveal)
router.get('/:roomId/secrets/:round', async (req, res) => {
    try {
        const secrets = await Secret.find({
            roomId: req.params.roomId,
            roundNumber: parseInt(req.params.round),
            isRevealed: true
        }).populate('userId', 'username avatar');
        res.json({ success: true, secrets });
    } catch (err) {
        res.status(500).json({ success: false, message: 'Server error' });
    }
});

// Join room (REST API alternative)
router.post('/:code/join', async (req, res) => {
    try {
        const { userId, username, avatar } = req.body;
        const room = await Room.findOne({ roomCode: req.params.code.toUpperCase() });

        if (!room) {
            return res.status(404).json({ success: false, message: 'Room not found' });
        }
        if (room.gameStatus !== 'waiting') {
            return res.status(400).json({ success: false, message: 'Game already started' });
        }
        if (room.players.length >= room.maxPlayers) {
            return res.status(400).json({ success: false, message: 'Room is full' });
        }

        const alreadyIn = room.players.find(p => p.userId.toString() === userId);
        if (!alreadyIn) {
            room.players.push({
                userId,
                username,
                avatar: avatar || 'avatar_1',
                score: 0,
                isHost: false,
                hasSubmitted: false
            });
            await room.save();
        }

        res.json({ success: true, room, message: 'Joined successfully' });
    } catch (err) {
        console.error('POST /rooms/:code/join error:', err);
        res.status(500).json({ success: false, message: 'Server error' });
    }
});

module.exports = router;
