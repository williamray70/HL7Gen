#!/bin/bash
# LocalBridge HL7 Test Generator — Build & Run Script
# Requires: Java 21+, Maven 3.6+
# Usage: ./run.sh

set -e
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

echo ""
echo "╔══════════════════════════════════════════════╗"
echo "║   LocalBridge HL7 Test Generator             ║"
echo "╚══════════════════════════════════════════════╝"
echo ""

# Check Java version
JAVA_VER=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}' | cut -d'.' -f1)
if [ "$JAVA_VER" -lt 21 ] 2>/dev/null; then
    echo "ERROR: Java 21 or higher required. Found: Java $JAVA_VER"
    exit 1
fi
echo "Java $JAVA_VER detected ✓"

# Build
echo "Building..."
mvn -q package -DskipTests

echo "Launching GUI..."
mvn -q javafx:run
