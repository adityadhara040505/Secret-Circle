#!/bin/bash
set -e

echo "╔════════════════════════════════════════════╗"
echo "║   Building Secret Circle Android App       ║"
echo "╚════════════════════════════════════════════╝"
echo ""

cd /media/aditya/Adi/SecretCircle

echo "✓ Cleaning previous builds..."
./gradlew clean --quiet 2>/dev/null || true

echo "✓ Building APK (debug mode)..."
./gradlew assembleDebug --quiet

APK_PATH="app/build/outputs/apk/debug/app-debug.apk"

if [ -f "$APK_PATH" ]; then
    echo "✓ APK built successfully"
    echo ""
    echo "╔════════════════════════════════════════════╗"
    echo "║   Installing on Motorola Device            ║"
    echo "╚════════════════════════════════════════════╝"
    echo ""

    echo "✓ Setting up port forwarding (adb reverse tcp:3000 tcp:3000)..."
    adb reverse tcp:3000 tcp:3000

    echo "✓ Uninstalling previous version..."
    adb uninstall com.example.secretcircle 2>/dev/null || true

    echo "✓ Installing new APK..."
    adb install -r "$APK_PATH"

    echo ""
    echo "╔════════════════════════════════════════════╗"
    echo "║   ✅ Installation Complete!                 ║"
    echo "╠════════════════════════════════════════════╣"
    echo "║ App is ready to use                        ║"
    echo "║ Backend will handle API requests           ║"
    echo "║ Socket.IO is ready for real-time events    ║"
    echo "╚════════════════════════════════════════════╝"
else
    echo "❌ Build failed - APK not found at $APK_PATH"
    exit 1
fi

