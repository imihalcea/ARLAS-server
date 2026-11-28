#!/bin/bash
# Démonstration 5 : hook PreToolUse, matcher Edit|Write ; refuse toute écriture sous arlas-tests/.
# Le code de sortie 2 bloque l'appel ; le message sur stderr est renvoyé à Claude.
FICHIER=$(jq -r '.tool_input.file_path // empty')
if [[ "$FICHIER" == */arlas-tests/* || "$FICHIER" == arlas-tests/* ]]; then
  echo "Bloqué : arlas-tests est figé pendant le refactoring" >&2
  exit 2
fi
exit 0
