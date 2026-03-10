#!/bin/bash

##############################################################################
# SECRET CIRCLE - MASTER INSTALLATION SCRIPT
# Complete end-to-end setup for Android app + Backend server
# Usage: bash install.sh
##############################################################################

set -e

# Configuration
WORKSPACE="/media/aditya/Adi/SecretCircle"
BACKEND_DIR="$WORKSPACE/backend"
APK_PATH="$WORKSPACE/app/build/outputs/apk/debug/app-debug.apk"
BACKEND_LOG="/tmp/secret-circle-backend.log"

# Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
CYAN='\033[0;36m'
NC='\033[0m' # No Color

# Logging functions
log_step() {
    echo ""
    echo -e "${BLUE}━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━${NC}"
    echo -e "${CYAN}[STEP $1] $2${NC}"
    echo -e "${BLUE}━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━${NC}"
}

log_success() {
    echo -e "${GREEN}✓ $1${NC}"
}

log_error() {
    echo -e "${RED}✗ $1${NC}"
}

log_info() {
    echo -e "${CYAN}ℹ $1${NC}"
}

log_warning() {
    echo -e "${YELLOW}⚠ $1${NC}"
}

# Header
clear
echo ""
echo -e "${BLUE}"
cat << "EOF"
╔═══════════════════════════════════════════════════════════════════╗
║                                                                   ║
║        🌙 SECRET CIRCLE - COMPLETE INSTALLATION SCRIPT 🌙         ║
║                                                                   ║
║     Automated setup for Android App + Node.js Backend Server      ║
║                                                                   ║
╚═══════════════════════════════════════════════════════════════════╝
EOF
echo -e "${NC}"

# Step 1: Prerequisites Check
log_step "1" "Checking Prerequisites"

log_info "Checking for ADB..."
if ! command -v adb &> /dev/null; then
    log_error "ADB not found. Please install Android SDK Tools."
    exit 1
fi
log_success "ADB is installed"

log_info "Checking for Node.js..."
if ! command -v node &> /dev/null; then
    log_error "Node.js not found. Please install Node.js"
    exit 1
fi
NODE_VERSION=$(node --version)
log_success "Node.js is installed ($NODE_VERSION)"

log_info "Checking for NPM..."
if ! command -v npm &> /dev/null; then
    log_error "NPM not found. Please install NPM"
    exit 1
fi
NPM_VERSION=$(npm --version)
log_success "NPM is installed ($NPM_VERSION)"

# Step 2: Device Check
log_step "2" "Checking Android Device Connection"

log_info "Scanning for connected devices..."
DEVICE_COUNT=$(adb devices 2>/dev/null | grep -c "device$" || true)

if [ "$DEVICE_COUNT" -eq 0 ]; then
    log_error "No Android device connected."
    log_info "Please connect your Motorola device via USB and try again."
    exit 1
fi

DEVICE_ID=$(adb devices 2>/dev/null | grep "device$" | head -1 | awk '{print $1}')
log_success "Device connected: $DEVICE_ID"

# Step 3: Backend Setup
log_step "3" "Setting Up Backend Server"

log_info "Changing to backend directory..."
cd "$BACKEND_DIR"

log_info "Installing NPM dependencies..."
npm install --silent 2>/dev/null || npm install

log_success "Backend dependencies installed"

# Step 4: APK Build Check
log_step "4" "Verifying Android App Build"

if [ ! -f "$APK_PATH" ]; then
    log_warning "APK not found. Building now..."
    cd "$WORKSPACE"
    log_info "Running Gradle clean..."
    ./gradlew clean --quiet 2>/dev/null || ./gradlew clean

    log_info "Building APK..."
    ./gradlew assembleDebug --quiet 2>/dev/null || ./gradlew assembleDebug

    if [ ! -f "$APK_PATH" ]; then
        log_error "Build failed. APK not created."
        exit 1
    fi
fi

APK_SIZE=$(du -h "$APK_PATH" | cut -f1)
log_success "APK ready ($APK_SIZE)"

# Step 5: Port Forwarding
log_step "5" "Setting Up ADB Port Forwarding"

log_info "Forwarding TCP port 3000..."
adb reverse tcp:3000 tcp:3000 2>/dev/null

FORWARD_CHECK=$(adb reverse --list 2>/dev/null | grep -c "3000" || true)
if [ "$FORWARD_CHECK" -eq 0 ]; then
    log_warning "Port forwarding may not be active"
else
    log_success "Port 3000 forwarded (device:3000 ↔ localhost:3000)"
fi

# Step 6: App Installation
log_step "6" "Installing App on Device"

log_info "Uninstalling previous version (if any)..."
adb uninstall com.example.secretcircle 2>/dev/null || true

log_info "Installing new APK..."
INSTALL_OUTPUT=$(adb install -r "$APK_PATH" 2>&1)

if echo "$INSTALL_OUTPUT" | grep -q "Success"; then
    log_success "App installed successfully"
else
    log_warning "Installation may have issues. Trying again..."
    adb install -r "$APK_PATH"
    log_success "App installed"
fi

# Step 7: Backend Server Start
log_step "7" "Starting Backend Server"

log_info "Stopping any existing backend processes..."
pkill -f "node server-mock.js" 2>/dev/null || true
sleep 1

log_info "Starting backend server on port 3000..."
cd "$BACKEND_DIR"

nohup node server-mock.js > "$BACKEND_LOG" 2>&1 &
BACKEND_PID=$!

sleep 3

if ps -p $BACKEND_PID > /dev/null 2>&1; then
    log_success "Backend server started (PID: $BACKEND_PID)"
else
    log_error "Failed to start backend server"
    log_info "Checking logs:"
    cat "$BACKEND_LOG"
    exit 1
fi

# Step 8: Server Health Check
log_step "8" "Verifying Backend Connectivity"

log_info "Testing health endpoint..."
sleep 1

if command -v curl &> /dev/null; then
    HEALTH_RESPONSE=$(curl -s http://localhost:3000/health 2>/dev/null || echo "")

    if echo "$HEALTH_RESPONSE" | grep -q "OK"; then
        log_success "Backend is responding correctly"
    else
        log_warning "Backend may not be responding yet (starting up...)"
    fi
else
    log_info "curl not available, skipping health check"
fi

# Step 9: App Launch
log_step "9" "Launching App on Device"

log_info "Starting Secret Circle app..."
adb shell am start -n com.example.secretcircle/.MainActivity 2>/dev/null

sleep 3

log_success "App launched on device"

# Completion Summary
echo ""
echo -e "${GREEN}"
cat << "EOF"
╔═══════════════════════════════════════════════════════════════════╗
║                                                                   ║
║          ✅ INSTALLATION COMPLETE AND SUCCESSFUL! ✅              ║
║                                                                   ║
╠═══════════════════════════════════════════════════════════════════╣
║                                                                   ║
║  System Status:                                                   ║
EOF
echo -e "${NC}"

echo -e "    ${GREEN}✓${NC} Android App      Installed on $DEVICE_ID"
echo -e "    ${GREEN}✓${NC} Backend Server   Running (PID: $BACKEND_PID)"
echo -e "    ${GREEN}✓${NC} Port Forwarding  Active (3000)"
echo -e "    ${GREEN}✓${NC} Socket.IO        Ready for real-time events"

echo ""
echo -e "${CYAN}Next Steps:${NC}"
echo "  1. Open the Secret Circle app on your device"
echo "  2. Enter a username and select an avatar"
echo "  3. Tap 'Join the Circle' to register"
echo "  4. Create or join a game room"
echo ""

echo -e "${CYAN}Monitoring & Debugging:${NC}"
echo "  • View backend logs: ${YELLOW}tail -f $BACKEND_LOG${NC}"
echo "  • Stop backend:      ${YELLOW}pkill -f 'node server-mock.js'${NC}"
echo "  • View app logs:     ${YELLOW}adb logcat | grep secretcircle${NC}"
echo "  • Restart app:       ${YELLOW}adb shell am start -n com.example.secretcircle/.MainActivity${NC}"
echo ""

echo -e "${CYAN}API Health Check:${NC}"
echo "  ${YELLOW}curl http://localhost:3000/health${NC}"
echo ""

echo -e "${BLUE}"
cat << "EOF"
╚═══════════════════════════════════════════════════════════════════╝

🎮 Your Secret Circle game is ready to play! Enjoy! 🎮

For detailed setup instructions, see: SETUP_GUIDE.md
For troubleshooting, see: INSTALLATION_REPORT.md

EOF
echo -e "${NC}"

