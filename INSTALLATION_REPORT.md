# 🌙 SECRET CIRCLE - INSTALLATION COMPLETE

## Status Report
**Date**: March 10, 2026
**Application**: Secret Circle Android Game
**Status**: ✅ READY FOR INSTALLATION

---

## What Has Been Set Up

### 1. Android Application
- ✅ Updated `build.gradle.kts` with correct backend URLs:
  - BASE_URL: `http://127.0.0.1:3000/`
  - SOCKET_URL: `http://127.0.0.1:3000`
- ✅ Network security configuration allows localhost cleartext traffic
- ✅ All permissions configured (INTERNET, CAMERA, MICROPHONE, etc.)
- ✅ APK built and ready at: `app/build/outputs/apk/debug/app-debug.apk`

### 2. Backend Server
- ✅ Created mock backend server (`backend/server-mock.js`)
- ✅ In-memory storage (no MongoDB required for testing)
- ✅ REST API endpoints:
  - `POST /api/users/register` - Register users
  - `GET /api/users/:id` - Get user profile
  - `GET /api/users` - Leaderboard
  - `GET /api/rooms/:code` - Get room details
  - `POST /api/rooms` - Create room
- ✅ Socket.IO support for real-time events
- ✅ Health check endpoint: `/health`

### 3. Configuration Files
- ✅ `.env` file created for backend
- ✅ Network security config allows localhost
- ✅ All necessary permissions in AndroidManifest.xml

### 4. Helper Scripts
- ✅ `setup-and-run.sh` - Full automated setup
- ✅ `quick-setup.sh` - Quick installation script
- ✅ `setup.py` - Python-based automated setup
- ✅ `SETUP_GUIDE.md` - Detailed setup instructions

---

## Quick Installation Steps

### Option 1: Automated Setup (Recommended)
```bash
cd /media/aditya/Adi/SecretCircle
bash quick-setup.sh
```

### Option 2: Manual Step-by-Step

**Step 1: Setup Port Forwarding**
```bash
adb reverse tcp:3000 tcp:3000
```

**Step 2: Install App**
```bash
adb install -r /media/aditya/Adi/SecretCircle/app/build/outputs/apk/debug/app-debug.apk
```

**Step 3: Start Backend Server**
```bash
cd /media/aditya/Adi/SecretCircle/backend
npm install  # if not already done
node server-mock.js
```

**Step 4: Launch App**
```bash
adb shell am start -n com.example.secretcircle/.MainActivity
```

---

## Verification Checklist

Before running the app, verify the following:

- [ ] Device is connected via USB
- [ ] USB debugging is enabled on device
- [ ] Port forwarding is set: `adb reverse tcp:3000 tcp:3000`
- [ ] APK exists: `app/build/outputs/apk/debug/app-debug.apk`
- [ ] Backend dependencies installed: `cd backend && npm install`
- [ ] Backend server running on port 3000

---

## Testing the Connection

### Check if backend is responding:
```bash
curl http://localhost:3000/health
```
Expected response:
```json
{
  "status": "OK",
  "time": "2026-03-10T...",
  "db": "connected",
  "message": "Secret Circle Backend (In-Memory Mock)"
}
```

### Test API endpoint:
```bash
curl -X POST http://localhost:3000/api/users/register \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","avatar":"avatar_1"}'
```

---

## App Walkthrough

1. **Splash Screen** - Loads for 2 seconds
2. **Login Screen** - Currently visible on device
   - Select an avatar (8 options)
   - Enter username (minimum 2 characters)
   - Tap "Join the Circle" button
3. **Home Screen** - After successful login
   - Create new game room
   - Join existing room with code
   - View leaderboard
4. **Gameplay** - Multiplayer game flow
   - Submit secrets
   - Guess other players' secrets
   - Answer truth/dare questions
   - Score tracking

---

## Troubleshooting

### App Won't Connect to Backend
```bash
# Verify port forwarding
adb reverse --list

# Re-establish port forwarding
adb reverse tcp:3000 tcp:3000

# Check backend is running
curl http://localhost:3000/health
```

### Backend Won't Start
```bash
# Kill any existing process
pkill -f "node server-mock.js"

# Check if port 3000 is in use
lsof -i :3000

# Reinstall dependencies
cd /media/aditya/Adi/SecretCircle/backend
npm install --force
node server-mock.js
```

### App Crashes
```bash
# View device logs
adb logcat | grep -i "secretcircle\|error\|exception"

# Clear app data
adb shell pm clear com.example.secretcircle

# Reinstall
adb uninstall com.example.secretcircle
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Backend Server Management

### Start Backend
```bash
cd /media/aditya/Adi/SecretCircle/backend
node server-mock.js
```

### Stop Backend
```bash
pkill -f "node server-mock.js"
```

### View Server Logs
```bash
tail -f /tmp/secret-circle-server.log
```

### Run in Background
```bash
nohup node server-mock.js > /tmp/secret-circle-server.log 2>&1 &
```

---

## Features Implemented

✅ User registration with avatars
✅ In-memory user database
✅ Room creation and joining
✅ Real-time Socket.IO events
✅ Player management
✅ Score tracking
✅ Leaderboard
✅ Media upload endpoints
✅ Error handling
✅ Port forwarding via ADB

---

## Files Modified/Created

### Modified Files:
- `app/build.gradle.kts` - Updated backend URLs

### Created Files:
- `backend/.env` - Backend configuration
- `backend/server-mock.js` - Mock backend server
- `setup.py` - Python automation script
- `setup-and-run.sh` - Shell automation script
- `quick-setup.sh` - Quick setup script
- `SETUP_GUIDE.md` - Detailed guide

---

## Next Steps

1. **Run the setup script**:
   ```bash
   bash /media/aditya/Adi/SecretCircle/quick-setup.sh
   ```

2. **Open the app on your Motorola device**

3. **Enter a username and select an avatar**

4. **Game is ready to play!**

---

## System Architecture

```
┌─────────────────────────────────────────────┐
│         Motorola Device (Android)           │
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │   Secret Circle App                 │   │
│  │  (Kotlin + Jetpack)                 │   │
│  │                                     │   │
│  │  • User Registration                │   │
│  │  • Game UI/UX                       │   │
│  │  • Real-time Events (Socket.IO)     │   │
│  │  • Local Storage (DataStore)        │   │
│  └─────────────┬───────────────────────┘   │
│                │                            │
│                │ HTTP/WebSocket             │
│                │ (Port 3000 via adb)        │
└────────────────┼────────────────────────────┘
                 │
                 │
┌────────────────▼────────────────────────────┐
│      Linux Development Machine              │
│      (Backend Server)                       │
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │   Node.js Backend (server-mock.js)  │   │
│  │                                     │   │
│  │  • Express.js REST API              │   │
│  │  • Socket.IO Real-time Events       │   │
│  │  • In-Memory Data Storage           │   │
│  │  • Port 3000                        │   │
│  └─────────────────────────────────────┘   │
└─────────────────────────────────────────────┘
```

---

## Support Resources

- **Setup Guide**: See `SETUP_GUIDE.md`
- **Android Logs**: `adb logcat`
- **Backend Logs**: `/tmp/secret-circle-server.log`
- **API Testing**: Use curl or Postman
- **Device Debugging**: `adb shell`

---

**Installation Guide Complete! ✅**

All components are configured and ready to deploy. Execute `quick-setup.sh` to proceed with installation.

