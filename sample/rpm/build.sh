#!/usr/bin/env bash

# Builds the RPM package (.rpm) of the sample app for the host architecture.
#
# Usage: sample/rpm/build.sh <version> <output>
#
# Run :sample:composeApp:createReleaseDistributable first. Needs rpmbuild.
#
# The package Gradle can build only installs the app under /opt, with no command and no menu entry to start it,
# so this one is built from the distributable instead.

set -euo pipefail

if [[ $# -ne 2 ]]; then
  sed -n -E '/^# Usage/s/^# //p' "${BASH_SOURCE[0]}" >&2
  exit 1
fi

# RPM does not allow a hyphen in a version. A tilde is its way to mark a pre-release: 1.2.0~rc1 sorts before 1.2.0.
VERSION="$(tr - '~' <<<"$1")"
OUTPUT="$2"

PACKAGE="kepko-sample"
APP_ID="glass.yasan.kepko.sample"
APP_DIR_NAME="Kepko"
ICON="src/commonMain/composeResources/drawable/app_icon.png"
DESCRIPTION="Explore the Kepko design system for Compose Multiplatform"
URL="https://github.com/yasan-org/kepko"
LICENSE="Apache-2.0"

SAMPLE_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE_APP_DIR="$SAMPLE_DIR/composeApp"
DISTRIBUTABLE="$COMPOSE_APP_DIR/build/compose/binaries/main-release/app/$APP_DIR_NAME"
WORK_DIR="$COMPOSE_APP_DIR/build/rpm"

if [[ ! -d "$DISTRIBUTABLE" ]]; then
  echo "Missing $DISTRIBUTABLE: run :sample:composeApp:createReleaseDistributable first" >&2
  exit 1
fi

rm -rf "$WORK_DIR"
mkdir -p "$WORK_DIR"

cat >"$WORK_DIR/launcher" <<LAUNCHER
#!/bin/sh
exec "/opt/$PACKAGE/bin/$APP_DIR_NAME" "\$@"
LAUNCHER

# The app ships a ready-made Java runtime: it must not be stripped, compressed or split into debug packages.
cat >"$WORK_DIR/$PACKAGE.spec" <<SPEC
Name: $PACKAGE
Version: $VERSION
Release: 1
Summary: $DESCRIPTION
License: $LICENSE
URL: $URL

%global debug_package %{nil}
%global __os_install_post %{nil}
%global _build_id_links none

%description
$DESCRIPTION

%install
mkdir -p %{buildroot}/opt
cp -a "$DISTRIBUTABLE" %{buildroot}/opt/$PACKAGE
install -Dm755 "$WORK_DIR/launcher" %{buildroot}/usr/bin/$PACKAGE
install -Dm644 "$SAMPLE_DIR/flatpak/$APP_ID.desktop" %{buildroot}/usr/share/applications/$APP_ID.desktop
install -Dm644 "$COMPOSE_APP_DIR/$ICON" %{buildroot}/usr/share/icons/hicolor/512x512/apps/$APP_ID.png
install -Dm644 "$SAMPLE_DIR/../LICENSE" %{buildroot}/usr/share/licenses/$PACKAGE/LICENSE

%files
/opt/$PACKAGE
/usr/bin/$PACKAGE
/usr/share/applications/$APP_ID.desktop
/usr/share/icons/hicolor/512x512/apps/$APP_ID.png
%license /usr/share/licenses/$PACKAGE/LICENSE
SPEC

rpmbuild -bb --define "_topdir $WORK_DIR/rpmbuild" "$WORK_DIR/$PACKAGE.spec"

packages=("$WORK_DIR"/rpmbuild/RPMS/*/*.rpm)
if [[ ${#packages[@]} -ne 1 || ! -f "${packages[0]}" ]]; then
  echo "Expected rpmbuild to produce one package in $WORK_DIR/rpmbuild/RPMS" >&2
  exit 1
fi
cp "${packages[0]}" "$OUTPUT"
