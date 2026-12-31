#!/usr/bin/env bash

# Bumps the version, the Android sample's version code and the generated native package
# versions, tags it and creates a GitHub release whose notes list the pull requests and commits
# since the previous release.
#
# Usage: scripts/release.sh
#
# Environment:
#   BUMP          patch, minor or major (default: patch)
#   FORCE         true to release even if nothing changed since the last release
#   DRY_RUN       true to only print the next version and its release notes
#   MAVEN_CENTRAL true to publish this release to Maven Central (default: false)
#   GH_TOKEN      token for the GitHub CLI; releases it creates trigger other workflows

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(dirname "$SCRIPT_DIR")"
BUILD_FILE="$PROJECT_DIR/build.gradle.kts"
SAMPLE_BUILD_FILE="$PROJECT_DIR/sample/androidApp/build.gradle.kts"
CARGO_MANIFEST_FILE="$PROJECT_DIR/native/rust/kepko-icons/Cargo.toml"
CARGO_LOCK_FILE="$PROJECT_DIR/native/rust/kepko-icons/Cargo.lock"
DOTNET_PROJECT_FILE="$PROJECT_DIR/native/dotnet/Kepko.Icons/Kepko.Icons.csproj"

BUMP="${BUMP:-patch}"
FORCE="${FORCE:-false}"
DRY_RUN="${DRY_RUN:-false}"
MAVEN_CENTRAL="${MAVEN_CENTRAL:-false}"

case "$BUMP" in
  patch | minor | major) ;;
  *) echo "❌ Error: unknown bump '$BUMP' (use patch, minor or major)"; exit 1 ;;
esac

case "$MAVEN_CENTRAL" in
  true | false) ;;
  *) echo "❌ Error: unknown MAVEN_CENTRAL '$MAVEN_CENTRAL' (use true or false)"; exit 1 ;;
esac

cd "$PROJECT_DIR"

REPO="${GITHUB_REPOSITORY:-$(gh repo view --json nameWithOwner --jq .nameWithOwner)}"
REPO_URL="https://github.com/$REPO"

summary() {
  echo "$1"
  if [[ -n "${GITHUB_STEP_SUMMARY:-}" ]]; then
    echo "$1" >>"$GITHUB_STEP_SUMMARY"
  fi
}

CURRENT="$(sed -nE 's/^ *version = "([0-9]+\.[0-9]+\.[0-9]+)"$/\1/p' "$BUILD_FILE")"
if [[ -z "$CURRENT" ]]; then
  echo "❌ Error: no version found in $BUILD_FILE"
  exit 1
fi

SAMPLE_VERSION_CODE="$(sed -nE 's/^ *versionCode = ([0-9]+)$/\1/p' "$SAMPLE_BUILD_FILE")"
if [[ -z "$SAMPLE_VERSION_CODE" ]]; then
  echo "❌ Error: no version code found in $SAMPLE_BUILD_FILE"
  exit 1
fi

CARGO_VERSION="$(sed -nE 's/^version = "([0-9]+\.[0-9]+\.[0-9]+)"$/\1/p' "$CARGO_MANIFEST_FILE")"
if [[ "$CARGO_VERSION" != "$CURRENT" ]]; then
  echo "❌ Error: Cargo version '$CARGO_VERSION' does not match Gradle version '$CURRENT' in $CARGO_MANIFEST_FILE"
  exit 1
fi

DOTNET_VERSION="$(sed -nE 's:.*<Version>([0-9]+\.[0-9]+\.[0-9]+)</Version>.*:\1:p' "$DOTNET_PROJECT_FILE")"
if [[ "$DOTNET_VERSION" != "$CURRENT" ]]; then
  echo "❌ Error: .NET version '$DOTNET_VERSION' does not match Gradle version '$CURRENT' in $DOTNET_PROJECT_FILE"
  exit 1
fi

if ! git rev-parse -q --verify "refs/tags/$CURRENT" >/dev/null; then
  echo "❌ Error: the current version $CURRENT has no tag to compare against"
  exit 1
fi

# Writes release notes for the commits in <range> to <file>, comparing <from> to <to>.
write_notes() {
  local file="$1" range="$2" from="$3" to="$4"
  local commits pull_requests=""
  commits="$(git log --reverse --format='%H%x09%s' "$range")"

  # Pull requests merged into each commit, oldest first and listed once.
  while IFS=$'\t' read -r sha _; do
    [[ -z "$sha" ]] && continue
    pull_requests+="$(gh api "repos/$REPO/commits/$sha/pulls" \
      --jq '.[] | select(.merged_at != null) | "\(.number)\t\(.title)\t\(.html_url)"')"$'\n'
  done <<<"$commits"
  pull_requests="$(awk -F'\t' 'NF && !seen[$1]++' <<<"$pull_requests")"

  {
    echo "## Pull requests"
    echo
    if [[ -n "$pull_requests" ]]; then
      # Pull requests with the same title are listed once, with all their links.
      awk -F'\t' '
        !($2 in links) { order[++count] = $2; links[$2] = "" }
        { links[$2] = links[$2] (links[$2] == "" ? "" : ", ") "[#" $1 "](" $3 ")" }
        END { for (i = 1; i <= count; i++) print "- " order[i] " (" links[order[i]] ")" }
      ' <<<"$pull_requests"
    else
      echo "No pull requests were merged in this release."
    fi
    echo
    echo "## Commits"
    echo
    if [[ -n "$commits" ]]; then
      while IFS=$'\t' read -r sha subject; do
        echo "- [\`${sha:0:7}\`]($REPO_URL/commit/$sha) $subject"
      done <<<"$commits"
    else
      echo "No commits since $from."
    fi
    echo
    echo "**Full Changelog**: $REPO_URL/compare/$from...$to"
  } >"$file"
}

# A run that pushed its tag but failed to create the release leaves the current
# version without a release. Create it instead of bumping again, so the Publish
# workflow still runs for that version.
if ! RELEASE_ERROR="$(gh api "repos/$REPO/releases/tags/$CURRENT" --silent 2>&1)"; then
  if [[ "$RELEASE_ERROR" != *"HTTP 404"* ]]; then
    echo "❌ Error: could not check for a release of $CURRENT: $RELEASE_ERROR"
    exit 1
  fi

  PREVIOUS="$(git describe --tags --abbrev=0 --match '[0-9]*.[0-9]*.[0-9]*' "$CURRENT^" 2>/dev/null || true)"
  if [[ -z "$PREVIOUS" ]]; then
    echo "❌ Error: $CURRENT has no release and no earlier version tag to write its notes from"
    exit 1
  fi
  # Leave out the version bump commit, as a normal release does.
  RANGE="$PREVIOUS..$CURRENT"
  if [[ "$(git log -1 --format=%s "$CURRENT")" == "Bump version to $CURRENT" ]]; then
    RANGE="$PREVIOUS..$CURRENT^"
  fi

  NOTES="$(mktemp)"
  write_notes "$NOTES" "$RANGE" "$PREVIOUS" "$CURRENT"

  if [[ "$DRY_RUN" == "true" ]]; then
    summary "Dry run: $CURRENT is tagged but has no release, so it would create that release (from $PREVIOUS)."
    summary ""
    summary "$(cat "$NOTES")"
    exit 0
  fi

  if [[ "$MAVEN_CENTRAL" == "true" ]]; then
    printf '\n<!-- maven-central -->\n' >>"$NOTES"
  fi
  gh release create "$CURRENT" --repo "$REPO" --title "$CURRENT" --notes-file "$NOTES" --verify-tag
  summary "Released [$CURRENT]($REPO_URL/releases/tag/$CURRENT), which was tagged but had no release. Run again for a new version."
  exit 0
fi

if [[ -z "$(git log --format=%H "$CURRENT..HEAD")" && "$FORCE" != "true" ]]; then
  summary "No changes since $CURRENT, so nothing was released."
  exit 0
fi

IFS=. read -r MAJOR MINOR PATCH <<<"$CURRENT"
case "$BUMP" in
  major) NEXT="$((MAJOR + 1)).0.0" ;;
  minor) NEXT="$MAJOR.$((MINOR + 1)).0" ;;
  patch) NEXT="$MAJOR.$MINOR.$((PATCH + 1))" ;;
esac

if git rev-parse -q --verify "refs/tags/$NEXT" >/dev/null; then
  echo "❌ Error: tag $NEXT already exists"
  exit 1
fi

NOTES="$(mktemp)"
write_notes "$NOTES" "$CURRENT..HEAD" "$CURRENT" "$NEXT"

if [[ "$DRY_RUN" == "true" ]]; then
  summary "Dry run: would release $NEXT (from $CURRENT)."
  summary ""
  summary "$(cat "$NOTES")"
  exit 0
fi

sed -i.bak -E "s/^( *version = \")$CURRENT(\")$/\1$NEXT\2/" "$BUILD_FILE"
rm "$BUILD_FILE.bak"

sed -i.bak -E "s/^( *versionCode = )$SAMPLE_VERSION_CODE$/\\1$((SAMPLE_VERSION_CODE + 1))/" "$SAMPLE_BUILD_FILE"
rm "$SAMPLE_BUILD_FILE.bak"

sed -i.bak -E "s/^(version = \")$CURRENT(\")$/\1$NEXT\2/" "$CARGO_MANIFEST_FILE"
rm "$CARGO_MANIFEST_FILE.bak"

awk -v old="$CURRENT" -v new="$NEXT" '
  /^\[\[package\]\]$/ { in_package = 0 }
  /^name = "kepko-icons"$/ { in_package = 1; print; next }
  in_package && $0 == "version = \"" old "\"" {
    print "version = \"" new "\""
    in_package = 0
    updated = 1
    next
  }
  { print }
  END { if (!updated) exit 1 }
' "$CARGO_LOCK_FILE" > "$CARGO_LOCK_FILE.tmp" || {
  rm -f "$CARGO_LOCK_FILE.tmp"
  echo "❌ Error: could not update the kepko-icons version in $CARGO_LOCK_FILE"
  exit 1
}
mv "$CARGO_LOCK_FILE.tmp" "$CARGO_LOCK_FILE"

sed -i.bak -E "s:<Version>$CURRENT</Version>:<Version>$NEXT</Version>:" "$DOTNET_PROJECT_FILE"
rm "$DOTNET_PROJECT_FILE.bak"

git add "$BUILD_FILE" "$SAMPLE_BUILD_FILE" "$CARGO_MANIFEST_FILE" "$CARGO_LOCK_FILE" "$DOTNET_PROJECT_FILE"
git commit -m "Bump version to $NEXT"
git tag -a "$NEXT" -m "$NEXT"
git push --atomic origin HEAD:main "refs/tags/$NEXT"

if [[ "$MAVEN_CENTRAL" == "true" ]]; then
  printf '\n<!-- maven-central -->\n' >>"$NOTES"
fi
gh release create "$NEXT" --repo "$REPO" --title "$NEXT" --notes-file "$NOTES" --verify-tag

summary "Released [$NEXT]($REPO_URL/releases/tag/$NEXT)."
