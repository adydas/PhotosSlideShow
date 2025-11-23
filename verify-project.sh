#!/bin/bash

#########################################################################
# Photo Slideshow App - Project Verification Script
# Checks that all required files are present and properly configured
#########################################################################

set +e  # Don't exit on error, we want to check everything

# Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

echo -e "${BLUE}========================================${NC}"
echo -e "${BLUE}  Project Verification Script          ${NC}"
echo -e "${BLUE}========================================${NC}"
echo ""

ERRORS=0
WARNINGS=0
SUCCESS=0

check_file() {
    if [ -f "$1" ]; then
        echo -e "${GREEN}✓${NC} $1"
        ((SUCCESS++))
    else
        echo -e "${RED}✗${NC} $1 (MISSING)"
        ((ERRORS++))
    fi
}

check_dir() {
    if [ -d "$1" ]; then
        echo -e "${GREEN}✓${NC} $1/"
        ((SUCCESS++))
    else
        echo -e "${RED}✗${NC} $1/ (MISSING)"
        ((ERRORS++))
    fi
}

check_executable() {
    if [ -x "$1" ]; then
        echo -e "${GREEN}✓${NC} $1 (executable)"
        ((SUCCESS++))
    else
        echo -e "${YELLOW}⚠${NC} $1 (not executable)"
        ((WARNINGS++))
    fi
}

echo "Checking Core Application Files..."
check_file "app/src/main/java/com/example/photoslideshow/MainActivity.kt"
check_file "app/src/main/AndroidManifest.xml"
check_file "app/src/main/res/layout/activity_main.xml"
echo ""

echo "Checking Resource Files..."
check_file "app/src/main/res/values/strings.xml"
check_file "app/src/main/res/values/colors.xml"
check_file "app/src/main/res/values/themes.xml"
check_file "app/src/main/res/values-night/themes.xml"
echo ""

echo "Checking Icon Resources..."
check_file "app/src/main/res/drawable/ic_launcher_foreground.xml"
check_file "app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml"
check_file "app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml"
echo ""

echo "Checking Build Configuration..."
check_file "build.gradle"
check_file "app/build.gradle"
check_file "settings.gradle"
check_file "gradle.properties"
check_file "app/proguard-rules.pro"
check_file "gradle/wrapper/gradle-wrapper.properties"
echo ""

echo "Checking Build Scripts..."
check_file "gradlew"
check_file "gradlew.bat"
check_executable "gradlew"
check_file "setup.sh"
check_executable "setup.sh"
echo ""

echo "Checking Documentation..."
check_file "START_HERE.md"
check_file "README.md"
check_file "QUICKSTART.md"
check_file "BUILD_INSTRUCTIONS.md"
check_file "USAGE_GUIDE.md"
check_file "PROJECT_OVERVIEW.md"
check_file "INDEX.md"
check_file "CHANGELOG.md"
check_file "LICENSE"
echo ""

echo "Checking Configuration Files..."
check_file ".gitignore"
check_file "local.properties.example"
if [ -f "local.properties" ]; then
    echo -e "${GREEN}✓${NC} local.properties (configured)"
    ((SUCCESS++))
else
    echo -e "${YELLOW}⚠${NC} local.properties (not yet configured - run setup.sh)"
    ((WARNINGS++))
fi
echo ""

echo "Checking Directory Structure..."
check_dir "app/src/main/java/com/example/photoslideshow"
check_dir "app/src/main/res/layout"
check_dir "app/src/main/res/values"
check_dir "app/src/main/res/drawable"
check_dir "gradle/wrapper"
echo ""

# Check Java installation
echo "Checking Development Environment..."
if command -v java &> /dev/null; then
    JAVA_VERSION=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}' | cut -d'.' -f1)
    if [ "$JAVA_VERSION" -ge 17 ]; then
        echo -e "${GREEN}✓${NC} Java $JAVA_VERSION installed (required: 17+)"
        ((SUCCESS++))
    else
        echo -e "${YELLOW}⚠${NC} Java $JAVA_VERSION installed (recommended: 17+)"
        ((WARNINGS++))
    fi
else
    echo -e "${RED}✗${NC} Java not found (required for building)"
    ((ERRORS++))
fi

# Check for Android SDK
if [ -f "local.properties" ]; then
    SDK_PATH=$(grep "sdk.dir" local.properties | cut -d'=' -f2)
    if [ -d "$SDK_PATH" ]; then
        echo -e "${GREEN}✓${NC} Android SDK configured at: $SDK_PATH"
        ((SUCCESS++))
    else
        echo -e "${RED}✗${NC} Android SDK path in local.properties doesn't exist"
        ((ERRORS++))
    fi
fi

echo ""
echo -e "${BLUE}========================================${NC}"
echo -e "${BLUE}  Verification Summary                 ${NC}"
echo -e "${BLUE}========================================${NC}"
echo ""
echo -e "${GREEN}Successful Checks: $SUCCESS${NC}"
if [ $WARNINGS -gt 0 ]; then
    echo -e "${YELLOW}Warnings: $WARNINGS${NC}"
fi
if [ $ERRORS -gt 0 ]; then
    echo -e "${RED}Errors: $ERRORS${NC}"
fi
echo ""

if [ $ERRORS -eq 0 ]; then
    echo -e "${GREEN}✅ Project structure is complete!${NC}"
    echo ""
    echo "Next steps:"
    if [ $WARNINGS -gt 0 ]; then
        echo "  1. Run ./setup.sh to configure local.properties"
        echo "  2. Open project in Android Studio"
        echo "  3. Build and run!"
    else
        echo "  1. Open project in Android Studio"
        echo "  2. Run: ./gradlew assembleDebug"
        echo "  3. Or click the Run button in Android Studio"
    fi
    echo ""
    exit 0
else
    echo -e "${RED}❌ Project has missing files!${NC}"
    echo ""
    echo "Please check the errors above and ensure all files are present."
    exit 1
fi

