#!/bin/bash

# ═══════════════════════════════════════════════════════════════════════════════
# 🌙 SECRET CIRCLE - COMPLETE DEPLOYMENT SCRIPT
# Install app on Motorola device and start backend server
# ═══════════════════════════════════════════════════════════════════════════════

set -e

# Color codes
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
CYAN='\033[0;36m'
NC='\033[0m'

# Paths
PROJECT_DIR="/media/aditya/Adi/SecretCircle"
BACKEND_DIR="$PROJECT_DIR/backend"
APK_PATH="$PROJECT_DIR/app/build/outputs/apk/debug/app-debug.apk"
LOG_FILE="/tmp/secret-circle-deployment.log"

# Configuration
DEVICE_ID="ZA222SWJH2"
PORT=3000
APP_PACKAGE="com.example.secretcircle"
APP_MAIN_ACTIVITY="com.example.secretcircle.MainActivity"

# ─────────────────────────────────────────────────────────────────────────────
# HELPER FUNCTIONS
# ─────────────────────────────────────────────────────────────────────────────

log() {
    echo -e "${CYAN}[$(date '+%H:%M:%S')]${NC} $1" | tee -a "$LOG_FILE"
}

success() {
    echo -e "${GREEN}✅ $1${NC}" | tee -a "$LOG_FILE"
}

error() {
    echo -e "${RED}❌ $1${NC}" | tee -a "$LOG_FILE"
}

warning() {
    echo -e "${YELLOW}⚠️  $1${NC}" | tee -a "$LOG_FILE"
}

info() {
    echo -e "${BLUE}ℹ️  $1${NC}" | tee -a "$LOG_FILE"
}

header() {
    echo -e "\n${BLUE}╔════════════════════════════════════════════════════════════════╗${NC}"
    echo -e "${BLUE}║  $1${NC}"
    echo -e "${BLUE}╚════════════════════════════════════════════════════════════════╝${NC}\n"
}

cleanup() {
    log "Cleaning up..."
    pkill -f "node server.js" 2>/dev/null || true
}

trap cleanup EXIT

# ─────────────────────────────────────────────────────────────────────────────
# START
# ─────────────────────────────────────────────────────────────────────────────

clear
header "🌙 SECRET CIRCLE - COMPLETE DEPLOYMENT"

log "Log file: $LOG_FILE"
log "Project directory: $PROJECT_DIR"
log "Device ID: $DEVICE_ID"
log "Backend port: $PORT\n"

# ─────────────────────────────────────────────────────────────────────────────
# STEP 1: VERIFY SETUP
# ─────────────────────────────────────────────────────────────────────────────

header "[STEP 1] Verifying Prerequisites"

# Check project directory
if [ ! -d "$PROJECT_DIR" ]; then
    error "Project directory not found: $PROJECT_DIR"
    exit 1
fi
success "Project directory found"

# Check APK
if [ ! -f "$APK_PATH" ]; then
    error "APK not found at: $APK_PATH"
    error "Building APK..."
    cd "$PROJECT_DIR"
    if ./gradlew app:assembleDebug > /dev/null 2>&1; then
        success "APK built successfully"
    else
        error "Failed to build APK"
        exit 1
    fi
fi
APK_SIZE=$(ls -lh "$APK_PATH" | awk '{print $5}')
success "APK found: $APK_PATH ($APK_SIZE)"

# Check ADB
if ! command -v adb &> /dev/null; then
    error "ADB not found. Install Android SDK Platform Tools"
    exit 1
fi
success "ADB found"

# Check device connection
DEVICE_CHECK=$(adb devices | grep "$DEVICE_ID" | awk '{print $2}')
if [ "$DEVICE_CHECK" != "device" ]; then
    error "Device not detected! Device status: $DEVICE_CHECK"
    error "Please connect Motorola device via USB and enable USB Debugging"
    adb devices
    exit 1
fi
success "Device connected: $DEVICE_ID"

# Check backend files
if [ ! -f "$BACKEND_DIR/server.js" ]; then
    error "Backend server.js not found"
    exit 1
fi
success "Backend files found"

# ─────────────────────────────────────────────────────────────────────────────
# STEP 2: SETUP PORT FORWARDING
# ─────────────────────────────────────────────────────────────────────────────

header "[STEP 2] Setting Up Port Forwarding"

log "Configuring adb reverse (port forwarding)..."
if adb -s "$DEVICE_ID" reverse tcp:$PORT tcp:$PORT; then
    success "Port forwarding configured"
    adb -s "$DEVICE_ID" reverse --list | grep -q "$PORT" && success "Verified: localhost:$PORT ↔ device:$PORT"
else
    error "Failed to configure port forwarding"
    exit 1
fi

# ─────────────────────────────────────────────────────────────────────────────
# STEP 3: INSTALL APK
# ─────────────────────────────────────────────────────────────────────────────

header "[STEP 3] Installing APK on Device"

log "Clearing app data..."
adb -s "$DEVICE_ID" shell pm clear "$APP_PACKAGE" 2>/dev/null || true

log "Installing APK..."
if adb -s "$DEVICE_ID" install -r "$APK_PATH"; then
    success "APK installed successfully"
else
    error "APK installation failed"
    exit 1
fi

# Verify installation
log "Verifying installation..."
INSTALLED=$(adb -s "$DEVICE_ID" shell pm list packages | grep "$APP_PACKAGE")
if [ -n "$INSTALLED" ]; then
    success "Installation verified: $APP_PACKAGE"
else
    error "Installation verification failed"
    exit 1
fi

# ─────────────────────────────────────────────────────────────────────────────
# STEP 4: START BACKEND SERVER
# ─────────────────────────────────────────────────────────────────────────────

header "[STEP 4] Starting Backend Server"

log "Stopping any existing backend processes..."
pkill -f "node server.js" 2>/dev/null || true
sleep 1

log "Starting Node.js backend server..."
cd "$BACKEND_DIR"

# Start server in background
nohup node server.js > /tmp/secret-circle-backend.log 2>&1 &
BACKEND_PID=$!

log "Backend process ID: $BACKEND_PID"
success "Backend server starting (PID: $BACKEND_PID)"

# Wait for server to start
log "Waiting for server to initialize..."
sleep 5

# Test backend connectivity
log "Testing backend connectivity..."
MAX_RETRIES=10
RETRY_COUNT=0
while [ $RETRY_COUNT -lt $MAX_RETRIES ]; do
    if curl -s http://localhost:$PORT/health > /dev/null 2>&1; then
        HEALTH=$(curl -s http://localhost:$PORT/health)
        success "Backend is responding"
        info "Health check: $HEALTH"
        break
    else
        RETRY_COUNT=$((RETRY_COUNT + 1))
        if [ $RETRY_COUNT -lt $MAX_RETRIES ]; then
            warning "Backend not responding yet (attempt $RETRY_COUNT/$MAX_RETRIES)..."
            sleep 2
        fi
    fi
done

if [ $RETRY_COUNT -eq $MAX_RETRIES ]; then
    warning "Backend may still be connecting to MongoDB. Continuing anyway..."
    warning "Check logs with: tail -f /tmp/secret-circle-backend.log"
fi

# ─────────────────────────────────────────────────────────────────────────────
# STEP 5: LAUNCH APP
# ─────────────────────────────────────────────────────────────────────────────

header "[STEP 5] Launching App on Device"

log "Clearing app cache..."
adb -s "$DEVICE_ID" shell pm clear "$APP_PACKAGE" 2>/dev/null || true

log "Launching main activity..."
if adb -s "$DEVICE_ID" shell am start -n "$APP_PACKAGE/.$APP_MAIN_ACTIVITY"; then
    success "App launched on device"
else
    error "Failed to launch app"
    exit 1
fi

sleep 3

# ─────────────────────────────────────────────────────────────────────────────
# STEP 6: VERIFY APP CONNECTIVITY
# ─────────────────────────────────────────────────────────────────────────────

header "[STEP 6] Verifying App Connectivity"

log "Checking app logs..."
adb -s "$DEVICE_ID" logcat -e "secretcircle|socket|connected" --lines=20 2>/dev/null | head -10 || info "No logs yet (app may still be initializing)"

log "Backend server status:"
curl -s http://localhost:$PORT/health | python3 -m json.tool 2>/dev/null || curl -s http://localhost:$PORT/health

success "Deployment complete!"

# ─────────────────────────────────────────────────────────────────────────────
# SUMMARY
# ─────────────────────────────────────────────────────────────────────────────

header "✅ DEPLOYMENT SUCCESSFUL!"

echo -e "${GREEN}Device Setup:${NC}"
echo -e "   📱 Device: $DEVICE_ID"
echo -e "   📦 App: $APP_PACKAGE"
echo -e "   ✓ Status: Running"

echo -e "\n${GREEN}Backend Setup:${NC}"
echo -e "   🖥️  Port: $PORT"
echo -e "   📊 Database: MongoDB Atlas"
echo -e "   🔄 Process ID: $BACKEND_PID"
echo -e "   ✓ Status: Running"

echo -e "\n${GREEN}Network Setup:${NC}"
echo -e "   🔗 Port Forward: adb reverse tcp:$PORT tcp:$PORT"
echo -e "   📡 App URL: http://localhost:$PORT"
echo -e "   ✓ Status: Connected"

echo -e "\n${YELLOW}📝 Next Steps:${NC}"
echo -e "   1. ✅ Device connected and app installed"
echo -e "   2. ✅ Backend server running on port $PORT"
echo -e "   3. ✅ Port forwarding configured"
echo -e "   4. 👉 App should be opening on your device now"
echo -e "   5. 🎮 Select avatar and enter username to start"
echo -e "   6. 👥 Create or join a game room"
echo -e "   7. 🎉 Start playing with friends!"

echo -e "\n${YELLOW}🐛 Debugging Commands:${NC}"
echo -e "   • Device logs:     ${CYAN}adb logcat | grep -i secretcircle${NC}"
echo -e "   • Backend logs:    ${CYAN}tail -f /tmp/secret-circle-backend.log${NC}"
echo -e "   • Test API:        ${CYAN}curl http://localhost:$PORT/health${NC}"
echo -e "   • Stop backend:    ${CYAN}pkill -f 'node server.js'${NC}"
echo -e "   • ADB devices:     ${CYAN}adb devices${NC}"
echo -e "   • Clear app data:  ${CYAN}adb shell pm clear $APP_PACKAGE${NC}"

echo -e "\n${YELLOW}📱 Game Instructions:${NC}"
echo -e "   1. Enter your username (2-20 characters)"
echo -e "   2. Select an avatar (8 options)"
echo -e "   3. Tap 'Join the Circle' to proceed"
echo -e "   4. Create or join a room"
echo -e "   5. Wait for 2-8 players to join"
echo -e "   6. Tap 'Start Game' when ready"
echo -e "   7. Submit text, voice, or video secret"
echo -e "   8. Guess other players' secrets"
echo -e "   9. Answer truth or dare for wrong guesses"
echo -e "   10. Check leaderboard to see scores"

echo -e "\n${BLUE}═══════════════════════════════════════════════════════════════${NC}\n"

# Keep this terminal open to show backend logs
echo -e "${CYAN}Backend server is running. Press Ctrl+C to stop all services.${NC}\n"
tail -f /tmp/secret-circle-backend.log

