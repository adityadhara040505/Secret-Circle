#!/bin/bash
cd /media/aditya/Adi/SecretCircle/backend
echo "Installing dependencies..."
npm install --silent 2>/dev/null
echo "Starting Secret Circle Backend Server..."
node server-mock.js

