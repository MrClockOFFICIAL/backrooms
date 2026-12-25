#!/bin/bash
# usage: par.sh N OUTFILE "gradle flags" Test...  : snapshots the repo into /home/user/par/N and runs each test there, so the real source tree is never narrowed
N=$1; OUT=$2; FL=$3; shift 3
D=/home/user/par/$N; mkdir -p $D
find $D -mindepth 1 -maxdepth 1 ! -name .gradle ! -name build ! -name run -exec rm -rf {} +
tar -C ${SRC:-/home/user/backrooms} --exclude=./.git --exclude=./.gradle --exclude=./build --exclude=./dist --exclude=./run --exclude=./references -cf - . | tar -C $D -xf -
cd $D; FMJ=src/gametest/resources/fabric.mod.json; cp $FMJ /tmp/fmj.$N
export JAVA_TOOL_OPTIONS="$JAVA_TOOL_OPTIONS -Drenderpearl.vulkan.allowcpudevice=true" JAVA_HOME=/opt/jdk25 VK_ICD_FILENAMES=/opt/lavapipe/lvp_icd.json XDG_RUNTIME_DIR=/tmp/xdg ALSOFT_DRIVERS=null LIBGL_ALWAYS_SOFTWARE=1
mkdir -p /tmp/xdg; chmod 700 /tmp/xdg; : > $OUT
for T in "$@"; do
  python3 - "$T" $N <<'P'
import json,sys
d=json.load(open('/tmp/fmj.'+sys.argv[2])); d['entrypoints']['fabric-client-gametest']=[sys.argv[1] if '.' in sys.argv[1] else 'net.lal.backrooms.test.'+sys.argv[1]]
json.dump(d,open('/home/user/par/'+sys.argv[2]+'/src/gametest/resources/fabric.mod.json','w'),indent=2)
P
  L=/tmp/par_${N}_$T.log
  timeout 3600 xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runClientGameTest $FL --offline --console=plain > $L 2>&1
  if grep -q "BUILD SUCCESSFUL" $L; then echo "PASS $T" >> $OUT; else echo "FAIL $T: $(grep -m1 -o 'AssertionError: .*' $L)" >> $OUT; fi
  mkdir -p /home/user/tools-run/shots; cp build/run/clientGameTest/screenshots/*.png build/run/clientGameTest/screenshots/pr/*.png /home/user/tools-run/shots/ 2>/dev/null
done
echo ALLDONE >> $OUT
