#!/bin/bash
# Sends one console command to the running test server, e.g.  ./console.sh worldborder get
DIR="${CT_TEST_DIR:-$(cd "$(dirname "$0")" && pwd)/work}/server"
echo "$*" > "$DIR/stdin.fifo"
