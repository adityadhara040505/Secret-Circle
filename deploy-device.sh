#!/bin/bash

# ═══════════════════════════════════════════════════════════════════════════════
# 📱 SECRET CIRCLE - DEPLOY TO MOTOROLA DEVICE VIA USB
# ═══════════════════════════════════════════════════════════════════════════════

set -e

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

PROJECT_DIR="/media/aditya/Adi/SecretCircle"
APK_PATH="$PROJECT_DIR/app/build/outputs/apk/debug/app-debug.apk"
BACKEND_DIR="$PROJECT_DIR/backend"

echo -e "${BLUE}╔════════════════════════════════════════════════════════════════╗${NC}"
echo -e "${BLUE}║  🌙 SECRET CIRCLE - DEPLOY TO MOTOROLA DEVICE                  ║${NC}"
echo -e "${BLUE}╚════════════════════════════════════════════════════════════════╝${NC}"

# ─────────────────────────────────────────────────────────────────────────────
# STEP 1: CHECK DEVICE CONNECTION
# ─────────────────────────────────────────────────────────────────────────────
echo -e "\n${YELLOW}[STEP 1]${NC} Checking device connection..."

if ! command -v adb &> /dev/null; then
    echo -e "${RED}❌ ADB not found! Install Android SDK Platform Tools.${NC}"
    exit 1
fi

DEVICES=$(adb devices | grep -w device | wc -l)
if [ $DEVICES -eq 0 ]; then
    echo -e "${RED}❌ No Android device connected!${NC}"
    echo -e "${YELLOW}   1. Connect Motorola device via USB${NC}"
    echo -e "${YELLOW}   2. Enable USB debugging in Settings > Developer Options${NC}"
    echo -e "${YELLOW}   3. Tap 'Allow' when prompted on device${NC}"
    echo -e "${YELLOW}   4. Run this script again${NC}"
    exit 1
fi

DEVICE_ID=$(adb devices | grep -w device | awk '{print $1}' | head -1)
echo -e "${GREEN}✅ Device connected: $DEVICE_ID${NC}"

# ─────────────────────────────────────────────────────────────────────────────
# STEP 2: SETUP PORT FORWARDING
# ─────────────────────────────────────────────────────────────────────────────
echo -e "\n${YELLOW}[STEP 2]${NC} Setting up port forwarding (adb reverse)..."

adb -s $DEVICE_ID reverse tcp:3000 tcp:3000
echo -e "${GREEN}✅ Port forwarding configured: localhost:3000 → device:3000${NC}"

# ─────────────────────────────────────────────────────────────────────────────
# STEP 3: BUILD APK
# ─────────────────────────────────────────────────────────────────────────────
echo -e "\n${YELLOW}[STEP 3]${NC} Building APK..."

if [ ! -f "$PROJECT_DIR/gradlew" ]; then
    echo -e "${RED}❌ Gradle wrapper not found!${NC}"
    exit 1
fi

cd "$PROJECT_DIR"
chmod +x gradlew

if ./gradlew app:assembleDebug; then
    echo -e "${GREEN}✅ APK built successfully${NC}"
else
    echo -e "${RED}❌ APK build failed!${NC}"
    exit 1
fi

if [ ! -f "$APK_PATH" ]; then
    echo -e "${RED}❌ APK file not found at $APK_PATH${NC}"
    exit 1
fi

APK_SIZE=$(ls -lh "$APK_PATH" | awk '{print $5}')
echo -e "${GREEN}   APK size: $APK_SIZE${NC}"

# ─────────────────────────────────────────────────────────────────────────────
# STEP 4: UNINSTALL OLD APP (if exists)
# ─────────────────────────────────────────────────────────────────────────────
echo -e "\n${YELLOW}[STEP 4]${NC} Preparing device..."

adb -s $DEVICE_ID shell pm clear com.example.secretcircle 2>/dev/null || true

# ─────────────────────────────────────────────────────────────────────────────
# STEP 5: INSTALL APK
# ─────────────────────────────────────────────────────────────────────────────
echo -e "\n${YELLOW}[STEP 5]${NC} Installing APK on device..."

if adb -s $DEVICE_ID install -r "$APK_PATH"; then
    echo -e "${GREEN}✅ APK installed successfully!${NC}"
else
    echo -e "${RED}❌ APK installation failed!${NC}"
    exit 1
fi

# ─────────────────────────────────────────────────────────────────────────────
# STEP 6: VERIFY BACKEND SERVER
# ─────────────────────────────────────────────────────────────────────────────
echo -e "\n${YELLOW}[STEP 6]${NC} Checking backend server..."

if curl -s http://localhost:3000/health > /dev/null 2>&1; then
    echo -e "${GREEN}✅ Backend server is running on port 3000${NC}"
else
    echo -e "${YELLOW}⚠️  Backend server not responding yet${NC}"
    echo -e "${YELLOW}   Starting backend server in the next step...${NC}"
fi

# ─────────────────────────────────────────────────────────────────────────────
# STEP 7: LAUNCH APP
# ─────────────────────────────────────────────────────────────────────────────
echo -e "\n${YELLOW}[STEP 7]${NC} Launching app on device..."

adb -s $DEVICE_ID shell am start -n com.example.secretcircle/.MainActivity
sleep 2

echo -e "${GREEN}✅ App launched!${NC}"

# ─────────────────────────────────────────────────────────────────────────────
# STEP 8: START BACKEND (if not running)
# ─────────────────────────────────────────────────────────────────────────────
echo -e "\n${YELLOW}[STEP 8]${NC} Backend server status..."

if ! curl -s http://localhost:3000/health > /dev/null 2>&1; then
    echo -e "${YELLOW}   Backend not running. Starting server...${NC}"
    cd "$BACKEND_DIR"

    # Check if node_modules exist
    if [ ! -d "node_modules" ]; then
        echo -e "${YELLOW}   Installing dependencies...${NC}"
        npm install --legacy-peer-deps
    fi

    # Start server in background
    echo -e "${YELLOW}   Starting Node.js server on port 3000...${NC}"
    nohup node server.js > /tmp/secret-circle-server.log 2>&1 &
    sleep 3

    if curl -s http://localhost:3000/health > /dev/null 2>&1; then
        echo -e "${GREEN}✅ Backend server started successfully${NC}"
    else
        echo -e "${RED}❌ Failed to start backend server${NC}"
        echo -e "${RED}   Check logs: cat /tmp/secret-circle-server.log${NC}"
        exit 1
    fi
fi

# ─────────────────────────────────────────────────────────────────────────────
# SUMMARY
# ─────────────────────────────────────────────────────────────────────────────
echo -e "\n${BLUE}╔════════════════════════════════════════════════════════════════╗${NC}"
echo -e "${BLUE}║  ✅ DEPLOYMENT COMPLETE!                                        ║${NC}"
echo -e "${BLUE}╚════════════════════════════════════════════════════════════════╝${NC}"

echo -e "\n${GREEN}📱 Device Setup:${NC}"
echo -e "   • Device: $DEVICE_ID"
echo -e "   • App: Secret Circle (com.example.secretcircle)"
echo -e "   • APK: $APK_PATH"
echo -e "   • Status: Running ✅"

echo -e "\n${GREEN}🖥️  Backend Setup:${NC}"
echo -e "   • Port: 3000"
echo -e "   • Database: MongoDB Atlas"
echo -e "   • Status: Running ✅"

echo -e "\n${GREEN}🔗 Network Setup:${NC}"
echo -e "   • Port Forward: adb reverse tcp:3000 tcp:3000"
echo -e "   • App URL: http://localhost:3000"
echo -e "   • Status: Connected ✅"

echo -e "\n${YELLOW}📝 Next Steps:${NC}"
echo -e "   1. Open the app on your device"
echo -e "   2. Select an avatar and enter username"
echo -e "   3. Create or join a game room"
echo -e "   4. Start playing! 🎮"

echo -e "\n${YELLOW}🐛 Debugging:${NC}"
echo -e "   • View device logs: adb logcat | grep -i secretcircle"
echo -e "   • View backend logs: tail -f /tmp/secret-circle-server.log"
echo -e "   • Test API: curl http://localhost:3000/health"
echo -e "   • Stop backend: pkill -f 'node server.js'"

echo -e "\n${BLUE}═══════════════════════════════════════════════════════════════${NC}\n"

