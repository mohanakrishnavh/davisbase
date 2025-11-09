#!/bin/bash

# DavisBase Run Script
# This script runs the DavisBase application

echo "======================================"
echo "  Starting DavisBase..."
echo "======================================"
echo ""

# Check if compiled classes exist
if [ ! -d "bin/database" ]; then
    echo "Error: Compiled classes not found!"
    echo "Please run ./build.sh first to compile the project."
    exit 1
fi

# Check if Java is installed
if ! command -v java &> /dev/null
then
    echo "Error: Java runtime (java) not found!"
    echo "Please install Java JRE/JDK 8 or higher."
    exit 1
fi

# Run the application
java -cp bin database.DavisBase
