const express = require('express');
const multer = require('multer');
const path = require('path');
const fs = require('fs');
const router = express.Router();

// Ensure uploads directory exists
const uploadDir = path.join(__dirname, '../uploads');
if (!fs.existsSync(uploadDir)) {
    fs.mkdirSync(uploadDir, { recursive: true });
}

// Configure multer storage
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

const fileFilter = (req, file, cb) => {
    if (file.mimetype.startsWith('audio/') || file.mimetype.startsWith('video/')) {
        cb(null, true);
    } else {
        cb(new Error('Only audio and video files allowed!'), false);
    }
};

const upload = multer({
    storage,
    fileFilter,
    limits: { fileSize: 100 * 1024 * 1024 } // 100MB max
});

// Get base URL for media
function getMediaUrl(req, type, filename) {
    return `${req.protocol}://${req.get('host')}/uploads/${type}/${filename}`;
}

// Upload voice secret
router.post('/voice', upload.single('audio'), (req, res) => {
    try {
        if (!req.file) {
            return res.status(400).json({ success: false, message: 'No file uploaded' });
        }
        const url = getMediaUrl(req, 'audio', req.file.filename);
        console.log(`✅ Voice uploaded: ${url}`);
        res.json({ success: true, url, filename: req.file.filename, size: req.file.size });
    } catch (err) {
        console.error('Voice upload error:', err);
        res.status(500).json({ success: false, message: err.message });
    }
});

// Upload video secret
router.post('/video', upload.single('video'), (req, res) => {
    try {
        if (!req.file) {
            return res.status(400).json({ success: false, message: 'No file uploaded' });
        }
        const url = getMediaUrl(req, 'video', req.file.filename);
        console.log(`✅ Video uploaded: ${url}`);
        res.json({ success: true, url, filename: req.file.filename, size: req.file.size });
    } catch (err) {
        console.error('Video upload error:', err);
        res.status(500).json({ success: false, message: err.message });
    }
});

// Download/stream media file
router.get('/:type/:filename', (req, res) => {
    try {
        const { type, filename } = req.params;
        if (!['audio', 'video'].includes(type)) {
            return res.status(400).json({ success: false, message: 'Invalid media type' });
        }

        // Prevent directory traversal attacks
        if (filename.includes('..') || filename.includes('/')) {
            return res.status(400).json({ success: false, message: 'Invalid filename' });
        }

        const filePath = path.join(uploadDir, type, filename);

        // Check if file exists
        if (!fs.existsSync(filePath)) {
            return res.status(404).json({ success: false, message: 'File not found' });
        }

        // Stream the file
        const fileSize = fs.statSync(filePath).size;
        const mimeType = type === 'audio' ? 'audio/mp4' : 'video/mp4';

        res.setHeader('Content-Type', mimeType);
        res.setHeader('Content-Length', fileSize);

        const stream = fs.createReadStream(filePath);
        stream.pipe(res);
    } catch (err) {
        console.error('Media download error:', err);
        res.status(500).json({ success: false, message: 'Server error' });
    }
});

// Delete media file (cleanup after game)
router.delete('/:type/:filename', (req, res) => {
    try {
        const { type, filename } = req.params;
        if (!['audio', 'video'].includes(type)) {
            return res.status(400).json({ success: false, message: 'Invalid media type' });
        }

        const filePath = path.join(uploadDir, type, filename);
        if (fs.existsSync(filePath)) {
            fs.unlinkSync(filePath);
            console.log(`🗑️ Deleted: ${filePath}`);
        }
        res.json({ success: true, message: 'File deleted' });
    } catch (err) {
        console.error('Media delete error:', err);
        res.status(500).json({ success: false, message: 'Server error' });
    }
});

// Get upload directory info
router.get('/stats/info', (req, res) => {
    try {
        let totalSize = 0;
        let fileCount = 0;

        const walkDir = (dir) => {
            const files = fs.readdirSync(dir);
            files.forEach(file => {
                const filePath = path.join(dir, file);
                const stat = fs.statSync(filePath);
                if (stat.isDirectory()) {
                    walkDir(filePath);
                } else {
                    fileCount++;
                    totalSize += stat.size;
                }
            });
        };

        if (fs.existsSync(uploadDir)) {
            walkDir(uploadDir);
        }

        res.json({
            success: true,
            totalSize: (totalSize / 1024 / 1024).toFixed(2) + ' MB',
            fileCount,
            uploadDir
        });
    } catch (err) {
        res.status(500).json({ success: false, message: 'Server error' });
    }
});

module.exports = router;
