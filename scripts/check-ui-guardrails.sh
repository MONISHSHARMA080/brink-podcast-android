#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(git rev-parse --show-toplevel 2>/dev/null || pwd)"
cd "$REPO_ROOT"

BASE_REF="${1:-origin/main}"
MAX_LINES=1000
KOTLIN_ROOT="app/src/main/kotlin"
PKG_ROOT="${KOTLIN_ROOT}/com/brink/podcast"
UI_ROOT="${PKG_ROOT}/ui"
IS_GHA="${GITHUB_ACTIONS:-false}"

failures=0
warnings=0

emit_error() {
    local file="$1"
    local line="$2"
    local msg="$3"
    failures=$((failures + 1))
    if [ "$IS_GHA" = "true" ]; then
        echo "::error file=${file},line=${line}::${msg}"
    else
        echo "ERROR: ${file}:${line}: ${msg}" >&2
    fi
}

emit_warning() {
    local file="$1"
    local line="$2"
    local msg="$3"
    warnings=$((warnings + 1))
    if [ "$IS_GHA" = "true" ]; then
        echo "::warning file=${file},line=${line}::${msg}"
    else
        echo "WARNING: ${file}:${line}: ${msg}" >&2
    fi
}

check_forbidden_pattern() {
    local search_dir="$1"
    local regex="$2"
    local message="$3"
    [ -d "$search_dir" ] || return 0
    while IFS= read -r -d '' kt_file; do
        while IFS=: read -r lineno match_text; do
            [ -n "$lineno" ] || continue
            emit_error "$kt_file" "$lineno" "${message} (${match_text})"
        done < <(grep -Eno "$regex" "$kt_file" || true)
    done < <(find "$search_dir" -type f -name '*.kt' -print0 | sort -z)
}

echo "==> Checking Kotlin file line ceiling (<= ${MAX_LINES} lines) under ${KOTLIN_ROOT}"
if [ -d "$KOTLIN_ROOT" ]; then
    while IFS= read -r -d '' kt_file; do
        line_count="$(wc -l < "$kt_file" | tr -d '[:space:]')"
        if [ "$line_count" -gt "$MAX_LINES" ]; then
            emit_error "$kt_file" "$line_count" "File has ${line_count} lines, exceeding the ${MAX_LINES}-line ceiling."
        fi
    done < <(find "$KOTLIN_ROOT" -type f -name '*.kt' -print0 | sort -z)
fi

echo "==> Checking for forbidden @Suppress/@SuppressWarnings/@SuppressLint annotations under app/src"
check_forbidden_pattern \
    "app/src" \
    '@([A-Za-z]+:)?([A-Za-z0-9_.]+\.)?(Suppress|SuppressWarnings|SuppressLint)\b' \
    "Forbidden suppression annotation; fix the underlying issue instead."

echo "==> Checking layered architecture boundaries, GlobalScope, BoxWithConstraints, and coroutine runCatching bans"
check_forbidden_pattern \
    "${UI_ROOT}" \
    '^[[:space:]]*import[[:space:]]+(com\.brink\.podcast\.data\.source|androidx\.room|io\.ktor|androidx\.media3)\.' \
    "Architecture violation: ui/** must not import data.source, Room, Ktor, or Media3 internals."

check_forbidden_pattern \
    "${PKG_ROOT}/data" \
    '^[[:space:]]*import[[:space:]]+(com\.brink\.podcast\.ui|androidx\.compose)\.' \
    "Architecture violation: data/** must not import UI or Compose packages."

check_forbidden_pattern \
    "${PKG_ROOT}/playback" \
    '^[[:space:]]*import[[:space:]]+(com\.brink\.podcast\.ui|androidx\.compose)\.' \
    "Architecture violation: playback/** must not import UI or Compose packages."

check_forbidden_pattern \
    "${PKG_ROOT}/model" \
    '^[[:space:]]*import[[:space:]]+(android|androidx|io\.ktor)\.' \
    "Architecture violation: model/** must remain pure Kotlin with zero Android/Ktor imports."

check_forbidden_pattern \
    "${UI_ROOT}/designsystem" \
    '^[[:space:]]*import[[:space:]]+com\.brink\.podcast\.ui\.(home|library|search|settings|nowplaying)\.' \
    "Architecture violation: ui/designsystem/** must not depend on feature packages."

check_forbidden_pattern \
    "${KOTLIN_ROOT}" \
    '\bGlobalScope\b' \
    "GlobalScope is forbidden; use an injected structured CoroutineScope."

check_forbidden_pattern \
    "${UI_ROOT}" \
    '\bBoxWithConstraints\b' \
    "BoxWithConstraints is forbidden in ui/**; use LocalWindowInfo.current.containerSize, onSizeChanged, Layout, or drawWithCache."

check_forbidden_pattern \
    "${PKG_ROOT}/data/repository" \
    '(^|[^A-Za-z0-9_])runCatching[[:space:]]*[\{\(]' \
    "Raw stdlib runCatching swallows CancellationException; use com.brink.podcast.model.runSuspendCatching instead."

check_forbidden_pattern \
    "${PKG_ROOT}/playback" \
    '(^|[^A-Za-z0-9_])runCatching[[:space:]]*[\{\(]' \
    "Raw stdlib runCatching swallows CancellationException; use com.brink.podcast.model.runSuspendCatching instead."

check_line() {
    local file="$1"
    local lineno="$2"
    local content="$3"

    if [[ "$content" =~ ^[[:space:]]*import[[:space:]] ]]; then
        return 0
    fi

    if [[ "$content" =~ fallbackToDestructiveMigration ]]; then
        emit_error "$file" "$lineno" "fallbackToDestructiveMigration is forbidden; add an explicit Room Migration with exported schema."
    fi

    if [[ "$file" != "${UI_ROOT}/"* ]]; then
        return 0
    fi

    if [[ "$content" =~ (^|[^A-Za-z0-9_])runCatching[[:space:]]*[\{\(] ]]; then
        emit_error "$file" "$lineno" "Raw stdlib runCatching swallows CancellationException; use com.brink.podcast.model.runSuspendCatching instead."
    fi

    if [[ "$content" =~ (^|[^A-Za-z0-9_])delay[[:space:]]*\( ]] && \
       [[ "$file" != *ViewModel.kt ]] && \
       [[ "$file" != */StatusBannerController.kt ]]; then
        emit_error "$file" "$lineno" "Raw delay() in UI composables causes transition race conditions; key off Transition settlement or route banners through StatusBannerController."
    fi

    if [[ "$content" =~ Color\(0x ]] && \
       [[ "$file" != "${UI_ROOT}/designsystem/theme/"* ]] && \
       [[ "$file" != "${UI_ROOT}/designsystem/liquid/"* ]]; then
        emit_error "$file" "$lineno" "Hardcoded hex Color(0x...) outside theme/liquid; define semantic color tokens in BrinkTheme.kt."
    fi

    if [[ "$content" =~ bypassBackdrop[[:space:]]*=[[:space:]]*is.*Transition ]]; then
        emit_warning "$file" "$lineno" "Toggling bypassBackdrop during transitions breaks modifier/shader node stability (see liquid-glass-hig Rule 6)."
    fi

    if [[ "$content" =~ \.offset[[:space:]]*\([[:space:]]*[xy][[:space:]]*= ]]; then
        emit_warning "$file" "$lineno" "Dp-based Modifier.offset(x=/y=) reads state in composition/layout; prefer lambda Modifier.offset { IntOffset(...) }."
    fi

    if [[ "$content" =~ RectangleShape ]] && [ -f "$file" ]; then
        local start_line=$((lineno > 15 ? lineno - 15 : 1))
        local end_line=$((lineno + 15))
        if sed -n "${start_line},${end_line}p" "$file" | grep -q 'sharedBounds'; then
            emit_warning "$file" "$lineno" "RectangleShape used near sharedBounds; avoid swapping rounded shapes to RectangleShape mid-transition."
        fi
    fi
}

scan_diff() {
    local diff_cmd=("$@")
    local current_file=""
    local current_line=0

    while IFS= read -r diff_line; do
        if [[ "$diff_line" =~ ^\+\+\+[[:space:]]+b/(.+)$ ]]; then
            current_file="${BASH_REMATCH[1]}"
        elif [[ "$diff_line" =~ ^@@[[:space:]]-[0-9,]+[[:space:]]\+([0-9]+)(,[0-9]+)?[[:space:]]@@ ]]; then
            current_line="${BASH_REMATCH[1]}"
        elif [[ "$diff_line" == +* ]] && [[ "$diff_line" != +++* ]]; then
            if [ -n "$current_file" ] && [[ "$current_file" == *.kt ]]; then
                check_line "$current_file" "$current_line" "${diff_line:1}"
            fi
            current_line=$((current_line + 1))
        elif [[ "$diff_line" != -* ]]; then
            current_line=$((current_line + 1))
        fi
    done < <("${diff_cmd[@]}" -- "$KOTLIN_ROOT")
}

if git rev-parse --verify --quiet "${BASE_REF}^{commit}" >/dev/null 2>&1; then
    echo "==> Scanning added Kotlin diff lines against ${BASE_REF} under ${KOTLIN_ROOT}"
    MERGE_BASE="$(git merge-base "$BASE_REF" HEAD 2>/dev/null || echo "$BASE_REF")"
    scan_diff git diff --unified=0 --no-color "$MERGE_BASE"
else
    echo "==> Base ref '${BASE_REF}' not found; skipping diff-scoped checks."
fi

echo "==> Guardrails summary: ${failures} error(s), ${warnings} warning(s)"
if [ "$failures" -gt 0 ]; then
    exit 1
fi
