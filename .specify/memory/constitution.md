<!--
Sync Impact Report
Version change: (modèle non rempli) → 1.0.0
Principes ajoutés : I. Compatibilité du paramètre dateformat ; II. Tests dans arlas-tests ;
III. Tests de caractérisation comme juge d'arlas-core ; IV. Zonage des modifications
Sections ajoutées : Modèle de persistance des specs ; Gouvernance
Sections supprimées : section 3 du modèle (non demandée), cinquième principe
TODO différés : aucun
-->
# ARLAS-server Constitution

## Core Principles

### I. Le paramètre public `dateformat` reste compatible
Toute modification MUST conserver le comportement du paramètre `dateformat` pour les clients
existants : syntaxe des motifs Joda-Time, absence de `||` dans la valeur, usage limité aux champs
date interrogés par `f` avec `gt`, `lt`, `gte`, `lte` et `range`.
Preuve : `docs/docs/arlas-api-exploration.md` (description du paramètre `dateformat`).

### II. Tout nouveau test va dans `arlas-tests`
Un test ajouté MUST se placer dans le module `arlas-tests`. Les tests sans Elasticsearch se
lancent par `mvn -B test -pl arlas-tests -am -DskipTests=false`.
Preuve : `AGENTS.md`.

### III. Les tests de caractérisation jugent toute modification d'`arlas-core`
Toute modification d'`arlas-core` MUST laisser au vert les tests de
`arlas-tests/src/test/java/io/arlas/server/tests/caracterisation/`. Un test de ce répertoire qui
échoue signale un changement de comportement, à trancher par un humain avant de modifier le test.
Preuve : les classes `ParseDateCaracterisationTest`, `CheckDateFormatCaracterisationTest` et
`TimestampTypeStrictCaracterisationTest` du répertoire, et la commande dédiée de `AGENTS.md`.

### IV. Le zonage borne les modifications
Toute modification MUST respecter la zone du fichier touché, telle que définie dans
`docs/zones.md` : zone verte en boucle autonome, zone jaune après tests de caractérisation, zone
rouge en binôme avec un humain, sinon aucune modification.
Preuve : `docs/zones.md`.

## Modèle de persistance des specs

Le modèle retenu est flow-forward : la spec guide le changement à venir, puis n'est pas
resynchronisée avec le code. Le code reste la référence de l'existant, les specs décrivent les
changements.

## Governance

Cette constitution ne contient que des principes déjà vérifiables dans le dépôt, chacun suivi du
fichier qui le prouve. Un principe est ajouté, modifié ou retiré par un commit qui met à jour
ce fichier et sa preuve. La version suit le versionnement sémantique : MAJOR pour un retrait ou une
redéfinition de principe, MINOR pour un ajout ou une extension, PATCH pour une clarification. Les
specs, plans et tâches vérifient leur conformité à ces principes avant implémentation.

**Version**: 1.0.0 | **Ratified**: 2026-11-29 | **Last Amended**: 2026-11-29
