#!/bin/sh
# Chạy GUI web (cần Maven + JDK 17). Dùng: scripts/run-web.sh [starter]
ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT/${1:-starter}" && exec mvn -q spring-boot:run
