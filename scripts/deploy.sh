#!/bin/sh
# Replaces the running container of one environment.
# Usage: deploy.sh staging 8081 user/library-desk:1.0.7
set -eu
NAME="library-$1"
PORT="$2"
IMAGE="$3"

docker rm -f "$NAME" 2>/dev/null || true
docker run -d --name "$NAME" --restart unless-stopped -p "$PORT:8080" "$IMAGE"
echo "$NAME now runs $IMAGE on port $PORT"
