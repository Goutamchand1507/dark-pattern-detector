#!/usr/bin/env bash
# Runs the Dark Pattern Detector. First run builds the project (needs internet once).
cd "$(dirname "$0")" || exit 1
if [ ! -f target/dark-pattern-detector.jar ]; then
  echo "Building the project for the first time. This downloads Selenium and takes 1-2 minutes..."
  mvn -q clean package -DskipTests || { echo "Build failed. See README, Troubleshooting."; exit 1; }
fi
java -jar target/dark-pattern-detector.jar "$@"
