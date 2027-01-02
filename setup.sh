#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
echo "Sleek Hub setup"
echo "Need: JDK 17 (JAVA_HOME), Android SDK with build-tools 35.0.0 (34 D8 crashes on libadb enums) + platform android-34 (ANDROID_SDK)."
echo "Defaults: JAVA_HOME=\$HOME/workspace/jdk/current ANDROID_SDK=\$HOME/workspace/android-sdk"
if [ ! -f assets/fonts/poppins_regular.ttf ]; then
  echo "Missing assets/fonts/poppins_regular.ttf — add Poppins Regular (OFL, see assets/Poppins-OFL.txt) before building."
fi
# Wireless-ADB watch install libs (see THIRD_PARTY.md). Binaries are not in
# the repo snapshot; fetch + extract them here.
mkdir -p libs jniLibs/arm64-v8a jniLibs/armeabi-v7a jniLibs/x86_64
fetch_aar(){ # url jar-name
  if [ ! -f "libs/$2" ]; then
    echo "Fetching $2"
    tmp="$(mktemp -d)"
    curl -fsSL -o "$tmp/lib.aar" "$1"
    (cd "$tmp" && unzip -oq lib.aar)
    cp "$tmp/classes.jar" "libs/$2"
    for abi in arm64-v8a armeabi-v7a x86_64; do
      cp "$tmp/jni/$abi/"*.so "jniLibs/$abi/" 2>/dev/null || true
    done
    rm -rf "$tmp"
  fi
}
fetch_aar "https://jitpack.io/com/github/MuntashirAkon/libadb-android/3.1.1/libadb-android-3.1.1.aar" libadb-android-3.1.1.jar
fetch_aar "https://jitpack.io/com/github/MuntashirAkon/spake2-java/spake2-android/2.2.1/spake2-android-2.2.1.aar" spake2-android-2.2.1.jar
fetch_aar "https://repo1.maven.org/maven2/org/conscrypt/conscrypt-android/2.5.3/conscrypt-android-2.5.3.aar" conscrypt-android-2.5.3.jar
if [ ! -f libs/bcprov-slim-1.81.jar ]; then
  echo "Fetching Bouncy Castle (slim extract of classes libadb references)"
  tmp="$(mktemp -d)"
  curl -fsSL -o "$tmp/bcprov.jar" "https://repo1.maven.org/maven2/org/bouncycastle/bcprov-jdk15to18/1.81/bcprov-jdk15to18-1.81.jar"
  python3 - "$tmp/bcprov.jar" libs/bcprov-slim-1.81.jar <<'PY'
import zipfile,re,sys,io
bc=zipfile.ZipFile(sys.argv[1]); names=set(bc.namelist())
lib=zipfile.ZipFile('libs/libadb-android-3.1.1.jar')
def refs(d): return set(re.findall(rb'org/bouncycastle/[A-Za-z0-9/$]+',d))
need=set()
for n in lib.namelist():
    if n.endswith('.class'): need|=refs(lib.read(n))
seen=set(); stack=[n.decode()+'.class' for n in need]
while stack:
    c=stack.pop()
    if c in seen or c not in names: continue
    seen.add(c)
    for r in refs(bc.read(c)): stack.append(r.decode()+'.class')
with zipfile.ZipFile(sys.argv[2],'w',zipfile.ZIP_DEFLATED) as out:
    for c in sorted(seen): out.writestr(c,bc.read(c))
print(f"bcprov slim: {len(seen)} classes")
PY
  rm -rf "$tmp"
fi
chmod +x build.sh
echo "Then run ./build.sh"
