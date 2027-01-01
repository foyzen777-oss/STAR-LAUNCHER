#!/usr/bin/env bash
set -euo pipefail
engine="$(mktemp -d)"
sha=a82ffd63b77cac3803132b953c574f49bc32d793
curl -fsSL --retry 4 "https://codeload.github.com/ZalithLauncher/ZalithLauncher2/tar.gz/$sha" | tar -xz --strip-components=1 -C "$engine"
python3 integrate.py "$engine"
rustup target add aarch64-linux-android armv7-linux-androideabi i686-linux-android x86_64-linux-android
mkdir -p "$HOME/.cargo/bin"
curl -fsSL --retry 4 "https://github.com/bbqsrc/cargo-ndk/releases/download/v4.1.2/cargo-ndk-x86_64-unknown-linux-gnu-v4.1.2.tgz" | tar -xz -C "$HOME/.cargo/bin" --strip-components=1
chmod +x "$HOME/.cargo/bin"/cargo-ndk*
export PATH="$HOME/.cargo/bin:$PATH"
cargo ndk --version
export ANDROID_NDK_HOME="$(ls -d "$ANDROID_HOME"/ndk/* | sort -V | tail -1)"
out="$PWD"
cd "$engine"
chmod +x gradlew
./gradlew ZalithLauncher:assembleDebug -Darch=arm64 --max-workers=2 -Pkotlin.compiler.execution.strategy=in-process --console=plain
apk="$(find ZalithLauncher/build/outputs/apk/debug -name '*.apk' -print -quit)"
tools="$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)"
"$tools/apksigner" verify "$apk"
"$tools/aapt" dump badging "$apk" | grep 'launchable-activity: name=.star.Phone'
unzip -l "$apk" | grep -E 'assets/(app.js|studio.js|runtimes/jre-25/version|index.html)'
cp "$apk" "$out/STAR-Android-arm64.apk"
