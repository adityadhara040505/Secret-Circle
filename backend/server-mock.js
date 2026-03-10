require('dotenv').config();
const express = require('express');
const http = require('http');
const { Server } = require('socket.io');
const cors = require('cors');
const morgan = require('morgan');
const path = require('path');
const { v4: uuidv4 } = require('uuid');

const app = express();
const server = http.createServer(app);
const io = new Server(server, {
    cors: {
        origin: '*',
        methods: ['GET', 'POST', 'PUT', 'DELETE'],
        allowedHeaders: ['Content-Type']
    },
    maxHttpBufferSize: 1e8,
    transports: ['websocket', 'polling']
});

// ─── In-Memory Data Storage ───────────────────────────────────────────────────
const inMemoryDB = {
    users: {},
    rooms: {},
    secrets: {},
    guesses: {}
};

// ─── Middleware ───────────────────────────────────────────────────────────────
app.use(cors());
app.use(express.json({ limit: '100mb' }));
app.use(express.urlencoded({ extended: true, limit: '100mb' }));
app.use(morgan('dev'));
app.use('/uploads', express.static(path.join(__dirname, 'uploads')));

// ─── Root Endpoint ────────────────────────────────────────────────────────────
app.get('/', (req, res) => {
    res.json({
        name: '🌙 Secret Circle Backend (In-Memory Mock)',
        version: '1.0.0',
        status: 'running',
        mode: 'DEVELOPMENT (No MongoDB)',
        endpoints: {
            health: '/health',
            users: '/api/users',
            rooms: '/api/rooms',
            media: '/api/media'
        }
    });
});

// ─── Health Check ─────────────────────────────────────────────────────────────
app.get('/health', (req, res) => {
    res.json({
        status: 'OK',
        time: new Date().toISOString(),
        db: 'in-memory',
        environment: process.env.NODE_ENV || 'development',
        port: process.env.PORT || 3000,
        mode: 'MOCK (Development)',
        stats: {
            users: Object.keys(inMemoryDB.users).length,
            rooms: Object.keys(inMemoryDB.rooms).length,
            secrets: Object.keys(inMemoryDB.secrets).length
        }
    });
});

// ─── User Routes ──────────────────────────────────────────────────────────────
app.post('/api/users/register', (req, res) => {
    try {
        const { username, avatar } = req.body;
        if (!username || username.trim().length < 2) {
            return res.status(400).json({ success: false, message: 'Invalid username' });
        }

        const userId = uuidv4();
        inMemoryDB.users[userId] = {
            id: userId,
            username: username.trim(),
            avatar: avatar || 'avatar_1',
            score: 0,
            gamesPlayed: 0,
            correctGuesses: 0,
            createdAt: new Date()
        };

        res.json({
            success: true,
            user: inMemoryDB.users[userId]
        });
    } catch (err) {
        res.status(500).json({ success: false, message: err.message });
    }
});

app.get('/api/users/:id', (req, res) => {
    try {
        const user = inMemoryDB.users[req.params.id];
        if (!user) return res.status(404).json({ success: false, message: 'User not found' });
        res.json({ success: true, user });
    } catch (err) {
        res.status(500).json({ success: false, message: err.message });
    }
});

app.get('/api/users', (req, res) => {
    try {
        const users = Object.values(inMemoryDB.users)
            .sort((a, b) => b.score - a.score)
            .slice(0, 50);
        res.json({ success: true, users });
    } catch (err) {
        res.status(500).json({ success: false, message: err.message });
    }
});

// ─── Room Routes ──────────────────────────────────────────────────────────────
function generateRoomCode() {
    const chars = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789';
    let code = '';
    for (let i = 0; i < 6; i++) {
        code += chars.charAt(Math.floor(Math.random() * chars.length));
    }
    return code;
}

app.post('/api/rooms', (req, res) => {
    try {
        const { userId, username, avatar, maxPlayers } = req.body;
        if (!userId || !username) {
            return res.status(400).json({ success: false, message: 'Missing fields' });
        }

        let roomCode;
        do {
            roomCode = generateRoomCode();
        } while (inMemoryDB.rooms[roomCode]);

        const roomId = uuidv4();
        inMemoryDB.rooms[roomCode] = {
            id: roomId,
            roomCode,
            hostId: userId,
            maxPlayers: maxPlayers || 8,
            gameStatus: 'waiting',
            currentRound: 0,
            players: [{
                userId,
                username,
                avatar: avatar || 'avatar_1',
                score: 0,
                isHost: true,
                hasSubmitted: false
            }],
            createdAt: new Date()
        };

        res.json({ success: true, roomCode, roomId, room: inMemoryDB.rooms[roomCode] });
    } catch (err) {
        res.status(500).json({ success: false, message: err.message });
    }
});

app.get('/api/rooms/:code', (req, res) => {
    try {
        const room = inMemoryDB.rooms[req.params.code.toUpperCase()];
        if (!room) return res.status(404).json({ success: false, message: 'Room not found' });
        res.json({ success: true, room });
    } catch (err) {
        res.status(500).json({ success: false, message: err.message });
    }
});

app.get('/api/rooms/id/:roomId', (req, res) => {
    try {
        const room = Object.values(inMemoryDB.rooms).find(r => r.id === req.params.roomId);
        if (!room) return res.status(404).json({ success: false, message: 'Room not found' });
        res.json({ success: true, room });
    } catch (err) {
        res.status(500).json({ success: false, message: err.message });
    }
});

app.post('/api/rooms/:code/join', (req, res) => {
    try {
        const { userId, username, avatar } = req.body;
        const room = inMemoryDB.rooms[req.params.code.toUpperCase()];

        if (!room) return res.status(404).json({ success: false, message: 'Room not found' });
        if (room.gameStatus !== 'waiting') return res.status(400).json({ success: false, message: 'Game already started' });
        if (room.players.length >= room.maxPlayers) return res.status(400).json({ success: false, message: 'Room full' });

        const existing = room.players.find(p => p.userId === userId);
        if (!existing) {
            room.players.push({
                userId,
                username,
                avatar: avatar || 'avatar_1',
                score: 0,
                isHost: false,
                hasSubmitted: false
            });
        }

        res.json({ success: true, room });
    } catch (err) {
        res.status(500).json({ success: false, message: err.message });
    }
});

// ─── Media Routes ─────────────────────────────────────────────────────────────
const multer = require('multer');
const fs = require('fs');

const uploadDir = path.join(__dirname, 'uploads');
if (!fs.existsSync(uploadDir)) fs.mkdirSync(uploadDir, { recursive: true });

const storage = multer.diskStorage({
    destination: (req, file, cb) => {
        const type = file.mimetype.startsWith('audio') ? 'audio' : 'video';
        const dir = path.join(uploadDir, type);
        if (!fs.existsSync(dir)) fs.mkdirSync(dir, { recursive: true });
        cb(null, dir);
    },
    filename: (req, file, cb) => {
        const ext = path.extname(file.originalname) || (file.mimetype.startsWith('audio') ? '.m4a' : '.mp4');
        cb(null, `${Date.now()}-${Math.random().toString(36).substr(2, 9)}${ext}`);
    }
});

const upload = multer({
    storage,
    limits: { fileSize: 100 * 1024 * 1024 }
});

app.post('/api/media/voice', upload.single('audio'), (req, res) => {
    try {
        if (!req.file) return res.status(400).json({ success: false, message: 'No file' });
        const url = `${req.protocol}://${req.get('host')}/uploads/audio/${req.file.filename}`;
        res.json({ success: true, url, filename: req.file.filename, size: req.file.size });
    } catch (err) {
        res.status(500).json({ success: false, message: err.message });
    }
});

app.post('/api/media/video', upload.single('video'), (req, res) => {
    try {
        if (!req.file) return res.status(400).json({ success: false, message: 'No file' });
        const url = `${req.protocol}://${req.get('host')}/uploads/video/${req.file.filename}`;
        res.json({ success: true, url, filename: req.file.filename, size: req.file.size });
    } catch (err) {
        res.status(500).json({ success: false, message: err.message });
    }
});

app.get('/api/media/stats/info', (req, res) => {
    try {
        let totalSize = 0, fileCount = 0;
        const walkDir = (dir) => {
            if (fs.existsSync(dir)) {
                fs.readdirSync(dir).forEach(file => {
                    const filePath = path.join(dir, file);
                    const stat = fs.statSync(filePath);
                    if (stat.isDirectory()) walkDir(filePath);
                    else { fileCount++; totalSize += stat.size; }
                });
            }
        };
        walkDir(uploadDir);
        res.json({ success: true, totalSize: (totalSize / 1024 / 1024).toFixed(2) + ' MB', fileCount });
    } catch (err) {
        res.status(500).json({ success: false, message: err.message });
    }
});

// ─── Socket.IO Game Handler ───────────────────────────────────────────────────
io.on('connection', (socket) => {
    console.log(`🔌 Socket connected: ${socket.id}`);

    socket.on('create_room', (data) => {
        try {
            const { userId, username, avatar, maxPlayers } = data;
            let roomCode;
            do {
                roomCode = generateRoomCode();
            } while (inMemoryDB.rooms[roomCode]);

            const roomId = uuidv4();
            inMemoryDB.rooms[roomCode] = {
                id: roomId,
                roomCode,
                hostId: userId,
                maxPlayers: maxPlayers || 8,
                gameStatus: 'waiting',
                currentRound: 0,
                players: [{
                    userId,
                    username,
                    avatar: avatar || 'avatar_1',
                    score: 0,
                    isHost: true,
                    hasSubmitted: false,
                    socketId: socket.id
                }],
                createdAt: new Date()
            };

            socket.join(roomCode);
            socket.emit('room_created', { roomCode, roomId, room: inMemoryDB.rooms[roomCode] });
            console.log(`✅ Room created: ${roomCode} by ${username}`);
        } catch (err) {
            socket.emit('error', { message: err.message });
        }
    });

    socket.on('join_room', (data) => {
        try {
            const { roomCode, userId, username, avatar } = data;
            const room = inMemoryDB.rooms[roomCode.toUpperCase()];

            if (!room) {
                socket.emit('join_error', { message: 'Room not found' });
                return;
            }
            if (room.gameStatus !== 'waiting') {
                socket.emit('join_error', { message: 'Game already started' });
                return;
            }

            const existing = room.players.find(p => p.userId === userId);
            if (!existing) {
                room.players.push({
                    userId,
                    username,
                    avatar: avatar || 'avatar_1',
                    score: 0,
                    isHost: false,
                    hasSubmitted: false,
                    socketId: socket.id
                });
            }

            socket.join(room.roomCode);
            socket.emit('join_success', { room });
            io.to(room.roomCode).emit('player_joined', {
                username,
                avatar,
                players: room.players,
                message: `${username} joined! 👋`
            });
            console.log(`✅ ${username} joined room ${roomCode}`);
        } catch (err) {
            socket.emit('error', { message: err.message });
        }
    });

    socket.on('start_game', (data) => {
        try {
            const { roomId, userId } = data;
            const room = Object.values(inMemoryDB.rooms).find(r => r.id === roomId);

            if (!room) {
                socket.emit('error', { message: 'Room not found' });
                return;
            }
            if (room.hostId !== userId) {
                socket.emit('error', { message: 'Only host can start' });
                return;
            }

            room.gameStatus = 'submitting';
            room.currentRound = 1;
            io.to(room.roomCode).emit('game_started', {
                message: 'Game started! Submit your secret 🤫',
                roundNumber: 1
            });
            console.log(`🎮 Game started in room ${room.roomCode}`);
        } catch (err) {
            socket.emit('error', { message: err.message });
        }
    });

    socket.on('submit_secret', (data) => {
        try {
            const { roomId, userId, type, content, mediaUrl } = data;
            const room = Object.values(inMemoryDB.rooms).find(r => r.id === roomId);

            if (!room) {
                socket.emit('error', { message: 'Room not found' });
                return;
            }

            const secretId = uuidv4();
            const player = room.players.find(p => p.userId === userId);
            inMemoryDB.secrets[secretId] = {
                id: secretId,
                roomId,
                userId,
                username: player?.username || 'Unknown',
                type,
                content: type === 'text' ? content : null,
                mediaUrl: type !== 'text' ? mediaUrl : null,
                isAI: false,
                roundNumber: room.currentRound
            };

            player.hasSubmitted = true;
            socket.emit('secret_submitted', { message: 'Secret submitted! 🤫' });
            io.to(room.roomCode).emit('submission_update', {
                submittedCount: room.players.filter(p => p.hasSubmitted).length,
                totalPlayers: room.players.length
            });
            console.log(`📝 Secret submitted by ${player?.username}`);
        } catch (err) {
            socket.emit('error', { message: err.message });
        }
    });

    socket.on('submit_guess', (data) => {
        try {
            const { roomId, secretId, guessedUserId, guessingUserId } = data;
            const secret = inMemoryDB.secrets[secretId];

            if (!secret) {
                socket.emit('error', { message: 'Secret not found' });
                return;
            }

            const isCorrect = secret.userId === guessedUserId;
            socket.emit('guess_result', {
                isCorrect,
                pointsEarned: isCorrect ? 10 : 0,
                message: isCorrect ? '🎉 Correct!' : '❌ Wrong guess!'
            });

            if (isCorrect) {
                const player = inMemoryDB.users[guessingUserId];
                if (player) player.score += 10;
            } else {
                socket.emit('truth_or_dare_triggered', {
                    truth: 'What is your biggest fear?',
                    dare: 'Do 10 push-ups right now',
                    message: 'Wrong guess! Choose your fate...'
                });
            }

            console.log(`✅ Guess submitted: ${isCorrect ? 'CORRECT' : 'WRONG'}`);
        } catch (err) {
            socket.emit('error', { message: err.message });
        }
    });

    socket.on('get_leaderboard', (data) => {
        try {
            const { roomId } = data;
            const room = Object.values(inMemoryDB.rooms).find(r => r.id === roomId);
            if (!room) return;

            const sorted = [...room.players].sort((a, b) => b.score - a.score);
            socket.emit('leaderboard_data', { players: sorted });
        } catch (err) {
            socket.emit('error', { message: err.message });
        }
    });

    socket.on('disconnect', () => {
        console.log(`🔌 Socket disconnected: ${socket.id}`);
    });
});

// ─── 404 Handler ──────────────────────────────────────────────────────────────
app.use((req, res) => {
    res.status(404).json({ success: false, message: 'Endpoint not found' });
});

// ─── Error Handler ────────────────────────────────────────────────────────────
app.use((err, req, res, next) => {
    console.error('❌ Error:', err);
    res.status(err.status || 500).json({ success: false, message: err.message || 'Server error' });
});

// ─── Start Server ─────────────────────────────────────────────────────────────
const PORT = process.env.PORT || 3000;

server.listen(PORT, '0.0.0.0', () => {
    console.log('\n═════════════════════════════════════════════════════════════');
    console.log('🚀 Secret Circle Backend is RUNNING (In-Memory Mock)');
    console.log('═════════════════════════════════════════════════════════════');
    console.log(`📡 Server: http://0.0.0.0:${PORT}`);
    console.log(`🔗 REST API: http://localhost:${PORT}/api`);
    console.log(`🎮 Socket.IO: ws://localhost:${PORT}`);
    console.log(`❤️  Health Check: http://localhost:${PORT}/health`);
    console.log(`📊 Mode: DEVELOPMENT (In-Memory, No MongoDB)`);
    console.log('═════════════════════════════════════════════════════════════\n');
});

process.on('SIGTERM', () => {
    console.log('Shutting down gracefully...');
    server.close(() => {
        console.log('✅ Server closed');
        process.exit(0);
    });
});

process.on('SIGINT', () => {
    console.log('Shutting down gracefully...');
    server.close(() => {
        console.log('✅ Server closed');
        process.exit(0);
    });
});

