#!/usr/bin/env bash
# Refuse toute écriture sous arlas-tests/ (hook PreToolUse, matcher Edit|Write).
f=$(jq -r '.tool_input.file_path // empty')
racine="${CLAUDE_PROJECT_DIR:-$PWD}"
rel="${f#"$racine"/}"
case "$rel" in
  arlas-tests/*)
    echo "Bloqué : arlas-tests est figé pendant le refactoring" >&2
    exit 2
    ;;
esac
exit 0
