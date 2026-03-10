# 🌙 Secret Circle - Complete Setup Guide

## Overview
Secret Circle is a multiplayer party game where players guess each other's secrets through rounds of Truth or Dare style challenges.

## Prerequisites
- Android device (Motorola or any Android 7.0+)
- USB cable
- Node.js and npm installed on your development machine
- Android SDK Tools (adb)

## Quick Start (Automated)

Run this single command to set up everything:

```bash
cd /media/aditya/Adi/SecretCircle
bash setup-and-run.sh
```

This will:
1. ✓ Check all prerequisites
2. ✓ Install backend dependencies
3. ✓ Build the Android app
4. ✓ Set up USB port forwarding
5. ✓ Install the app on your device
6. ✓ Start the backend server
7. ✓ Launch the app

## Manual Setup Steps

### Step 1: Connect Your Device
```bash
# Check device connection
adb devices
# You should see your device listed
```

### Step 2: Build the App
```bash
cd /media/aditya/Adi/SecretCircle
./gradlew clean assembleDebug
```

### Step 3: Install the App
```bash
# Forward port 3000 from device to localhost
adb reverse tcp:3000 tcp:3000

# Install the APK
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Step 4: Start Backend Server
```bash
cd /media/aditya/Adi/SecretCircle/backend
npm install
node server-mock.js
```

The server will start on `http://localhost:3000` and automatically forward to your device via adb reverse.

### Step 5: Launch the App
```bash
adb shell am start -n com.example.secretcircle/.MainActivity
```

## App Flow

1. **Splash Screen** - 2 second splash with the Secret Circle logo
2. **Login** - Choose an avatar and enter your nickname
3. **Home Screen** - View options to:
   - Create a new game room
   - Join an existing room with a code
   - View leaderboard
4. **Lobby** - Wait for other players (2-8 players)
5. **Submit Secret** - Submit your secret (text, voice, or video)
6. **Guess Round** - Guess whose secret it is
7. **Truth/Dare** - Answer truth questions or complete dares
8. **Results** - See scores and leaderboard

## Backend API Endpoints

### Authentication
- `POST /api/users/register` - Register/login a user

### Rooms
- `GET /api/rooms/:code` - Get room details
- `POST /api/rooms` - Create a new room

### Media
- `POST /api/media/voice` - Upload voice file
- `POST /api/media/video` - Upload video file

### Real-time Events (Socket.IO)
- `join-room` - Join a game room
- `submit-secret` - Submit your secret
- `submit-guess` - Submit your guess
- `chat-message` - Send chat message
- And more...

## Troubleshooting

### App Won't Connect to Backend
```bash
# Verify port forwarding is active
adb reverse --list

# Re-establish if needed
adb reverse tcp:3000 tcp:3000

# Check if backend is running
curl http://localhost:3000/health
```

### Backend Server Won't Start
```bash
# Check if port 3000 is already in use
lsof -i :3000

# Kill any existing process
pkill -f "node server-mock.js"

# Try running again
cd /media/aditya/Adi/SecretCircle/backend
node server-mock.js
```

### App Crashes on Launch
```bash
# Check device logs
adb logcat | grep secretcircle

# Clear app data and reinstall
adb uninstall com.example.secretcircle
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Monitoring & Debugging

### View Server Logs
```bash
tail -f /tmp/secret-circle-server.log
```

### Monitor Network Traffic (Device)
```bash
adb logcat | grep -i "secretcircle\|retrofit\|socket"
```

### Test API Manually
```bash
# Register user
curl -X POST http://localhost:3000/api/users/register \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","avatar":"avatar_1"}'

# Health check
curl http://localhost:3000/health
```

## Project Structure

```
SecretCircle/
├── app/                           # Android App (Kotlin + Jetpack)
│   ├── src/main/java/             # Source code
│   │   └── com/example/secretcircle/
│   │       ├── ui/                # UI Fragments & ViewModels
│   │       ├── data/              # Models & API services
│   │       ├── socket/            # Socket.IO manager
│   │       └── utils/             # Utilities
│   └── src/main/res/              # Resources (layouts, strings, etc)
│
├── backend/                       # Node.js Backend
│   ├── server-mock.js             # Mock server (in-memory, no MongoDB)
│   ├── routes/                    # API endpoints
│   ├── models/                    # Data models
│   ├── socket/                    # Socket.IO handlers
│   └── package.json               # Dependencies
│
└── setup-and-run.sh               # Automated setup script
```

## Architecture

### Frontend (Android)
- **Architecture**: MVVM with LiveData
- **Navigation**: Jetpack Navigation Component
- **Real-time**: Socket.IO for multiplayer events
- **API**: Retrofit for REST calls
- **Storage**: DataStore for user preferences

### Backend
- **Framework**: Express.js + Socket.IO
- **Storage**: In-memory (mock) - can be replaced with MongoDB
- **Features**: User management, room management, media upload, real-time events

## Features Implemented

✅ User registration with avatar selection
✅ Create and join game rooms
✅ Real-time player management
✅ Secret submission (text, voice, video placeholders)
✅ Guessing mechanism
✅ Truth or Dare questions
✅ Score tracking
✅ Leaderboard
✅ Real-time Socket.IO communication
✅ Error handling and validation

## Future Enhancements

- [ ] MongoDB integration for persistent storage
- [ ] AI-generated secrets using OpenAI API
- [ ] Voice/Video streaming with WebRTC
- [ ] User authentication & JWT tokens
- [ ] In-game chat
- [ ] Achievements & badges
- [ ] Social features (friends, invites)
- [ ] Push notifications

## License
Proprietary - Secret Circle Game

## Support
For issues or questions, check the logcat or backend server logs.

---

**Happy Gaming! 🎮🌙**

