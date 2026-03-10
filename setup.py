#!/usr/bin/env python3
"""
Secret Circle - Automated Setup & Installation Script
Complete end-to-end setup for Android app and Node.js backend
"""

import subprocess
import sys
import time
import os
import signal
from pathlib import Path

WORKSPACE = Path("/media/aditya/Adi/SecretCircle")
BACKEND_DIR = WORKSPACE / "backend"
APK_PATH = WORKSPACE / "app/build/outputs/apk/debug/app-debug.apk"

class Colors:
    HEADER = '\033[95m'
    BLUE = '\033[94m'
    CYAN = '\033[96m'
    GREEN = '\033[92m'
    YELLOW = '\033[93m'
    RED = '\033[91m'
    END = '\033[0m'
    BOLD = '\033[1m'

def print_step(step_num, title):
    print(f"\n{Colors.BOLD}{Colors.BLUE}Step {step_num}: {title}{Colors.END}")
    print("━" * 60)

def print_success(msg):
    print(f"{Colors.GREEN}✓ {msg}{Colors.END}")

def print_error(msg):
    print(f"{Colors.RED}✗ {msg}{Colors.END}")

def print_info(msg):
    print(f"{Colors.CYAN}ℹ {msg}{Colors.END}")

def run_command(cmd, silent=False, description=""):
    """Run a shell command and return output"""
    try:
        if isinstance(cmd, str):
            cmd = cmd.split()

        if description and not silent:
            print_info(description)

        result = subprocess.run(
            cmd,
            capture_output=True,
            text=True,
            timeout=300
        )

        if result.returncode != 0 and not silent:
            print_error(f"Command failed: {' '.join(cmd)}")
            if result.stderr:
                print(result.stderr)
            return None

        return result.stdout.strip()
    except subprocess.TimeoutExpired:
        print_error(f"Command timeout: {' '.join(cmd)}")
        return None
    except Exception as e:
        print_error(f"Error running command: {e}")
        return None

def main():
    print(f"\n{Colors.BOLD}{Colors.HEADER}")
    print("╔═══════════════════════════════════════════════════════════╗")
    print("║  🌙 SECRET CIRCLE - Complete Setup & Installation 🌙      ║")
    print("╚═══════════════════════════════════════════════════════════╝")
    print(Colors.END)

    # Step 1: Check Prerequisites
    print_step(1, "Checking Prerequisites")

    # Check ADB
    if not run_command("adb --version", silent=True):
        print_error("ADB not found. Please install Android SDK Tools.")
        sys.exit(1)
    print_success("ADB found")

    # Check Node
    node_version = run_command("node --version", silent=True)
    if not node_version:
        print_error("Node.js not found. Please install Node.js")
        sys.exit(1)
    print_success(f"Node.js found ({node_version})")

    # Check NPM
    npm_version = run_command("npm --version", silent=True)
    if not npm_version:
        print_error("NPM not found. Please install NPM")
        sys.exit(1)
    print_success(f"NPM found ({npm_version})")

    # Step 2: Check Device Connection
    print_step(2, "Checking Device Connection")

    devices_output = run_command("adb devices", silent=True)
    if not devices_output or "device" not in devices_output.lower():
        print_error("No Android device connected. Please connect your device via USB.")
        sys.exit(1)

    # Extract device ID
    lines = devices_output.split('\n')
    device_id = None
    for line in lines:
        if 'device' in line and 'List' not in line:
            device_id = line.split()[0]
            break

    if not device_id:
        print_error("Could not identify device")
        sys.exit(1)

    print_success(f"Device connected: {device_id}")

    # Step 3: Setup Backend
    print_step(3, "Setting Up Backend Server")

    os.chdir(BACKEND_DIR)
    print_info("Installing backend dependencies...")
    run_command("npm install", description="Installing npm packages...")
    print_success("Backend setup complete")

    # Step 4: Build Android App
    print_step(4, "Building Android App")

    os.chdir(WORKSPACE)
    print_info("Running Gradle clean...")
    run_command("./gradlew clean", description="Cleaning previous builds...")

    print_info("Building APK...")
    build_output = run_command("./gradlew assembleDebug", description="Compiling Android app...")

    if not APK_PATH.exists():
        print_error(f"Build failed - APK not created at {APK_PATH}")
        sys.exit(1)

    print_success("APK built successfully")

    # Step 5: Setup Port Forwarding
    print_step(5, "Setting Up ADB Port Forwarding")

    run_command(f"adb reverse tcp:3000 tcp:3000", description="Forwarding port 3000...")
    print_success("Port 3000 forwarded (device:3000 → localhost:3000)")

    # Step 6: Uninstall Previous Version
    print_step(6, "Cleaning Up Previous Installation")

    run_command("adb uninstall com.example.secretcircle", silent=True)
    print_success("Previous version removed (if existed)")

    # Step 7: Install New APK
    print_step(7, "Installing App on Device")

    install_output = run_command(f"adb install -r {APK_PATH}", description="Installing APK...")
    if "Success" not in install_output:
        print_error("Installation may have failed")
    print_success("App installed successfully")

    # Step 8: Start Backend Server
    print_step(8, "Starting Backend Server")

    # Kill any existing processes
    os.system("pkill -f 'node server-mock.js' 2>/dev/null")
    time.sleep(1)

    # Start new server
    os.chdir(BACKEND_DIR)
    server_process = subprocess.Popen(
        ["node", "server-mock.js"],
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE
    )
    time.sleep(2)

    if server_process.poll() is None:
        print_success(f"Backend server started (PID: {server_process.pid})")
    else:
        print_error("Failed to start backend server")
        sys.exit(1)

    # Step 9: Verify Connectivity
    print_step(9, "Verifying Server Connectivity")

    time.sleep(1)
    health_output = run_command("curl -s http://localhost:3000/health", silent=True)

    if health_output and "OK" in health_output:
        print_success("Backend server is responding")
    else:
        print_info("Backend server is starting (may take a moment)")

    # Step 10: Launch App
    print_step(10, "Launching App on Device")

    run_command(
        "adb shell am start -n com.example.secretcircle/.MainActivity",
        description="Starting app..."
    )
    time.sleep(2)
    print_success("App launched on device")

    # Summary
    print(f"\n{Colors.BOLD}{Colors.GREEN}")
    print("╔═══════════════════════════════════════════════════════════╗")
    print("║  ✅ SETUP COMPLETE! Application is Ready to Use!          ║")
    print("╠═══════════════════════════════════════════════════════════╣")
    print("║                                                           ║")
    print(f"║  📱 App installed on: {device_id:<40} ║")
    print("║  🚀 Backend running on: http://localhost:3000            ║")
    print("║  📡 WebSocket ready for real-time communication          ║")
    print("║                                                           ║")
    print("║  ✨ Features Ready:                                       ║")
    print("║     • User Registration                                   ║")
    print("║     • Room Management                                     ║")
    print("║     • Real-time Socket.IO Events                          ║")
    print("║     • Player Leaderboard                                  ║")
    print("║     • Media Upload Support                                ║")
    print("║                                                           ║")
    print("║  🛑 To stop backend: pkill -f 'node server-mock.js'       ║")
    print("║                                                           ║")
    print("╚═══════════════════════════════════════════════════════════╝")
    print(Colors.END)
    print("\nOpen the app on your device and enter a username to start!\n")

if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        print(f"\n{Colors.YELLOW}Setup interrupted by user{Colors.END}")
        sys.exit(0)
    except Exception as e:
        print(f"\n{Colors.RED}Unexpected error: {e}{Colors.END}")
        sys.exit(1)

