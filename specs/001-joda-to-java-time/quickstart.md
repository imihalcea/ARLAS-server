# Quickstart : valider la migration

Prérequis : Java 17, Maven, aucun Elasticsearch.

1. Base de départ, avant toute modification : `mvn -B test -pl arlas-tests -am -DskipTests=false`. Attendu : les trois classes de `caracterisation/` et `TimestampMapperTest` au vert.
2. Après chaque étape : même commande. Un test de `caracterisation/` rouge signale un changement de comportement à trancher par un humain (principe III).
3. Audit des imports : `grep -rn "org.joda" arlas-core/src/main/java`. Attendu : aucune occurrence dans `ParamsParser`, `CheckParams`, `TimestampType` ; dans `TimestampTypeMapper`, seulement `getDateTimeFormatter` déprécié et ses classes d'appui.
4. Compilation du projet complet : `mvn -B -q compile` (`ogc-common` compris, SC-003).
5. Cas de référence : dernière ligne de [contracts/dateformat-letters.md](contracts/dateformat-letters.md).
