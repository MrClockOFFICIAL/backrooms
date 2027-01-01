#!/bin/bash
# compile level fun; $1 = tasks
cd /home/user/backrooms; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; rm -f /tmp/bc.log
JAVA_HOME=/opt/jdk25 timeout 110 ./gradlew $1 -q --offline -Dorg.gradle.daemon.idletimeout=45000 > /tmp/bc.log 2>&1; echo "exit $?"
grep -A1 "^/.*error:" /tmp/bc.log | sed 's|/home/user/backrooms/src/||;s|java/net/lal/backrooms/||' | grep -v "^--" | cut -c1-230 | head -${2:-70}
