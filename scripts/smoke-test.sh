#!/bin/sh
# Checks that the deployed app answers, and that the answers are exactly right.
# Usage: smoke-test.sh 8081 1.0.7
set -eu
VERSION="$2"
# From inside an agent, the published ports are on host.docker.internal.
URL="http://${SMOKE_HOST:-host.docker.internal}:$1"

check() {
  answer=$(curl -fsS --max-time 5 "$URL$1")
  if [ "$answer" != "$2" ]; then
    echo "FAILED $1: expected '$2', got '$answer'"
    exit 1
  fi
  echo "OK     $1 = $answer"
}

# The app needs a moment to start: try for 30 seconds.
tries=0
until curl -fsS --max-time 2 "$URL/health" >/dev/null 2>&1; do
  tries=$((tries + 1))
  if [ "$tries" -ge 30 ]; then
    echo "FAILED: no answer from $URL/health"
    exit 1
  fi
  sleep 1
done

check "/health" "OK"
check "/version" "$VERSION"
check "/fine?type=book&days=10" "2.00"
