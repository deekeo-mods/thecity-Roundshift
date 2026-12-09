#!/bin/bash
# Roundshift 빌드: ./build.sh <jar 폴더> <TaCZ·Mixin·JEI jar 폴더>  (컴파일용 jar 모음, 빌드 방법은 README)
set -e
L=${1:-/home/claude/lib}
LC=${2:-/home/claude/libc}   # TaCZ·Mixin jar 폴더
GSON=${3:-/opt/gradle-8.14.3/lib/gson-2.10.jar}   # 게임에 들어 있는 Gson(컴파일용)
cd "$(dirname "$0")"
CP="$L/neoforge-21.1.265-client.jar:$(ls $L/*.jar | grep -v srg.jar | grep -v neoforge-21.1.265-client | tr '\n' ':')$L/client-1.21.1-20240808.144430-srg.jar:$(ls $LC/tacz-*.jar):$(ls $LC/sponge-mixin-*.jar):$(ls $LC/jei-*.jar 2>/dev/null | head -1):$GSON"   # JEI = 컴파일용(선택 연동, jar에 안 들어감)
rm -rf out jar
javac --release 21 -nowarn -encoding UTF-8 -proc:none -cp "$CP" -d out $(find src -name "*.java")
mkdir jar && cp -r res/* jar/ && cp -r out/roundshift jar/
VER=$(grep -m1 '^version' res/META-INF/neoforge.mods.toml | cut -d'"' -f2)
rm -f roundshift.jar roundshift-*.jar
(cd jar && zip -qr -X ../roundshift.jar .)
echo "roundshift.jar ($VER)"
