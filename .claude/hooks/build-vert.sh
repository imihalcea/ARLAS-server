#!/bin/bash
# Hook d'arrêt : juge, puis exécution à blanc ; code 2 et résumé sur stderr si l'un échoue.
# mvn absent du PATH (service d'arrière-plan d'Open Code) : SDKMAN chargé ici ; toujours absent, code 1, sans relance.
cd "$(git rev-parse --show-toplevel)" || exit 0
if ! command -v mvn >/dev/null; then
  SDK="${SDKMAN_DIR:-$HOME/.sdkman}/bin/sdkman-init.sh"
  [ -f "$SDK" ] && source "$SDK"
  command -v mvn >/dev/null || { echo "build-vert.sh : mvn introuvable, contrôle non fait." >&2; exit 1; }
fi
JOURNAL=$(mktemp)
trap 'rm -f "$JOURNAL"' EXIT
if ! mvn -B test -pl arlas-tests -am -DskipTests=false -Dtest='io.arlas.server.tests.caracterisation.*Test' \
    -Dsurefire.failIfNoSpecifiedTests=false > "$JOURNAL" 2>&1; then
  grep -E '<<< FAILURE|COMPILATION ERROR|\[ERROR\] /|Tests run:.*Fail' "$JOURNAL" | sort -u | head -15 >&2
  echo "Juge en échec : corrige arlas-core, sans toucher à arlas-tests ni annuler la recette." >&2
  exit 2
fi
if ! mvn -B -q org.openrewrite.maven:rewrite-maven-plugin:6.46.1:dryRun \
    -Drewrite.recipeArtifactCoordinates=org.openrewrite.recipe:rewrite-joda:0.10.1 \
    -Drewrite.activeRecipes=io.arlas.formation.FormatsClientsSansJoda -DfailOnDryRunResults=true > "$JOURNAL" 2>&1; then
  echo "Exécution à blanc en échec : la recette trouve encore des changements (target/rewrite/rewrite.patch)." >&2
  exit 2
fi
exit 0
