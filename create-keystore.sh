#!/bin/bash

#########################################################################
# Photo Slideshow App - Keystore Creation Script
# This script helps you create a release keystore for Play Store
#########################################################################

set -e  # Exit on error

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

echo -e "${BLUE}========================================${NC}"
echo -e "${BLUE}  Keystore Creation Script            ${NC}"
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

# Check if keytool is available
if ! command -v keytool &> /dev/null; then
    print_error "keytool not found!"
    echo "keytool is part of Java JDK. Please install Java JDK first."
    echo "On Mac: brew install openjdk@17"
    exit 1
fi

# Create keystores directory
KEYSTORE_DIR="keystores"
if [ ! -d "$KEYSTORE_DIR" ]; then
    mkdir -p "$KEYSTORE_DIR"
    print_success "Created keystores directory"
fi

KEYSTORE_FILE="$KEYSTORE_DIR/photoslideshow-release.keystore"
KEY_ALIAS="photoslideshow"
VALIDITY_DAYS=10000  # ~27 years

# Check if keystore already exists
if [ -f "$KEYSTORE_FILE" ]; then
    print_warning "Keystore already exists: $KEYSTORE_FILE"
    read -p "Do you want to overwrite it? (y/n): " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        print_status "Keystore creation cancelled"
        exit 0
    fi
    rm "$KEYSTORE_FILE"
fi

print_status "Creating release keystore..."
echo ""
print_warning "You will be prompted for:"
echo "  1. Keystore password (save this securely!)"
echo "  2. Key password (can be same as keystore password)"
echo "  3. Your name, organization, city, state, country"
echo ""

# Prompt for information
read -p "Enter your name (e.g., John Doe): " NAME
read -p "Enter your organization (e.g., My Company): " ORG
read -p "Enter your city: " CITY
read -p "Enter your state/province: " STATE
read -p "Enter your country code (2 letters, e.g., US): " COUNTRY

echo ""
print_status "Generating keystore..."

# Generate keystore
keytool -genkey -v \
    -keystore "$KEYSTORE_FILE" \
    -alias "$KEY_ALIAS" \
    -keyalg RSA \
    -keysize 2048 \
    -validity $VALIDITY_DAYS \
    -storetype JKS \
    -dname "CN=$NAME, OU=$ORG, O=$ORG, L=$CITY, ST=$STATE, C=$COUNTRY"

if [ $? -eq 0 ]; then
    print_success "Keystore created successfully!"
    echo ""
    echo "Keystore location: $KEYSTORE_FILE"
    echo "Key alias: $KEY_ALIAS"
    echo "Validity: $VALIDITY_DAYS days (~27 years)"
    echo ""
    
    # Create keystore.properties template
    if [ ! -f "keystore.properties" ]; then
        print_status "Creating keystore.properties template..."
        cat > keystore.properties << EOF
# Keystore Configuration
# IMPORTANT: Keep this file secure and do NOT commit to version control!

storeFile=../keystores/photoslideshow-release.keystore
storePassword=YOUR_KEYSTORE_PASSWORD_HERE
keyAlias=photoslideshow
keyPassword=YOUR_KEY_PASSWORD_HERE
EOF
        print_warning "Created keystore.properties template"
        print_warning "You MUST edit keystore.properties and add your actual passwords!"
        echo ""
    fi
    
    print_warning "⚠️  CRITICAL: Save your passwords securely!"
    echo ""
    echo "Next steps:"
    echo "  1. Edit keystore.properties and add your passwords"
    echo "  2. Backup keystore file to secure location"
    echo "  3. Store passwords in password manager"
    echo "  4. Build release: ./gradlew bundleRelease"
    echo ""
    print_success "Keystore setup complete!"
else
    print_error "Failed to create keystore"
    exit 1
fi

