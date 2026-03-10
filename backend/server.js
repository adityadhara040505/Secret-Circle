require('dotenv').config();
const express = require('express');
const http = require('http');
const { Server } = require('socket.io');
const mongoose = require('mongoose');
const cors = require('cors');
const morgan = require('morgan');
const path = require('path');

const app = express();
const server = http.createServer(app);
const io = new Server(server, {
    cors: {
        origin: '*',
        methods: ['GET', 'POST', 'PUT', 'DELETE'],
        allowedHeaders: ['Content-Type']
    },
    maxHttpBufferSize: 1e8, // 100MB for media chunks
    transports: ['websocket', 'polling']
});

// ─── Middleware ────────────────────────────────────────────────────────────────
app.use(cors());
app.use(express.json({ limit: '100mb' }));
app.use(express.urlencoded({ extended: true, limit: '100mb' }));
app.use(morgan('dev'));

// Serve uploaded media files statically
app.use('/uploads', express.static(path.join(__dirname, 'uploads')));

// Root endpoint for debugging
app.get('/', (req, res) => {
    res.json({
        name: '🌙 Secret Circle Backend',
        version: '1.0.0',
        status: 'running',
        endpoints: {
            health: '/health',
            users: '/api/users',
            rooms: '/api/rooms',
            media: '/api/media'
        }
    });
});

// ─── Routes ───────────────────────────────────────────────────────────────────
app.use('/api/users', require('./routes/users'));
app.use('/api/rooms', require('./routes/rooms'));
app.use('/api/media', require('./routes/media'));

// Health check with detailed info
app.get('/health', (req, res) => {
    const mongoStatus = mongoose.connection.readyState;
    const statusMap = { 0: 'disconnected', 1: 'connected', 2: 'connecting', 3: 'disconnecting' };

    res.json({
        status: 'OK',
        time: new Date().toISOString(),
        db: statusMap[mongoStatus],
        environment: process.env.NODE_ENV || 'development',
        port: process.env.PORT || 3000,
        message: '🌙 Secret Circle Backend (In-Memory Mock)'
    });
});

// 404 handler
app.use((req, res) => {
    res.status(404).json({ success: false, message: 'Endpoint not found' });
});

// Error handler
app.use((err, req, res, next) => {
    console.error('❌ Error:', err);
    res.status(err.status || 500).json({
        success: false,
        message: err.message || 'Server error'
    });
});

// ─── Socket.IO Game Handler ────────────────────────────────────────────────────
require('./socket/gameHandler')(io);

// ─── MongoDB Connection ────────────────────────────────────────────────────────
const MONGO_URI = process.env.MONGO_URI;
const PORT = process.env.PORT || 3000;

if (!MONGO_URI) {
    console.error('❌ MONGO_URI not found in .env file!');
    process.exit(1);
}

console.log('\n📝 Environment Configuration:');
console.log(`   MONGO_URI: ${MONGO_URI.substring(0, 50)}...`);
console.log(`   NODE_ENV: ${process.env.NODE_ENV || 'development'}`);
console.log(`   PORT: ${PORT}\n`);

// Connect to MongoDB with retry logic
const connectToMongoDB = (retries = 5, delay = 3000) => {
    mongoose.connect(MONGO_URI, {
        retryWrites: true,
        w: 'majority',
        serverSelectionTimeoutMS: 10000,
        socketTimeoutMS: 10000,
        connectTimeoutMS: 10000
    }).then(() => {
        console.log('✅ MongoDB Connected to Atlas');
        console.log(`   Database: ${mongoose.connection.name}`);
        console.log(`   Collections: Users, Rooms, Secrets, Guesses\n`);

        server.listen(PORT, '0.0.0.0', () => {
            console.log('═════════════════════════════════════════════════════════════');
            console.log('🚀 Secret Circle Server is RUNNING');
            console.log('═════════════════════════════════════════════════════════════');
            console.log(`📡 Server: http://0.0.0.0:${PORT}`);
            console.log(`🔗 REST API: http://localhost:${PORT}/api`);
            console.log(`🎮 Socket.IO: ws://localhost:${PORT}`);
            console.log(`❤️  Health Check: http://localhost:${PORT}/health`);
            console.log('═════════════════════════════════════════════════════════════\n');
        });
    }).catch((err) => {
        if (retries > 0) {
            console.warn(`⚠️  MongoDB connection attempt failed. Retrying in ${delay/1000}s... (${retries} retries left)`);
            setTimeout(() => connectToMongoDB(retries - 1, delay), delay);
        } else {
            console.error('❌ MongoDB connection failed after all retries:', err.message);
            console.error('📌 Troubleshooting:');
            console.error('   1. Check MongoDB Atlas connection string in .env');
            console.error('   2. Verify network access is whitelisted in MongoDB Atlas');
            console.error('   3. Ensure you have internet connection');
            console.error('   4. Try: npm install mongoose --save\n');
            process.exit(1);
        }
    });
};

connectToMongoDB();

// Graceful shutdown
process.on('SIGTERM', () => {
    console.log('SIGTERM received, shutting down gracefully...');
    server.close(() => {
        mongoose.connection.close();
        console.log('✅ Server closed');
        process.exit(0);
    });
});

process.on('SIGINT', () => {
    console.log('SIGINT received, shutting down gracefully...');
    server.close(() => {
        mongoose.connection.close();
        console.log('✅ Server closed');
        process.exit(0);
    });
});



