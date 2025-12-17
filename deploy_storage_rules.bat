@echo off
echo Firebase Rules Deployment Setup
echo ================================
echo.
echo This script will:
echo 1. Install Firebase CLI (if not installed)
echo 2. Login to Firebase (if not logged in)
echo 3. Deploy Storage and Firestore rules
echo.
echo Project: makemine-app-a3292
echo.
pause

echo.
echo Checking Firebase CLI installation...
firebase --version >nul 2>&1
if %errorlevel% neq 0 (
    echo Firebase CLI not found. Installing...
    npm install -g firebase-tools
    if %errorlevel% neq 0 (
        echo ERROR: Failed to install Firebase CLI.
        echo Please install Node.js first: https://nodejs.org/
        pause
        exit /b 1
    )
    echo Firebase CLI installed successfully!
) else (
    echo Firebase CLI is already installed.
)

echo.
echo Checking Firebase login status...
firebase projects:list >nul 2>&1
if %errorlevel% neq 0 (
    echo Not logged in to Firebase. Opening login...
    firebase login
    if %errorlevel% neq 0 (
        echo ERROR: Failed to login to Firebase.
        pause
        exit /b 1
    )
) else (
    echo Already logged in to Firebase.
)

echo.
echo Deploying Storage Rules...
firebase deploy --only storage
if %errorlevel% neq 0 (
    echo ERROR: Failed to deploy Storage rules.
    pause
    exit /b 1
)

echo.
echo Deploying Firestore Rules...
firebase deploy --only firestore
if %errorlevel% neq 0 (
    echo ERROR: Failed to deploy Firestore rules.
    pause
    exit /b 1
)

echo.
echo =================================
echo SUCCESS: Both rules deployed!
echo =================================
echo.
echo Your order management system should now work without permission errors.
echo.
echo To verify:
echo 1. Go to https://console.firebase.google.com/
echo 2. Select project: makemine-app-a3292
echo 3. Check Storage -> Rules and Firestore Database -> Rules
echo.
pause
