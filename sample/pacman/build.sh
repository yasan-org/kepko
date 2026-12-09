#!/usr/bin/env bash

# Builds a pacman package (.pkg.tar.zst) of the sample app for the host architecture.
#
# Usage: sample/pacman/build.sh <version> <output>
#
# Run :sample:composeApp:createReleaseDistributable first. Needs bsdtar and zstd.
#
# The package is assembled directly instead of with makepkg, so that it builds on any Linux distribution.

set -euo pipefail

if [[ $# -ne 2 ]]; then
  sed -n -E '/^# Usage/s/^# //p' "${BASH_SOURCE[0]}" >&2
  exit 1
fi

VERSION="$1"
OUTPUT="$2"

PACKAGE="kepko-sample"
APP_ID="glass.yasan.kepko.sample"
APP_DIR_NAME="Kepko"
ICON="src/commonMain/composeResources/drawable/app_icon.png"
DESCRIPTION="Explore the Kepko design system for Compose Multiplatform"
URL="https://github.com/yasan-org/kepko"
LICENSE="Apache-2.0"
DEPENDS=(
  alsa-lib
  fontconfig
  freetype2
  glibc
  hicolor-icon-theme
  libgl
  libx11
  libxext
  libxi
  libxrender
  libxtst
  zlib
)

case "$(uname -m)" in
  x86_64 | aarch64) ARCH="$(uname -m)" ;;
  *)
    echo "Unsupported architecture: $(uname -m)" >&2
    exit 1
    ;;
esac

SAMPLE_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE_APP_DIR="$SAMPLE_DIR/composeApp"
DISTRIBUTABLE="$COMPOSE_APP_DIR/build/compose/binaries/main-release/app/$APP_DIR_NAME"
WORK_DIR="$COMPOSE_APP_DIR/build/pacman"
PACKAGE_DIR="$WORK_DIR/package"

if [[ ! -d "$DISTRIBUTABLE" ]]; then
  echo "Missing $DISTRIBUTABLE: run :sample:composeApp:createReleaseDistributable first" >&2
  exit 1
fi

rm -rf "$PACKAGE_DIR"
mkdir -p "$PACKAGE_DIR/opt" "$PACKAGE_DIR/usr/bin"
cp -a "$DISTRIBUTABLE" "$PACKAGE_DIR/opt/$PACKAGE"
install -Dm644 "$SAMPLE_DIR/flatpak/$APP_ID.desktop" "$PACKAGE_DIR/usr/share/applications/$APP_ID.desktop"
install -Dm644 "$COMPOSE_APP_DIR/$ICON" "$PACKAGE_DIR/usr/share/icons/hicolor/512x512/apps/$APP_ID.png"
install -Dm644 "$SAMPLE_DIR/../LICENSE" "$PACKAGE_DIR/usr/share/licenses/$PACKAGE/LICENSE"

cat >"$PACKAGE_DIR/usr/bin/$PACKAGE" <<LAUNCHER
#!/bin/sh
exec "/opt/$PACKAGE/bin/$APP_DIR_NAME" "\$@"
LAUNCHER
chmod 755 "$PACKAGE_DIR/usr/bin/$PACKAGE"

{
  echo "pkgname = $PACKAGE"
  echo "pkgbase = $PACKAGE"
  echo "xdata = pkgtype=pkg"
  echo "pkgver = $VERSION-1"
  echo "pkgdesc = $DESCRIPTION"
  echo "url = $URL"
  echo "builddate = $(date -u +%s)"
  echo "packager = Yasan Glass"
  echo "size = $(du --summarize --bytes "$PACKAGE_DIR" | cut -f1)"
  echo "arch = $ARCH"
  echo "license = $LICENSE"
  for dependency in "${DEPENDS[@]}"; do
    echo "depend = $dependency"
  done
} >"$WORK_DIR/.PKGINFO"
mv "$WORK_DIR/.PKGINFO" "$PACKAGE_DIR/.PKGINFO"

OUTPUT="$(cd "$(dirname "$OUTPUT")" && pwd)/$(basename "$OUTPUT")"
cd "$PACKAGE_DIR"
OWNER=(--uid 0 --gid 0 --uname root --gname root)
LANG=C bsdtar -czf .MTREE --format=mtree "${OWNER[@]}" \
  --options='!all,use-set,type,uid,gid,mode,time,size,md5,sha256,link' \
  .PKGINFO opt usr
LANG=C bsdtar --no-fflags "${OWNER[@]}" -cf - .MTREE .PKGINFO opt usr | zstd -c -T0 -19 - >"$OUTPUT"
