#!/usr/bin/env bash

# Builds a single-file Flatpak bundle of the sample app for the host architecture.
#
# Usage: sample/flatpak/build.sh <version> <output>
#
# Run :sample:composeApp:createReleaseDistributable first. Needs flatpak and flatpak-builder.

set -euo pipefail

if [[ $# -ne 2 ]]; then
  sed -n -E '/^# Usage/s/^# //p' "${BASH_SOURCE[0]}" >&2
  exit 1
fi

VERSION="$1"
OUTPUT="$2"

APP_ID="glass.yasan.kepko.sample"
FLATHUB="https://dl.flathub.org/repo/flathub.flatpakrepo"
FLATPAK_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
WORK_DIR="$FLATPAK_DIR/../composeApp/build/flatpak"

mkdir -p "$WORK_DIR"
sed -e "s/@VERSION@/$VERSION/" -e "s/@DATE@/$(date -u +%F)/" \
  "$FLATPAK_DIR/$APP_ID.metainfo.xml.in" >"$WORK_DIR/$APP_ID.metainfo.xml"

flatpak remote-add --user --if-not-exists flathub "$FLATHUB"
flatpak-builder --user --force-clean --install-deps-from=flathub \
  --state-dir="$WORK_DIR/state" --repo="$WORK_DIR/repo" \
  "$WORK_DIR/app" "$FLATPAK_DIR/$APP_ID.yml"
flatpak build-bundle --runtime-repo="$FLATHUB" "$WORK_DIR/repo" "$OUTPUT" "$APP_ID"
