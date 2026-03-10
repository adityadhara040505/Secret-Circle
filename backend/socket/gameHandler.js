const Room = require('../models/Room');
const Secret = require('../models/Secret');
const Guess = require('../models/Guess');
const User = require('../models/User');
const { v4: uuidv4 } = require('uuid');

// AI-generated fake secrets pool
const AI_SECRETS = [
    "I once stalked someone's Instagram for 2 hours straight.",
    "I told my parents I was at a friend's house but I was actually on a date.",
    "I've pretended to be sick just to avoid going to school.",
    "I once read someone else's diary without them knowing.",
    "I've googled myself more than 10 times.",
    "I pretended to like a gift I absolutely hated.",
    "I've eaten food that fell on the floor and told no one.",
    "Once I blamed my sibling for something I did wrong.",
    "I've cried at a commercial on TV more than once.",
    "I've memorized someone's Instagram grid without following them.",
    "I once skipped my college exam to binge-watch a show.",
    "I've accidentally liked an old photo while stalking someone's profile."
];

// Truth questions pool
const TRUTH_QUESTIONS = [
    "What is your biggest fear?",
    "Who in this room do you trust the least?",
    "What is the most embarrassing thing you've ever done?",
    "What is one secret you've never told anyone?",
    "Who was your first crush?",
    "What's the biggest lie you've ever told your parents?",
    "What bad habit do you have that no one knows about?",
    "Have you ever cheated in a test?",
    "What is the most childish thing you still do?",
    "What is something you pretend to like but actually hate?",
    "Who was the last person you were jealous of and why?",
    "What's one thing you would change about yourself?"
];

// Dare pool
const DARE_CHALLENGES = [
    "Send a funny selfie in the group right now.",
    "Say a tongue twister 3 times fast.",
    "Reveal your last Google search.",
    "Do 10 push-ups right now.",
    "Text your crush a random emoji right now.",
    "Call someone and say 'I miss you' immediately.",
    "Speak in an accent for the next 2 minutes.",
    "Sing the chorus of any song out loud.",
    "Share the last 3 photos in your gallery.",
    "Do your best impression of someone in this room.",
    "Post an embarrassing childhood photo on your story.",
    "Write a love poem about the person to your left in 60 seconds."
];

function generateRoomCode() {
    const chars = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789';
    let code = '';
    for (let i = 0; i < 6; i++) {
        code += chars.charAt(Math.floor(Math.random() * chars.length));
    }
    return code;
}

function getRandomItem(arr) {
    return arr[Math.floor(Math.random() * arr.length)];
}

module.exports = (io) => {
    // Store active timers per room
    const roomTimers = {};

    function clearRoomTimer(roomId) {
        if (roomTimers[roomId]) {
            clearTimeout(roomTimers[roomId]);
            delete roomTimers[roomId];
        }
    }

    async function broadcastRoomState(roomId) {
        try {
            const room = await Room.findById(roomId);
            if (room) {
                io.to(room.roomCode).emit('room_state', room);
            }
        } catch (err) {
            console.error('broadcastRoomState error:', err);
        }
    }

    async function startGuessingPhase(roomId, secretIndex) {
        try {
            const room = await Room.findById(roomId);
            if (!room) return;

            const secrets = await Secret.find({ roomId, roundNumber: room.currentRound })
                .sort({ createdAt: 1 });

            if (secretIndex >= secrets.length) {
                // All secrets revealed → finish round
                await Room.findByIdAndUpdate(roomId, { gameStatus: 'results' });
                await broadcastRoomState(roomId);
                io.to(room.roomCode).emit('round_results', {
                    players: room.players,
                    message: 'Round Complete!'
                });
                return;
            }

            const secret = secrets[secretIndex];
            const deadline = new Date(Date.now() + 30000); // 30 seconds

            await Room.findByIdAndUpdate(roomId, {
                gameStatus: 'guessing',
                currentSecretIndex: secretIndex,
                guessingDeadline: deadline,
                currentPhase: 'guessing'
            });

            const updatedRoom = await Room.findById(roomId);

            // Build options: all players + "AI Fake Secret"
            const options = room.players.map(p => ({
                userId: p.userId,
                username: p.username,
                avatar: p.avatar
            }));
            options.push({ userId: 'ai', username: '🤖 AI Fake Secret', avatar: 'avatar_ai' });

            // Shuffle options
            for (let i = options.length - 1; i > 0; i--) {
                const j = Math.floor(Math.random() * (i + 1));
                [options[i], options[j]] = [options[j], options[i]];
            }

            io.to(room.roomCode).emit('new_secret_reveal', {
                secret: {
                    id: secret._id,
                    type: secret.type,
                    content: secret.type === 'text' ? secret.content : null,
                    mediaUrl: secret.type !== 'text' ? secret.mediaUrl : null,
                    isAI: secret.isAI
                },
                options,
                deadline: deadline.toISOString(),
                secretIndex,
                totalSecrets: secrets.length
            });

            // Auto-advance after 30 seconds
            clearRoomTimer(roomId + '_guess');
            roomTimers[roomId + '_guess'] = setTimeout(async () => {
                await revealAnswer(roomId, secret._id.toString(), null);
            }, 31000);

        } catch (err) {
            console.error('startGuessingPhase error:', err);
        }
    }

    async function revealAnswer(roomId, secretId, guessedUserId) {
        try {
            clearRoomTimer(roomId + '_guess');
            const secret = await Secret.findById(secretId);
            if (!secret) return;

            const room = await Room.findById(roomId);
            if (!room) return;

            // Reveal result to all
            io.to(room.roomCode).emit('secret_revealed', {
                secretId,
                actualUserId: secret.isAI ? 'ai' : secret.userId.toString(),
                actualUsername: secret.isAI ? '🤖 AI Fake Secret' : secret.username,
                content: secret.content,
                mediaUrl: secret.mediaUrl
            });

        } catch (err) {
            console.error('revealAnswer error:', err);
        }
    }

    io.on('connection', (socket) => {
        console.log(`Socket connected: ${socket.id}`);

        // ─── CREATE ROOM ──────────────────────────────────────────────────────────
        socket.on('create_room', async (data) => {
            try {
                const { userId, username, avatar, maxPlayers } = data;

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
                        hasSubmitted: false,
                        socketId: socket.id
                    }]
                });

                await room.save();
                await User.findByIdAndUpdate(userId, { socketId: socket.id, isOnline: true });

                socket.join(roomCode);
                socket.emit('room_created', {
                    roomCode,
                    roomId: room._id,
                    room
                });
                console.log(`Room created: ${roomCode} by ${username}`);
            } catch (err) {
                console.error('create_room error:', err);
                socket.emit('error', { message: 'Failed to create room' });
            }
        });

        // ─── JOIN ROOM ────────────────────────────────────────────────────────────
        socket.on('join_room', async (data) => {
            try {
                const { roomCode, userId, username, avatar } = data;

                const room = await Room.findOne({ roomCode: roomCode.toUpperCase() });
                if (!room) {
                    socket.emit('join_error', { message: 'Room not found. Check the code!' });
                    return;
                }
                if (room.gameStatus !== 'waiting') {
                    socket.emit('join_error', { message: 'Game already started!' });
                    return;
                }
                if (room.players.length >= room.maxPlayers) {
                    socket.emit('join_error', { message: 'Room is full!' });
                    return;
                }

                // Check if already in room
                const alreadyIn = room.players.find(p => p.userId.toString() === userId);
                if (alreadyIn) {
                    alreadyIn.socketId = socket.id;
                    await room.save();
                    socket.join(roomCode);
                    socket.emit('join_success', { room });
                    return;
                }

                room.players.push({
                    userId,
                    username,
                    avatar: avatar || 'avatar_1',
                    score: 0,
                    isHost: false,
                    hasSubmitted: false,
                    socketId: socket.id
                });
                await room.save();
                await User.findByIdAndUpdate(userId, { socketId: socket.id, isOnline: true });

                socket.join(roomCode);
                socket.emit('join_success', { room });
                io.to(roomCode).emit('player_joined', {
                    username,
                    avatar,
                    players: room.players,
                    message: `${username} joined the circle! 🔮`
                });
                console.log(`${username} joined room ${roomCode}`);
            } catch (err) {
                console.error('join_room error:', err);
                socket.emit('error', { message: 'Failed to join room' });
            }
        });

        // ─── START GAME ───────────────────────────────────────────────────────────
        socket.on('start_game', async (data) => {
            try {
                const { roomId, userId } = data;
                const room = await Room.findById(roomId);

                if (!room) { socket.emit('error', { message: 'Room not found' }); return; }
                if (room.hostId.toString() !== userId) { socket.emit('error', { message: 'Only the host can start!' }); return; }
                if (room.players.length < 2) { socket.emit('error', { message: 'Need at least 2 players to start' }); return; }

                const submissionDeadline = new Date(Date.now() + 120000); // 2 minutes to submit
                await Room.findByIdAndUpdate(roomId, {
                    gameStatus: 'submitting',
                    currentRound: 1,
                    totalRounds: 1,
                    submissionDeadline,
                    currentPhase: 'submission'
                });

                // Reset all hasSubmitted
                await Room.findByIdAndUpdate(roomId,
                    { $set: { 'players.$[].hasSubmitted': false } }
                );

                io.to(room.roomCode).emit('game_started', {
                    message: 'Game started! Submit your secret 🤫',
                    deadline: submissionDeadline.toISOString(),
                    roundNumber: 1
                });
            } catch (err) {
                console.error('start_game error:', err);
                socket.emit('error', { message: 'Failed to start game' });
            }
        });

        // ─── SUBMIT SECRET ────────────────────────────────────────────────────────
        socket.on('submit_secret', async (data) => {
            try {
                const { roomId, userId, type, content, mediaUrl } = data;
                const room = await Room.findById(roomId);
                if (!room) { socket.emit('error', { message: 'Room not found' }); return; }

                // Check existing submission
                const existingSecret = await Secret.findOne({
                    roomId, userId, roundNumber: room.currentRound
                });
                if (existingSecret) {
                    socket.emit('error', { message: 'Already submitted!' });
                    return;
                }

                const player = room.players.find(p => p.userId.toString() === userId);
                const secret = new Secret({
                    roomId,
                    userId,
                    username: player ? player.username : 'Unknown',
                    type,
                    content: type === 'text' ? content : null,
                    mediaUrl: type !== 'text' ? mediaUrl : null,
                    isAI: false,
                    roundNumber: room.currentRound
                });
                await secret.save();

                // Mark player as submitted
                await Room.findOneAndUpdate(
                    { _id: roomId, 'players.userId': userId },
                    { $set: { 'players.$.hasSubmitted': true } }
                );

                const updatedRoom = await Room.findById(roomId);
                const submittedCount = updatedRoom.players.filter(p => p.hasSubmitted).length;
                const totalPlayers = updatedRoom.players.length;

                socket.emit('secret_submitted', { message: 'Secret submitted! 🤫' });
                io.to(room.roomCode).emit('submission_update', {
                    submittedCount,
                    totalPlayers
                });

                // Check if all submitted
                if (submittedCount >= totalPlayers) {
                    // Add AI fake secret
                    const aiSecret = new Secret({
                        roomId,
                        userId: room.hostId,
                        username: '🤖 AI',
                        type: 'text',
                        content: getRandomItem(AI_SECRETS),
                        isAI: true,
                        roundNumber: room.currentRound
                    });
                    await aiSecret.save();

                    // Start guessing phase after 3 seconds
                    setTimeout(async () => {
                        await startGuessingPhase(roomId, 0);
                    }, 3000);
                }
            } catch (err) {
                console.error('submit_secret error:', err);
                socket.emit('error', { message: 'Failed to submit secret' });
            }
        });

        // ─── SUBMIT GUESS ─────────────────────────────────────────────────────────
        socket.on('submit_guess', async (data) => {
            try {
                const { roomId, secretId, guessedUserId, guessingUserId } = data;
                const room = await Room.findById(roomId);
                const secret = await Secret.findById(secretId);

                if (!room || !secret) { socket.emit('error', { message: 'Invalid data' }); return; }

                const isCorrect = secret.isAI
                    ? guessedUserId === 'ai'
                    : secret.userId.toString() === guessedUserId;

                const pointsEarned = isCorrect ? 10 : 0;

                const guess = new Guess({
                    secretId,
                    roomId,
                    guessingUserId,
                    guessedUserId,
                    isCorrect,
                    pointsEarned,
                    roundNumber: room.currentRound
                });
                await guess.save();

                // Update score if correct
                if (isCorrect) {
                    await Room.findOneAndUpdate(
                        { _id: roomId, 'players.userId': guessingUserId },
                        { $inc: { 'players.$.score': 10 } }
                    );
                    await User.findByIdAndUpdate(guessingUserId, {
                        $inc: { score: 10, correctGuesses: 1 }
                    });
                }

                socket.emit('guess_result', {
                    isCorrect,
                    pointsEarned,
                    message: isCorrect ? '🎉 Correct! +10 points' : '❌ Wrong guess!'
                });

                if (!isCorrect) {
                    // Trigger Truth or Dare for wrong guesser
                    const truth = getRandomItem(TRUTH_QUESTIONS);
                    const dare = getRandomItem(DARE_CHALLENGES);
                    await Room.findByIdAndUpdate(roomId, { gameStatus: 'truth_dare' });

                    socket.emit('truth_or_dare_triggered', {
                        truth,
                        dare,
                        message: 'Wrong guess! Choose your fate...'
                    });
                }
            } catch (err) {
                console.error('submit_guess error:', err);
                socket.emit('error', { message: 'Failed to submit guess' });
            }
        });

        // ─── TRUTH OR DARE COMPLETED ─────────────────────────────────────────────
        socket.on('truth_dare_completed', async (data) => {
            try {
                const { roomId, userId, choice } = data;
                const room = await Room.findById(roomId);
                if (!room) return;

                io.to(room.roomCode).emit('truth_dare_done', {
                    username: data.username,
                    choice,
                    message: `${data.username} completed their ${choice}! 🎉`
                });

                // Continue to next secret
                await Room.findByIdAndUpdate(roomId, { gameStatus: 'guessing' });
                const nextIndex = (room.currentSecretIndex || 0) + 1;
                await startGuessingPhase(roomId, nextIndex);
            } catch (err) {
                console.error('truth_dare_completed error:', err);
            }
        });

        // ─── NEXT SECRET ─────────────────────────────────────────────────────────
        socket.on('next_secret', async (data) => {
            try {
                const { roomId } = data;
                const room = await Room.findById(roomId);
                if (!room) return;
                await startGuessingPhase(roomId, (room.currentSecretIndex || 0) + 1);
            } catch (err) {
                console.error('next_secret error:', err);
            }
        });

        // ─── REVEAL SECRET ANSWER ─────────────────────────────────────────────────
        socket.on('reveal_answer', async (data) => {
            try {
                const { roomId, secretId } = data;
                await revealAnswer(roomId, secretId, null);
            } catch (err) {
                console.error('reveal_answer error:', err);
            }
        });

        // ─── SEND REACTION ────────────────────────────────────────────────────────
        socket.on('send_reaction', (data) => {
            const { roomCode, emoji, username } = data;
            io.to(roomCode).emit('reaction_received', { emoji, username });
        });

        // ─── LEAVE ROOM ───────────────────────────────────────────────────────────
        socket.on('leave_room', async (data) => {
            try {
                const { roomId, userId, username, roomCode } = data;
                await Room.findByIdAndUpdate(roomId,
                    { $pull: { players: { userId } } }
                );
                socket.leave(roomCode);
                io.to(roomCode).emit('player_left', {
                    username,
                    message: `${username} left the circle`
                });
            } catch (err) {
                console.error('leave_room error:', err);
            }
        });

        // ─── GET LEADERBOARD ─────────────────────────────────────────────────────
        socket.on('get_leaderboard', async (data) => {
            try {
                const { roomId } = data;
                const room = await Room.findById(roomId);
                if (!room) return;
                const sorted = [...room.players].sort((a, b) => b.score - a.score);
                socket.emit('leaderboard_data', { players: sorted });
            } catch (err) {
                console.error('get_leaderboard error:', err);
            }
        });

        // ─── REQUEST TRUTH OR DARE ────────────────────────────────────────────────
        socket.on('get_truth_dare', (data) => {
            const truth = getRandomItem(TRUTH_QUESTIONS);
            const dare = getRandomItem(DARE_CHALLENGES);
            socket.emit('truth_dare_options', { truth, dare });
        });

        // ─── DISCONNECT ───────────────────────────────────────────────────────────
        socket.on('disconnect', async () => {
            try {
                console.log(`Socket disconnected: ${socket.id}`);
                await User.findOneAndUpdate({ socketId: socket.id }, { isOnline: false, socketId: null });
            } catch (err) {
                console.error('disconnect error:', err);
            }
        });
    });
};
