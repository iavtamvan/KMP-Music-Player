#!/bin/bash
set -e
RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; CYAN='\033[0;36m'; PURPLE='\033[0;35m'; NC='\033[0m'

echo -e "${PURPLE}╔══════════════════════════════════════════════╗"
echo -e "║  🎵 MusicFlow KMP — Android APK Builder     ║"
echo -e "╚══════════════════════════════════════════════╝${NC}"
echo ""

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
SDK_DIR="$PROJECT_DIR/.android-sdk"
CMDTOOLS_DIR="$SDK_DIR/cmdline-tools/latest"

# ── Check Java ───────────────────────────────────────────
echo -e "${CYAN}[1/5] Checking Java 17+...${NC}"
if ! command -v java &>/dev/null; then
    echo -e "${RED}  ❌ Java not found! Install JDK 17:${NC}"
    echo "    macOS:   brew install openjdk@17"
    echo "    Ubuntu:  sudo apt install openjdk-17-jdk"
    exit 1
fi
echo -e "${GREEN}  ✅ $(java -version 2>&1 | head -1)${NC}"

# ── Setup Android SDK ────────────────────────────────────
echo -e "${CYAN}[2/5] Setting up Android SDK...${NC}"
export ANDROID_HOME="$SDK_DIR"; export ANDROID_SDK_ROOT="$SDK_DIR"
export PATH="$CMDTOOLS_DIR/bin:$SDK_DIR/platform-tools:$PATH"

if [ ! -f "$CMDTOOLS_DIR/bin/sdkmanager" ]; then
    echo -e "${YELLOW}  📦 Downloading Android CLI tools...${NC}"
    OS_NAME="linux"; [[ "$OSTYPE" == "darwin"* ]] && OS_NAME="mac"
    mkdir -p "$SDK_DIR/cmdline-tools"
    curl -sL "https://dl.google.com/android/repository/commandlinetools-${OS_NAME}-11076708_latest.zip" -o /tmp/cmdtools.zip
    unzip -qo /tmp/cmdtools.zip -d "$SDK_DIR/cmdline-tools"
    mv "$SDK_DIR/cmdline-tools/cmdline-tools" "$CMDTOOLS_DIR" 2>/dev/null || true
    rm -f /tmp/cmdtools.zip
fi
echo -e "${GREEN}  ✅ Android CLI tools ready${NC}"

# ── Install SDK packages ────────────────────────────────
echo -e "${CYAN}[3/5] Installing SDK packages...${NC}"
yes | "$CMDTOOLS_DIR/bin/sdkmanager" --licenses >/dev/null 2>&1 || true
"$CMDTOOLS_DIR/bin/sdkmanager" "platform-tools" "platforms;android-34" "build-tools;34.0.0" --sdk_root="$SDK_DIR" 2>&1 | grep -E "done|Installed|already"
echo -e "${GREEN}  ✅ SDK packages installed${NC}"

# ── Configure ────────────────────────────────────────────
echo -e "${CYAN}[4/5] Configuring...${NC}"
echo "sdk.dir=$SDK_DIR" > "$PROJECT_DIR/local.properties"

# Download gradle wrapper jar if missing
if [ ! -f "$PROJECT_DIR/gradle/wrapper/gradle-wrapper.jar" ]; then
    echo -e "${YELLOW}  📦 Downloading Gradle wrapper...${NC}"
    mkdir -p "$PROJECT_DIR/gradle/wrapper"
    curl -sL "https://github.com/nicklausw/gradle-wrapper-jar/raw/main/gradle-wrapper.jar" -o "$PROJECT_DIR/gradle/wrapper/gradle-wrapper.jar" 2>/dev/null || {
        GRADLE_VER="8.5"
        curl -sL "https://services.gradle.org/distributions/gradle-${GRADLE_VER}-bin.zip" -o /tmp/gradle-bin.zip
        mkdir -p /tmp/gex && unzip -qo /tmp/gradle-bin.zip -d /tmp/gex
        /tmp/gex/gradle-${GRADLE_VER}/bin/gradle wrapper --gradle-version ${GRADLE_VER} --project-dir "$PROJECT_DIR"
        rm -rf /tmp/gradle-bin.zip /tmp/gex
    }
fi
chmod +x "$PROJECT_DIR/gradlew"
echo -e "${GREEN}  ✅ Configured${NC}"

# ── BUILD ────────────────────────────────────────────────
echo ""
echo -e "${PURPLE}╔══════════════════════════════════════════════╗"
echo -e "║  🔨 Building Android APK (5-10 min first)   ║"
echo -e "╚══════════════════════════════════════════════╝${NC}"
echo ""

cd "$PROJECT_DIR"
./gradlew :androidApp:assembleDebug --no-daemon 2>&1

APK_PATH="$PROJECT_DIR/androidApp/build/outputs/apk/debug/androidApp-debug.apk"
if [ -f "$APK_PATH" ]; then
    SIZE=$(du -h "$APK_PATH" | cut -f1)
    echo ""
    echo -e "${GREEN}╔══════════════════════════════════════════════╗"
    echo -e "║  ✅ BUILD SUCCESSFUL!                        ║"
    echo -e "╚══════════════════════════════════════════════╝${NC}"
    echo -e "  📱 APK: $APK_PATH"
    echo -e "  📦 Size: $SIZE"
    echo ""
    [ -d "$HOME/Desktop" ] && cp "$APK_PATH" "$HOME/Desktop/MusicFlow.apk" && echo -e "${GREEN}  📋 Copied to ~/Desktop/MusicFlow.apk${NC}"
    [[ "$OSTYPE" == "darwin"* ]] && open "$(dirname "$APK_PATH")"
else
    echo -e "${RED}  ❌ Build failed — check errors above${NC}"
    exit 1
fi
