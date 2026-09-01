#!/bin/bash

# DavisBase Test Script
# Compiles src/ and test/ together and runs the integration test suite.
# Exits non-zero if any test fails (usable in CI).

echo "======================================"
echo "  DavisBase Test Script"
echo "======================================"
echo ""

if ! command -v javac &> /dev/null
then
    echo "Error: Java compiler (javac) not found!"
    echo "Please install Java JDK 8 or higher."
    exit 1
fi

if [ ! -d "bin" ]; then
    mkdir -p bin
fi

echo "Compiling source and tests..."
javac -d bin src/database/*.java test/database/*.java

if [ $? -ne 0 ]; then
    echo ""
    echo "✗ Compilation failed!"
    exit 1
fi

# The engine writes to a "data" directory (and several oddly-named
# siblings -- see test/database/DatabaseEngineTest.java's class javadoc)
# relative to the current working directory, so run from the repo root
# and clean up anything a previous run left behind first.
find . -maxdepth 1 -name "data*" -exec rm -rf {} \; 2>/dev/null

echo ""
java -cp bin database.DatabaseEngineTest
exit_code=$?

# Tests create their own throwaway data directories; don't leave them
# committed or lying around after a local run.
find . -maxdepth 1 -name "data*" -exec rm -rf {} \; 2>/dev/null

exit $exit_code
