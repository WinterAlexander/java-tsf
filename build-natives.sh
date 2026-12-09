#!/usr/bin/env bash
#
# Rebuilds the native TinySoundFont libraries bundled in src/main/resources/natives.
#
# Desktop libraries are cross-compiled with Zig. Android libraries require an
# Android NDK and CMake. The checked-in binaries were built with this script;
# normal builds do not need a native toolchain.
#
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
SRC="$ROOT/src/main/c"
OUT="$ROOT/src/main/resources/natives"
ZIG="${ZIG:-zig}"
JAVA_HOME="${JAVA_HOME:?JAVA_HOME must be set to a JDK}"

mkdir -p "$OUT"/linux-x86_64 "$OUT"/linux-aarch64 "$OUT"/linux-arm \
	"$OUT"/windows-x86_64 "$OUT"/windows-aarch64 \
	"$OUT"/macos-x86_64 "$OUT"/macos-aarch64 \
	"$OUT"/android-arm64-v8a "$OUT"/android-armeabi-v7a "$OUT"/android-x86 \
	"$OUT"/android-x86_64

if [[ -d "$JAVA_HOME/include/linux" ]]; then
	JNI_MD_INC="$JAVA_HOME/include/linux"
elif [[ -d "$JAVA_HOME/include/darwin" ]]; then
	JNI_MD_INC="$JAVA_HOME/include/darwin"
else
	echo "Could not find the JNI platform headers in $JAVA_HOME/include" >&2
	exit 1
fi

"$ZIG" cc -target x86_64-linux-gnu -shared -O2 -s \
	-I"$JAVA_HOME/include" -I"$JNI_MD_INC" \
	-o "$OUT/linux-x86_64/libtsf.so" "$SRC/java_tsf.c"

"$ZIG" cc -target aarch64-linux-gnu -shared -O2 -s \
	-I"$JAVA_HOME/include" -I"$JNI_MD_INC" \
	-o "$OUT/linux-aarch64/libtsf.so" "$SRC/java_tsf.c"

"$ZIG" cc -target arm-linux-gnueabihf -shared -O2 -s \
	-I"$JAVA_HOME/include" -I"$JNI_MD_INC" \
	-o "$OUT/linux-arm/libtsf.so" "$SRC/java_tsf.c"

"$ZIG" cc -target x86_64-macos -dynamiclib -O2 -s \
	-I"$JAVA_HOME/include" -I"$JNI_MD_INC" \
	-o "$OUT/macos-x86_64/libtsf.dylib" "$SRC/java_tsf.c"

"$ZIG" cc -target aarch64-macos -dynamiclib -O2 -s \
	-I"$JAVA_HOME/include" -I"$JNI_MD_INC" \
	-o "$OUT/macos-aarch64/libtsf.dylib" "$SRC/java_tsf.c"

CLEANUP=""
if [[ -d "$JAVA_HOME/include/win32" ]]; then
	WIN_INC="$JAVA_HOME/include/win32"
else
	WIN_INC="$(mktemp -d)"
	CLEANUP="$WIN_INC"

	cat > "$WIN_INC/jni_md.h" <<'EOF'
#ifndef _JAVASOFT_JNI_MD_H_
#define _JAVASOFT_JNI_MD_H_

#define JNIEXPORT __declspec(dllexport)
#define JNIIMPORT __declspec(dllimport)
#define JNICALL __stdcall

typedef long jint;
typedef __int64 jlong;
typedef signed char jbyte;

#endif /* !_JAVASOFT_JNI_MD_H_ */
EOF
fi

trap 'if [[ -n "$CLEANUP" ]]; then rm -rf "$CLEANUP"; fi' EXIT

"$ZIG" cc -target x86_64-windows-gnu -shared -O2 -s \
	-I"$JAVA_HOME/include" -I"$WIN_INC" \
	-o "$OUT/windows-x86_64/tsf.dll" "$SRC/java_tsf.c"
rm -f "$OUT/windows-x86_64/java_tsf.lib"

"$ZIG" cc -target aarch64-windows-gnu -shared -O2 -s \
	-I"$JAVA_HOME/include" -I"$WIN_INC" \
	-o "$OUT/windows-aarch64/tsf.dll" "$SRC/java_tsf.c"
rm -f "$OUT/windows-aarch64/java_tsf.lib"

NDK="${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-}}"
if [[ -z "$NDK" || ! -d "$NDK" ]]; then
	echo "ANDROID_NDK_HOME/ANDROID_NDK_ROOT is not set, skipping Android natives" >&2
	exit 0
fi

CMAKE="${CMAKE:-cmake}"
if ! command -v "$CMAKE" >/dev/null 2>&1; then
	echo "CMake is not available, skipping Android natives" >&2
	exit 0
fi

case "$(uname)" in
	Darwin) HOST_TAG=darwin-x86_64 ;;
	*) HOST_TAG=linux-x86_64 ;;
esac
STRIP="$NDK/toolchains/llvm/prebuilt/$HOST_TAG/bin/llvm-strip"

for abi in arm64-v8a armeabi-v7a x86 x86_64; do
	BUILD="$ROOT/build/android-$abi"
	rm -rf "$BUILD"
	"$CMAKE" -S "$SRC" -B "$BUILD" \
		-DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
		-DANDROID_ABI="$abi" \
		-DANDROID_PLATFORM=android-26 \
		-DCMAKE_BUILD_TYPE=Release \
		-DCMAKE_LIBRARY_OUTPUT_DIRECTORY="$BUILD/out" >/dev/null
	"$CMAKE" --build "$BUILD" --config Release >/dev/null
	cp "$BUILD/out/libtsf.so" "$OUT/android-$abi/libtsf.so"
	"$STRIP" --strip-unneeded "$OUT/android-$abi/libtsf.so"
done