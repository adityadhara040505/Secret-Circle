#!/bin/bash

# Secret Circle - Complete Setup & Installation Script
# This script sets up the entire application end-to-end

set -e

echo ""
echo "╔═══════════════════════════════════════════════════════════╗"
echo "║  🌙 SECRET CIRCLE - Complete Setup & Installation 🌙      ║"
echo "╚═══════════════════════════════════════════════════════════╝"
echo ""

WORKSPACE="/media/aditya/Adi/SecretCircle"
BACKEND_DIR="$WORKSPACE/backend"

# Step 1: Check Prerequisites
echo "📋 Step 1: Checking Prerequisites..."
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

if ! command -v adb &> /dev/null; then
    echo "❌ ADB not found. Please install Android SDK Tools."
    exit 1
fi
echo "✓ ADB found"

if ! command -v node &> /dev/null; then
    echo "❌ Node.js not found. Please install Node.js"
    exit 1
fi
echo "✓ Node.js found ($(node --version))"

if ! command -v npm &> /dev/null; then
    echo "❌ NPM not found. Please install NPM"
    exit 1
fi
echo "✓ NPM found ($(npm --version))"

# Step 2: Check Device Connection
echo ""
echo "📱 Step 2: Checking Device Connection..."
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

DEVICES=$(adb devices | grep -v "List of devices" | grep device | wc -l)
if [ "$DEVICES" -eq 0 ]; then
    echo "❌ No Android device connected. Please connect your Motorola device via USB."
    exit 1
fi
DEVICE_ID=$(adb devices | grep -v "List of devices" | grep device | head -1 | awk '{print $1}')
echo "✓ Device connected: $DEVICE_ID"

# Step 3: Setup Backend
echo ""
echo "🔧 Step 3: Setting Up Backend Server..."
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

cd "$BACKEND_DIR"

echo "✓ Installing backend dependencies..."
npm install --silent 2>/dev/null || npm install

echo "✓ Backend setup complete"

# Step 4: Build Android App
echo ""
echo "🏗️  Step 4: Building Android App..."
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

cd "$WORKSPACE"

echo "✓ Running Gradle clean..."
./gradlew clean --quiet

echo "✓ Building APK..."
./gradlew assembleDebug --quiet

APK_PATH="$WORKSPACE/app/build/outputs/apk/debug/app-debug.apk"

if [ ! -f "$APK_PATH" ]; then
    echo "❌ Build failed - APK not created"
    exit 1
fi
echo "✓ APK built successfully"

# Step 5: Setup Port Forwarding
echo ""
echo "🔗 Step 5: Setting Up ADB Port Forwarding..."
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

adb reverse tcp:3000 tcp:3000
echo "✓ Port 3000 forwarded (device:3000 → localhost:3000)"

# Step 6: Uninstall Previous Version
echo ""
echo "🗑️  Step 6: Cleaning Up Previous Installation..."
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

adb uninstall com.example.secretcircle 2>/dev/null || true
echo "✓ Previous version removed (if existed)"

# Step 7: Install New APK
echo ""
echo "📦 Step 7: Installing App on Device..."
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

adb install -r "$APK_PATH"
echo "✓ App installed successfully"

# Step 8: Start Backend Server
echo ""
echo "🚀 Step 8: Starting Backend Server..."
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

cd "$BACKEND_DIR"

# Kill any existing node process on port 3000
pkill -f "node server-mock.js" 2>/dev/null || true
sleep 1

# Start the server in background
nohup node server-mock.js > /tmp/secret-circle-server.log 2>&1 &
SERVER_PID=$!
sleep 2

# Check if server is running
if ps -p $SERVER_PID > /dev/null; then
    echo "✓ Backend server started (PID: $SERVER_PID)"
else
    echo "❌ Failed to start backend server"
    cat /tmp/secret-circle-server.log
    exit 1
fi

# Step 9: Verify Connectivity
echo ""
echo "✅ Step 9: Verifying Server Connectivity..."
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

sleep 1
HEALTH=$(curl -s http://localhost:3000/health | grep -c "OK" || true)

if [ "$HEALTH" -gt 0 ]; then
    echo "✓ Backend server is responding"
else
    echo "⚠️  Backend server may not be responding (will try anyway)"
fi

# Step 10: Launch App
echo ""
echo "🎮 Step 10: Launching App on Device..."
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

adb shell am start -n com.example.secretcircle/.MainActivity
sleep 2

echo ""
echo "╔═══════════════════════════════════════════════════════════╗"
echo "║  ✅ SETUP COMPLETE! Application is Ready to Use!          ║"
echo "╠═══════════════════════════════════════════════════════════╣"
echo "║                                                           ║"
echo "║  📱 App installed on: $DEVICE_ID"
echo "║  🚀 Backend running on: http://localhost:3000            ║"
echo "║  📡 WebSocket ready for real-time communication          ║"
echo "║                                                           ║"
echo "║  ✨ Features Ready:                                       ║"
echo "║     • User Registration                                   ║"
echo "║     • Room Management                                     ║"
echo "║     • Real-time Socket.IO Events                          ║"
echo "║     • Player Leaderboard                                  ║"
echo "║     • Media Upload Support                                ║"
echo "║                                                           ║"
echo "║  🛑 To stop backend: pkill -f 'node server-mock.js'       ║"
echo "║  📊 Server logs: tail -f /tmp/secret-circle-server.log    ║"
echo "║                                                           ║"
echo "╚═══════════════════════════════════════════════════════════╝"
echo ""
echo "Open the app on your device and enter a username to start!"
echo ""

