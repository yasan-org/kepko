#!/usr/bin/env bash

# Builds the Debian package (.deb) of the sample app for the host architecture.
#
# Usage: sample/deb/build.sh <output>
#
# Run :sample:composeApp:packageReleaseDeb first. Needs dpkg-deb.
#
# The package Gradle builds only installs the app under /opt, with no command and no menu entry to start it.
# This adds both, and keeps everything else from that package, including its dependencies.

set -euo pipefail

if [[ $# -ne 1 ]]; then
  sed -n -E '/^# Usage/s/^# //p' "${BASH_SOURCE[0]}" >&2
  exit 1
fi

OUTPUT="$1"

PACKAGE="kepko-sample"
APP_ID="glass.yasan.kepko.sample"
APP_DIR_NAME="Kepko"
ICON="src/commonMain/composeResources/drawable/app_icon.png"

SAMPLE_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE_APP_DIR="$SAMPLE_DIR/composeApp"
WORK_DIR="$COMPOSE_APP_DIR/build/deb"
PACKAGE_DIR="$WORK_DIR/package"

packages=("$COMPOSE_APP_DIR"/build/compose/binaries/main-release/deb/*.deb)
if [[ ${#packages[@]} -ne 1 || ! -f "${packages[0]}" ]]; then
  echo "Expected one package in $COMPOSE_APP_DIR/build/compose/binaries/main-release/deb: run :sample:composeApp:packageReleaseDeb first" >&2
  exit 1
fi

rm -rf "$WORK_DIR"
mkdir -p "$WORK_DIR"
dpkg-deb --raw-extract "${packages[0]}" "$PACKAGE_DIR"

if [[ ! -x "$PACKAGE_DIR/opt/$PACKAGE/bin/$APP_DIR_NAME" ]]; then
  echo "${packages[0]} has no /opt/$PACKAGE/bin/$APP_DIR_NAME" >&2
  exit 1
fi

# On some apps Gradle's package registers a menu entry of its own from its install scripts, which fails on a system
# without a desktop. The entry installed below replaces it, and the scripts do nothing else.
rm -f "$PACKAGE_DIR"/DEBIAN/{preinst,postinst,prerm,postrm} "$PACKAGE_DIR/opt/$PACKAGE"/lib/*.desktop

install -Dm644 "$SAMPLE_DIR/flatpak/$APP_ID.desktop" "$PACKAGE_DIR/usr/share/applications/$APP_ID.desktop"
install -Dm644 "$COMPOSE_APP_DIR/$ICON" "$PACKAGE_DIR/usr/share/icons/hicolor/512x512/apps/$APP_ID.png"

mkdir -p "$PACKAGE_DIR/usr/bin"
cat >"$PACKAGE_DIR/usr/bin/$PACKAGE" <<LAUNCHER
#!/bin/sh
exec "/opt/$PACKAGE/bin/$APP_DIR_NAME" "\$@"
LAUNCHER
chmod 755 "$PACKAGE_DIR/usr/bin/$PACKAGE"

# xz, because older Debian and Ubuntu releases cannot read the zstd that dpkg-deb picks on Ubuntu.
dpkg-deb --root-owner-group -Zxz --build "$PACKAGE_DIR" "$OUTPUT"
