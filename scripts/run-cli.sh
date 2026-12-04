#!/bin/sh
# Chạy CLI MiniPay chỉ với JDK (không cần Maven). Dùng: scripts/run-cli.sh starter [--store mem|h2] [--db duong/dan]
# Nếu có h2.jar (đặt biến H2_JAR) thì dùng kho H2; nếu không dùng kho trong bộ nhớ.
set -e
ROOT=$(cd "$(dirname "$0")/.." && pwd)
P=${1:-starter}; if [ $# -gt 0 ]; then shift; fi
OUT="$ROOT/.build/$P"; mkdir -p "$OUT"
javac -encoding UTF-8 -d "$OUT" $(find "$ROOT/$P/src/main/java" -name '*.java' ! -path '*/web/*')
CP="$OUT${H2_JAR:+:$H2_JAR}"
exec java -cp "$CP" vn.phenikaa.minipay.cli.MiniPayCli "$@"
