#!/usr/bin/env bash

# Builds an AppImage of the sample app for the host architecture.
#
# Usage: sample/appimage/build.sh <version> <output>
#
# Run :sample:composeApp:createReleaseDistributable first. Needs curl.

set -euo pipefail

if [[ $# -ne 2 ]]; then
  sed -n -E '/^# Usage/s/^# //p' "${BASH_SOURCE[0]}" >&2
  exit 1
fi

VERSION="$1"
OUTPUT="$2"

APP_ID="glass.yasan.kepko.sample"
APP_DIR_NAME="Kepko"
ICON="src/commonMain/composeResources/drawable/app_icon.png"
APPIMAGETOOL_VERSION="1.9.1"

case "$(uname -m)" in
  x86_64)
    ARCH="x86_64"
    APPIMAGETOOL_SHA256="ed4ce84f0d9caff66f50bcca6ff6f35aae54ce8135408b3fa33abfc3cb384eb0"
    ;;
  aarch64)
    ARCH="aarch64"
    APPIMAGETOOL_SHA256="f0837e7448a0c1e4e650a93bb3e85802546e60654ef287576f46c71c126a9158"
    ;;
  *)
    echo "Unsupported architecture: $(uname -m)" >&2
    exit 1
    ;;
esac

SAMPLE_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE_APP_DIR="$SAMPLE_DIR/composeApp"
DISTRIBUTABLE="$COMPOSE_APP_DIR/build/compose/binaries/main-release/app/$APP_DIR_NAME"
WORK_DIR="$COMPOSE_APP_DIR/build/appimage"
APP_DIR="$WORK_DIR/AppDir"

if [[ ! -d "$DISTRIBUTABLE" ]]; then
  echo "Missing $DISTRIBUTABLE: run :sample:composeApp:createReleaseDistributable first" >&2
  exit 1
fi

rm -rf "$APP_DIR"
mkdir -p "$APP_DIR/usr/lib"
cp -a "$DISTRIBUTABLE" "$APP_DIR/usr/lib/$APP_DIR_NAME"
install -m644 "$SAMPLE_DIR/flatpak/$APP_ID.desktop" "$APP_DIR/$APP_ID.desktop"
install -m644 "$COMPOSE_APP_DIR/$ICON" "$APP_DIR/$APP_ID.png"
ln -s "$APP_ID.png" "$APP_DIR/.DirIcon"

cat >"$APP_DIR/AppRun" <<APPRUN
#!/bin/sh
exec "\$(dirname "\$(readlink -f "\$0")")/usr/lib/$APP_DIR_NAME/bin/$APP_DIR_NAME" "\$@"
APPRUN
chmod 755 "$APP_DIR/AppRun"

APPIMAGETOOL="$WORK_DIR/appimagetool-$APPIMAGETOOL_VERSION-$ARCH.AppImage"
if [[ ! -x "$APPIMAGETOOL" ]]; then
  curl -fsSL -o "$APPIMAGETOOL.download" \
    "https://github.com/AppImage/appimagetool/releases/download/$APPIMAGETOOL_VERSION/appimagetool-$ARCH.AppImage"
  sha256sum --check <<<"$APPIMAGETOOL_SHA256  $APPIMAGETOOL.download"
  chmod 755 "$APPIMAGETOOL.download"
  mv "$APPIMAGETOOL.download" "$APPIMAGETOOL"
fi

# appimagetool is an AppImage itself; extracting it avoids needing FUSE on the build machine.
ARCH="$ARCH" VERSION="$VERSION" "$APPIMAGETOOL" --appimage-extract-and-run --no-appstream "$APP_DIR" "$OUTPUT"
