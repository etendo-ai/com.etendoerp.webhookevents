#!/usr/bin/env bash
set -euo pipefail

OWNER="${OWNER:?}"
COMMIT_BRANCH="${COMMIT_BRANCH:?}"
MODULE_MAIN_BRANCH="${MODULE_MAIN_BRANCH:-}"
CORE_URL="https://github.com/${OWNER}/etendo_core.git"
ETENDO_AI_CORE_BRANCH="${ETENDO_AI_CORE_BRANCH:-epic/ETP-3504}"
CLASSIC_DIR="etendo_core"

core="main"
case "$COMMIT_BRANCH" in
  *-Y*) ;;
  develop*|feature/*|epic/*) core="develop" ;;
esac
case "$COMMIT_BRANCH" in
  feature/*|epic/*)
    if git ls-remote --exit-code --heads "$CORE_URL" "$COMMIT_BRANCH" >/dev/null 2>&1; then
      core="$COMMIT_BRANCH"
    fi
    ;;
esac
if [ "$OWNER" = "etendo-ai" ] && { [ "$core" = "main" ] || [ "$core" = "develop" ]; }; then
  core="$ETENDO_AI_CORE_BRANCH"
fi

: > stack.tsv
git clone -q --depth 1 --branch "$core" "$CORE_URL" "$CLASSIC_DIR"
printf 'Etendo Core\t%s\t%s\n' "$core" "$(git -C "$CLASSIC_DIR" rev-parse --short HEAD)" >> stack.tsv
mkdir -p "$CLASSIC_DIR/modules"

candidates() {
  local seen=" " b
  for b in "$COMMIT_BRANCH" "$@" develop main master; do
    [ -n "$b" ] || continue
    case "$seen" in *" $b "*) continue ;; esac
    seen="$seen$b "
    printf '%s\n' "$b"
  done
}

clone_first_existing() {
  local url="$1" dir="$2" label="$3" b; shift 3
  while read -r b; do
    if git ls-remote --exit-code --heads "$url" "$b" >/dev/null 2>&1; then
      git clone -q --depth 1 --branch "$b" "$url" "$dir"
      printf '%s\t%s\t%s\n' "$label" "$b" "$(git -C "$dir" rev-parse --short HEAD)" >> stack.tsv
      return 0
    fi
  done < <(candidates "$@")
  echo "::error::$label: no candidate branch found in $url"
  return 1
}

EXTRA_FILE="${MODULE_DIR:?}/jenkinsExtraModules.txt"
if [ -f "$EXTRA_FILE" ]; then
  tr ',' '\n' < "$EXTRA_FILE" | sed '/^[[:space:]]*$/d' | while read -r url; do
    url="$(printf '%s' "$url" | tr -d '[:space:]' | sed -E 's#^git@github.com:#https://github.com/#')"
    pkg="$(basename "$url" .git)"
    [ -d "$CLASSIC_DIR/modules/$pkg" ] && continue
    clone_first_existing "$url" "$CLASSIC_DIR/modules/$pkg" "$pkg" "$MODULE_MAIN_BRANCH"
  done
fi

column -t -s $'\t' stack.tsv
