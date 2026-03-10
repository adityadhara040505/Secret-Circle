#!/bin/bash

echo "================================"
echo "SECRET CIRCLE - FINAL SETUP"
echo "================================"
echo ""

# Navigate to workspace
cd /media/aditya/Adi/SecretCircle

# Step 1: Port forwarding
echo "[1/5] Setting up ADB port forwarding..."
adb reverse tcp:3000 tcp:3000

# Step 2: Uninstall old version
echo "[2/5] Cleaning up previous version..."
adb uninstall com.example.secretcircle 2>/dev/null || true

# Step 3: Install APK
echo "[3/5] Installing app..."
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Step 4: Start backend
echo "[4/5] Starting backend server..."
cd backend
pkill -f "node server-mock.js" 2>/dev/null || true
nohup node server-mock.js > /tmp/secret-circle-backend.log 2>&1 &
BACKEND_PID=$!
sleep 3

# Step 5: Launch app
echo "[5/5] Launching app on device..."
adb shell am start -n com.example.secretcircle/.MainActivity

echo ""
echo "================================"
echo "✅ SETUP COMPLETE!"
echo "================================"
echo "Backend PID: $BACKEND_PID"
echo "App launched on device"
echo ""
echo "To view backend logs:"
echo "  tail -f /tmp/secret-circle-backend.log"
echo ""
echo "To stop backend:"
echo "  pkill -f 'node server-mock.js'"
echo ""

