#!/bin/bash
# Starts the test server in $CT_TEST_DIR/server with a FIFO as stdin so scripts can send console commands.
# Logs go to server/console.log. Requires JAVA (Java 25) on PATH or JAVA_BIN set.
set -e
DIR="${CT_TEST_DIR:-$(cd "$(dirname "$0")" && pwd)/work}/server"
cd "$DIR"
[ -p stdin.fifo ] || mkfifo stdin.fifo
echo "=== RUN START $(date) ===" >> console.log
sleep infinity > stdin.fifo &
echo $! > holder.pid
nohup "${JAVA_BIN:-java}" -Xmx2G -jar paper.jar --nogui < stdin.fifo >> console.log 2>&1 &
echo $! > server.pid
echo "server starting (pid $(cat server.pid)); tail -f $DIR/console.log"
