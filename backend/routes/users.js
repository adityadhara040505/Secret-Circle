const express = require('express');
const router = express.Router();
const User = require('../models/User');

// Register / login user (simple username-based for now)
router.post('/register', async (req, res) => {
    try {
        const { username, avatar } = req.body;
        if (!username || username.trim().length < 2) {
            return res.status(400).json({ success: false, message: 'Username must be at least 2 characters' });
        }

        let user = await User.findOne({ username: username.trim() });
        if (!user) {
            user = new User({
                username: username.trim(),
                avatar: avatar || 'avatar_1'
            });
            await user.save();
        }

        res.json({
            success: true,
            user: {
                id: user._id,
                username: user.username,
                avatar: user.avatar,
                score: user.score,
                gamesPlayed: user.gamesPlayed,
                correctGuesses: user.correctGuesses
            }
        });
    } catch (err) {
        console.error(err);
        res.status(500).json({ success: false, message: 'Server error' });
    }
});

// Get user by ID
router.get('/:id', async (req, res) => {
    try {
        const user = await User.findById(req.params.id);
        if (!user) return res.status(404).json({ success: false, message: 'User not found' });
        res.json({ success: true, user });
    } catch (err) {
        res.status(500).json({ success: false, message: 'Server error' });
    }
});

// Get top players (global leaderboard)
router.get('/', async (req, res) => {
    try {
        const users = await User.find({})
            .sort({ score: -1 })
            .limit(50)
            .select('username avatar score gamesPlayed correctGuesses');
        res.json({ success: true, users });
    } catch (err) {
        res.status(500).json({ success: false, message: 'Server error' });
    }
});

module.exports = router;
