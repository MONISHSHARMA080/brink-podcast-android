#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(git rev-parse --show-toplevel 2>/dev/null || pwd)"
cd "$REPO_ROOT"

BASE_REF="${1:-origin/main}"
MAX_LINES=1000
KOTLIN_ROOT="app/src/main/kotlin"
UI_ROOT="app/src/main/kotlin/com/brink/podcast/ui"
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
if [ -d "app/src" ]; then
    while IFS= read -r -d '' kt_file; do
        while IFS=: read -r lineno match_text; do
            [ -n "$lineno" ] || continue
            emit_error "$kt_file" "$lineno" "Forbidden suppression annotation (${match_text}); fix the underlying issue instead."
        done < <(grep -Eno '@([A-Za-z]+:)?([A-Za-z0-9_.]+\.)?(Suppress|SuppressWarnings|SuppressLint)\b' "$kt_file" || true)
    done < <(find "app/src" -type f -name '*.kt' -print0 | sort -z)
fi

check_line() {
    local file="$1"
    local lineno="$2"
    local content="$3"

    if [[ "$content" =~ ^[[:space:]]*import[[:space:]] ]]; then
        return 0
    fi

    if [[ "$content" =~ BoxWithConstraints ]]; then
        emit_warning "$file" "$lineno" "BoxWithConstraints introduced; prefer LocalWindowInfo.current.containerSize, onSizeChanged, or drawWithCache."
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
            if [ -n "$current_file" ]; then
                check_line "$current_file" "$current_line" "${diff_line:1}"
            fi
            current_line=$((current_line + 1))
        elif [[ "$diff_line" != -* ]]; then
            current_line=$((current_line + 1))
        fi
    done < <("${diff_cmd[@]}" -- "$UI_ROOT")
}

if git rev-parse --verify --quiet "${BASE_REF}^{commit}" >/dev/null 2>&1; then
    echo "==> Scanning added UI diff lines against ${BASE_REF} under ${UI_ROOT}"
    MERGE_BASE="$(git merge-base "$BASE_REF" HEAD 2>/dev/null || echo "$BASE_REF")"
    scan_diff git diff --unified=0 --no-color "$MERGE_BASE"
else
    echo "==> Base ref '${BASE_REF}' not found; scanning all UI files under ${UI_ROOT}"
    if [ -d "$UI_ROOT" ]; then
        while IFS= read -r -d '' ui_file; do
            lineno=0
            while IFS= read -r line_content || [ -n "$line_content" ]; do
                lineno=$((lineno + 1))
                check_line "$ui_file" "$lineno" "$line_content"
            done < "$ui_file"
        done < <(find "$UI_ROOT" -type f -name '*.kt' -print0 | sort -z)
    fi
fi

echo "==> UI guardrails summary: ${failures} error(s), ${warnings} warning(s)"
if [ "$failures" -gt 0 ]; then
    exit 1
fi
