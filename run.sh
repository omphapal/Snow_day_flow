#!/bin/sh
set -eu
cd "$(dirname "$0")"
[ -f build/dayflow.jar ] || ./build-offline.sh
exec java -Xmx384m -jar build/dayflow.jar "$@"
