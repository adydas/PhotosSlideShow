#!/bin/bash

#########################################################################
# Photo Slideshow App - Setup Script
# This script helps set up the project for building
#########################################################################

set -e  # Exit on error

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

echo -e "${BLUE}========================================${NC}"
echo -e "${BLUE}  Photo Slideshow App - Setup Script  ${NC}"
echo -e "${BLUE}========================================${NC}"
echo ""

# Function to print status messages
print_status() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

print_success() {
    echo -e "${GREEN}[SUCCESS]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# Check if running on macOS
if [[ "$OSTYPE" == "darwin"* ]]; then
    print_status "Detected macOS"
    SDK_DEFAULT="$HOME/Library/Android/sdk"
elif [[ "$OSTYPE" == "linux-gnu"* ]]; then
    print_status "Detected Linux"
    SDK_DEFAULT="$HOME/Android/Sdk"
else
    print_warning "Unsupported OS: $OSTYPE"
    SDK_DEFAULT=""
fi

# Check Java installation
print_status "Checking Java installation..."
if command -v java &> /dev/null; then
    JAVA_VERSION=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}' | cut -d'.' -f1)
    if [ "$JAVA_VERSION" -ge 17 ]; then
        print_success "Java $JAVA_VERSION is installed"
    else
        print_warning "Java version is $JAVA_VERSION, but 17+ is recommended"
    fi
else
    print_error "Java is not installed!"
    echo "Please install Java 17 or higher from https://adoptium.net/"
    exit 1
fi

# Check for gradlew
print_status "Checking Gradle wrapper..."
if [ -f "./gradlew" ]; then
    if [ ! -x "./gradlew" ]; then
        print_status "Making gradlew executable..."
        chmod +x ./gradlew
        print_success "gradlew is now executable"
    else
        print_success "gradlew is ready"
    fi
else
    print_error "gradlew not found!"
    exit 1
fi

# Setup local.properties
print_status "Setting up local.properties..."
if [ -f "local.properties" ]; then
    print_warning "local.properties already exists"
    read -p "Do you want to overwrite it? (y/n): " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        print_status "Keeping existing local.properties"
    else
        rm local.properties
    fi
fi

if [ ! -f "local.properties" ]; then
    if [ -d "$SDK_DEFAULT" ]; then
        print_success "Found Android SDK at: $SDK_DEFAULT"
        echo "sdk.dir=$SDK_DEFAULT" > local.properties
        print_success "Created local.properties"
    else
        print_warning "Android SDK not found at default location"
        echo "Please enter your Android SDK path:"
        echo "(Usually: $SDK_DEFAULT)"
        read -p "SDK Path: " SDK_PATH
        
        if [ -d "$SDK_PATH" ]; then
            echo "sdk.dir=$SDK_PATH" > local.properties
            print_success "Created local.properties"
        else
            print_error "SDK path does not exist: $SDK_PATH"
            echo "Please install Android Studio and SDK, then run this script again"
            exit 1
        fi
    fi
fi

# Create directories if they don't exist
print_status "Creating necessary directories..."
mkdir -p app/build
mkdir -p .gradle
mkdir -p build
print_success "Directories created"

# Check for Android SDK tools
if [ -f "local.properties" ]; then
    SDK_DIR=$(grep "sdk.dir" local.properties | cut -d'=' -f2)
    if [ -f "$SDK_DIR/platform-tools/adb" ]; then
        print_success "ADB found at: $SDK_DIR/platform-tools/adb"
        
        # Check for connected devices
        DEVICES=$("$SDK_DIR/platform-tools/adb" devices | grep -v "List" | grep "device$" | wc -l | tr -d ' ')
        if [ "$DEVICES" -gt 0 ]; then
            print_success "Found $DEVICES connected Android device(s)"
        else
            print_warning "No Android devices connected"
            echo "Connect your device with USB debugging enabled to install the app"
        fi
    else
        print_warning "ADB not found in SDK"
    fi
fi

# Offer to download dependencies
echo ""
print_status "Setup complete!"
echo ""
read -p "Do you want to download Gradle dependencies now? (y/n): " -n 1 -r
echo ""

if [[ $REPLY =~ ^[Yy]$ ]]; then
    print_status "Downloading dependencies... (this may take a few minutes)"
    ./gradlew --version
    print_success "Gradle is ready!"
    
    echo ""
    read -p "Do you want to build the debug APK now? (y/n): " -n 1 -r
    echo ""
    
    if [[ $REPLY =~ ^[Yy]$ ]]; then
        print_status "Building debug APK..."
        ./gradlew assembleDebug
        print_success "Build complete!"
        echo ""
        echo "APK location: app/build/outputs/apk/debug/app-debug.apk"
        
        # Check if device is connected
        if [ -f "local.properties" ]; then
            SDK_DIR=$(grep "sdk.dir" local.properties | cut -d'=' -f2)
            if [ -f "$SDK_DIR/platform-tools/adb" ]; then
                DEVICES=$("$SDK_DIR/platform-tools/adb" devices | grep -v "List" | grep "device$" | wc -l | tr -d ' ')
                if [ "$DEVICES" -gt 0 ]; then
                    echo ""
                    read -p "Do you want to install on connected device? (y/n): " -n 1 -r
                    echo ""
                    
                    if [[ $REPLY =~ ^[Yy]$ ]]; then
                        print_status "Installing on device..."
                        ./gradlew installDebug
                        print_success "App installed successfully!"
                        echo ""
                        echo "The app is now installed on your device."
                        echo "Launch 'Photo Slideshow' from your app drawer."
                    fi
                fi
            fi
        fi
    fi
fi

echo ""
echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}  Setup Complete!                      ${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""
echo "Next steps:"
echo "  1. Open project in Android Studio, or"
echo "  2. Run: ./gradlew assembleDebug"
echo "  3. Install: ./gradlew installDebug"
echo ""
echo "Documentation:"
echo "  - README.md - Full documentation"
echo "  - QUICKSTART.md - Quick start guide"
echo "  - BUILD_INSTRUCTIONS.md - Detailed build guide"
echo "  - USAGE_GUIDE.md - User guide"
echo ""
print_success "Happy coding! 🚀"

