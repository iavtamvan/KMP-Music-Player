#!/bin/bash
set -e
RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; CYAN='\033[0;36m'; PURPLE='\033[0;35m'; NC='\033[0m'

echo -e "${PURPLE}╔══════════════════════════════════════════════╗"
echo -e "║  🍎 MusicFlow KMP — iOS Build Setup        ║"
echo -e "╚══════════════════════════════════════════════╝${NC}"
echo ""

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"

# ── Check macOS ──────────────────────────────────────────
if [[ "$OSTYPE" != "darwin"* ]]; then
    echo -e "${RED}  ❌ iOS builds require macOS with Xcode!${NC}"
    exit 1
fi

# ── Check Xcode ──────────────────────────────────────────
echo -e "${CYAN}[1/4] Checking Xcode...${NC}"
if ! command -v xcodebuild &>/dev/null; then
    echo -e "${RED}  ❌ Xcode not found! Install from App Store.${NC}"
    exit 1
fi
XCODE_VER=$(xcodebuild -version | head -1)
echo -e "${GREEN}  ✅ $XCODE_VER${NC}"

# ── Check/Install XcodeGen ───────────────────────────────
echo -e "${CYAN}[2/4] Checking XcodeGen...${NC}"
if ! command -v xcodegen &>/dev/null; then
    echo -e "${YELLOW}  📦 Installing XcodeGen via Homebrew...${NC}"
    if ! command -v brew &>/dev/null; then
        echo -e "${RED}  ❌ Homebrew required. Install: /bin/bash -c \"\$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)\"${NC}"
        exit 1
    fi
    brew install xcodegen
fi
echo -e "${GREEN}  ✅ XcodeGen ready${NC}"

# ── Build shared Kotlin framework ────────────────────────
echo -e "${CYAN}[3/4] Building Kotlin shared framework...${NC}"
cd "$PROJECT_DIR"
chmod +x gradlew

# Download gradle wrapper jar if missing
if [ ! -f "gradle/wrapper/gradle-wrapper.jar" ]; then
    echo -e "${YELLOW}  📦 Downloading Gradle wrapper...${NC}"
    GRADLE_VER="8.5"
    curl -sL "https://services.gradle.org/distributions/gradle-${GRADLE_VER}-bin.zip" -o /tmp/gradle-bin.zip
    mkdir -p /tmp/gex && unzip -qo /tmp/gradle-bin.zip -d /tmp/gex
    /tmp/gex/gradle-${GRADLE_VER}/bin/gradle wrapper --gradle-version ${GRADLE_VER} --project-dir "$PROJECT_DIR"
    rm -rf /tmp/gradle-bin.zip /tmp/gex
fi

./gradlew :shared:linkDebugFrameworkIosArm64 --no-daemon 2>&1
echo -e "${GREEN}  ✅ Kotlin framework built${NC}"

# ── Generate Xcode project ───────────────────────────────
echo -e "${CYAN}[4/4] Generating Xcode project...${NC}"
cd "$PROJECT_DIR/iosApp"
xcodegen generate
echo -e "${GREEN}  ✅ Xcode project generated${NC}"

echo ""
echo -e "${GREEN}╔══════════════════════════════════════════════╗"
echo -e "║  ✅ iOS PROJECT READY!                      ║"
echo -e "╚══════════════════════════════════════════════╝${NC}"
echo ""
echo -e "  Next steps:"
echo -e "  ${CYAN}1. Open: ${NC}open iosApp/iosApp.xcodeproj"
echo -e "  ${CYAN}2. Set your Team ID${NC} in Signing & Capabilities"
echo -e "  ${CYAN}3. Select your iPhone/Simulator${NC}"
echo -e "  ${CYAN}4. Press ▶️ Run${NC}"
echo ""
echo -e "  Or build from command line:"
echo -e "  ${YELLOW}xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -sdk iphonesimulator build${NC}"
echo ""

# Open Xcode
open "$PROJECT_DIR/iosApp/iosApp.xcodeproj" 2>/dev/null || true
