#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
SRC="$ROOT/src/main/c"
OUT="$ROOT/src/main/resources/META-INF/robovm/ios"
JAVA_HOME="${JAVA_HOME:?JAVA_HOME must be set to a JDK}"

mkdir -p "$OUT/ios-arm64" "$OUT/ios-simulator-arm64" "$OUT/ios-simulator-x86_64"

build() {
	local sdk="$1"
	local arch="$2"
	local platform="$3"
	local minVersion="$4"
	local sysroot
	sysroot="$(xcrun --sdk "$sdk" --show-sdk-path)"
	local tmp
	tmp="$(mktemp -d)"
	xcrun --sdk "$sdk" clang -arch "$arch" -isysroot "$sysroot" "$minVersion" \
		-O2 -fPIC -I"$JAVA_HOME/include" -I"$JAVA_HOME/include/darwin" -I"$SRC" \
		-c "$SRC/java_tsf.c" -o "$tmp/java_tsf.o"
	/usr/bin/libtool -static -o "$OUT/$platform/libtsf.a" "$tmp/java_tsf.o"
	xcrun strip -S "$OUT/$platform/libtsf.a"
	rm -rf "$tmp"
}

build iphoneos arm64 ios-arm64 "-miphoneos-version-min=13.0"
build iphonesimulator arm64 ios-simulator-arm64 "-mios-simulator-version-min=13.0"
build iphonesimulator x86_64 ios-simulator-x86_64 "-mios-simulator-version-min=13.0"