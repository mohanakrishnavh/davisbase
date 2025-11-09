#!/bin/bash

# DavisBase Build Script
# This script compiles the DavisBase project

echo "======================================"
echo "  DavisBase Build Script"
echo "======================================"
echo ""

# Check if Java is installed
if ! command -v javac &> /dev/null
then
    echo "Error: Java compiler (javac) not found!"
    echo "Please install Java JDK 8 or higher."
    exit 1
fi

# Display Java version
echo "Java version:"
javac -version
echo ""

# Create bin directory if it doesn't exist
if [ ! -d "bin" ]; then
    echo "Creating bin directory..."
    mkdir -p bin
fi

# Compile the source code
echo "Compiling source code..."
javac -d bin src/database/*.java

# Check compilation status
if [ $? -eq 0 ]; then
    echo ""
    echo "✓ Build successful!"
    echo ""
    echo "To run DavisBase, use:"
    echo "  ./run.sh"
    echo "Or:"
    echo "  java -cp bin database.DavisBase"
    echo ""
else
    echo ""
    echo "✗ Build failed!"
    echo "Please check the error messages above."
    exit 1
fi
