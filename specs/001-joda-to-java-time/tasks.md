---

description: "Liste des tâches : remplacer Joda-Time par java.time dans arlas-core"
---

# Tasks: Remplacer Joda-Time par java.time dans arlas-core

**Input**: documents de `/specs/001-joda-to-java-time/` (plan.md, spec.md, research.md, data-model.md, contracts/dateformat-letters.md, quickstart.md)

**Prerequisites**: plan.md, spec.md

**Tests**: le plan prévoit `JodaPatternTranslatorTest` et des tests de `TimestampTypeMapper` (research.md, décisions 8 et 9). Les tests de `arlas-tests/src/test/java/io/arlas/server/tests/caracterisation/` jugent chaque étape et ne sont modifiés que sur décision humaine (FR-002, principe III).

**Organization**: tâches groupées par user story.

## Format: `[ID] [P?] [Story] Description`

Commande de test (sans Elasticsearch) : `mvn -B test -pl arlas-tests -am -DskipTests=false`.

Chemins : `CORE` = `arlas-core/src/main/java/io/arlas/server/core`, `TESTS` = `arlas-tests/src/test/java/io/arlas/server/tests`.

Zones (`docs/zones.md`, FR-005) : `TimestampTypeMapper` en zone verte ; `ParamsParser`, `CheckParams`, `TimestampType` et `JodaPatternTranslator` en zone jaune.

## Phase 1: Setup

- [ ] T001 Lancer `mvn -B test -pl arlas-tests -am -DskipTests=false` avant toute modification et vérifier que les trois classes de `TESTS/caracterisation/` et `TESTS/.../TimestampMapperTest` sont au vert (base de départ, quickstart.md étape 1)
- [ ] T002 [P] Lancer `mvn -B -q compile` et noter que `ogc-common` compile (référence pour SC-003 et FR-007)

---

## Phase 2: Foundational (bloque les deux user stories)

**Purpose**: le traducteur de motifs partagé par `ParamsParser`, `CheckParams` et `TimestampTypeMapper`.

- [ ] T003 [P] Écrire `TESTS/utils/JodaPatternTranslatorTest.java` : pour chaque lettre de `contracts/dateformat-letters.md`, un test du sens Joda-Time ; cas de référence `yyyy-MM-dd` sur `2026-01-05` donne `1767571200000`, `YYYY-MM-dd` sur `2024-12-30` donne `1735516800000`, `xxxx-'W'ww` sur `2026-W01` donne `1766966400000` ; motifs sans jour (`yyyy-MM`) avec défauts Joda-Time ; `yy` avec pivot 2000 ; rejet par `IllegalArgumentException` de `q`, `Q`, `u`, `n` ; couvrir aussi `Z`, `z`, `SSS`, `a`
- [x] T004 Créer `CORE/utils/JodaPatternTranslator.java` : traduit un motif Joda-Time en `DateTimeFormatter` UTC par `DateTimeFormatterBuilder` selon `contracts/dateformat-letters.md` (`Y` en `YEAR_OF_ERA`, `x` en `IsoFields.WEEK_BASED_YEAR`, `w` en `IsoFields.WEEK_OF_WEEK_BASED_YEAR`), défauts Joda-Time par `parseDefaulting` (année 1970, mois 1, jour 1, heures à 0, lundi pour un motif de semaine sans jour), années à deux chiffres par `appendValueReduced`, `IllegalArgumentException` pour toute lettre hors de l'ensemble Joda-Time (research.md, décisions 1 à 4)
- [ ] T005 Lancer la commande de test et vérifier que `JodaPatternTranslatorTest` passe ; tout écart avec la documentation consignée dans research.md est noté pour décision humaine

**Checkpoint**: le traducteur est vert, les user stories peuvent commencer.

---

## Phase 3: User Story 1 - Les dates reçues par l'API restent lues comme aujourd'hui (Priority: P1) 🎯 MVP

**Goal**: `ParamsParser` et `CheckParams` sans import `org.joda`, comportement identique.

**Independent Test**: lancer `ParseDateCaracterisationTest` et `CheckDateFormatCaracterisationTest` sans Elasticsearch, sans les modifier.

- [ ] T006 [US1] Migrer `CORE/utils/CheckParams.java` : `checkDateFormat` construit le formateur par `JodaPatternTranslator` et convertit `IllegalArgumentException` en `InvalidParameterException` ; `null` ou vide reste accepté, `||` dans le format lève `NotAllowedException` (FR-001, spec « Comportement actuel »)
- [x] T007 [US1] Migrer `CORE/utils/ParamsParser.java` : `parseDate` utilise `JodaPatternTranslator`, convertit en millisecondes UTC, conserve l'opération de date après `||`, rend `now` tel quel, rejette `now-1d` et un horodatage en millisecondes quand un format est fourni, rejette trois parties séparées par `||`, attrape `DateTimeParseException` (research.md, décision 7) ; supprimer tous les imports `org.joda`
- [ ] T008 [US1] Lancer la commande de test : `ParseDateCaracterisationTest` et `CheckDateFormatCaracterisationTest` au vert sans modification de test ; tout test rouge est consigné et soumis à décision humaine (FR-004), jamais corrigé en silence
- [ ] T009 [US1] Vérifier `grep -n "org.joda" CORE/utils/ParamsParser.java CORE/utils/CheckParams.java` : aucune occurrence (SC-002)

**Checkpoint**: US1 fonctionnelle et testable seule.

---

## Phase 4: User Story 2 - Les types d'horodatage gardent leurs formateurs (Priority: P2)

**Goal**: `TimestampType` et `TimestampTypeMapper` en `java.time`, avec `getDateTimeFormatter` Joda-Time conservée et dépréciée pour `ogc-common`.

**Independent Test**: lancer `TimestampTypeStrictCaracterisationTest` (après la décision de T012) et `TimestampMapperTest`.

- [ ] T010 [P] [US2] Écrire dans `TESTS/utils/TimestampTypeMapperTest.java` des tests qui figent le comportement actuel, avant migration, de `TimestampTypeMapper.parseDate`, `formatDate` et `getTimestamp` (liste `a||b` de formats, `epoch_second`, `epoch_millis`) ; les exécuter sur le code Joda-Time actuel et vérifier qu'ils passent (research.md, décision 8)
- [ ] T011 [US2] Ajouter dans `CORE/utils/TimestampTypeMapper.java` la méthode `getJavaTimeFormatter` basée sur `java.time` ; `epoch_second` par `appendValue(ChronoField.INSTANT_SECONDS)`, `epoch_millis` par `Instant.ofEpochMilli` ; conserver `getDateTimeFormatter` avec sa signature Joda-Time et la marquer `@Deprecated` (FR-008, research.md, décision 8)
- [ ] T012 [US2] **Décision humaine requise (FR-004)** : trancher le conflit du principe III sur `TimestampTypeStrictCaracterisationTest` entre les options A (faire évoluer le test, recommandée), B et C de research.md, décision 5 ; consigner la décision dans `research.md` avant T013. Les tâches T013 à T016 restent bloquées jusque-là
- [ ] T013 [US2] Migrer `CORE/model/response/TimestampType.java` vers `java.time` : champ `dateTimeFormatter` de type `java.time.format.DateTimeFormatter` (`null` pour les epoch et `UNKNOWN`), formateurs ISO par `DateTimeFormatterBuilder` avec `appendValue(field, 1, n, SignStyle.NORMAL)` pour que `strict_date` lise `2026-1-5` et `26-01-05`, chaque `strict_X` référence la même instance que `X` (33 variantes) ; aucun import `org.joda` (FR-001, research.md, décision 6)
- [ ] T014 [US2] Mettre à jour `TESTS/caracterisation/TimestampTypeStrictCaracterisationTest.java` selon la décision de T012 (option A : identité du formateur `java.time`, `2026-1-5` donne `1767571200000`, `26-01-05` donne l'année 26) ; seule modification de test autorisée, conditionnée à la décision consignée
- [ ] T015 [US2] Adapter `CORE/utils/TimestampTypeMapper.java` à `TimestampType` migré : `parseDate`, `formatDate` et `getTimestamp` utilisent `getJavaTimeFormatter`, `getTimestamp` attrape aussi `DateTimeParseException` pour passer au format suivant de `a||b` (research.md, décision 7) ; `getDateTimeFormatter` déprécié reste fonctionnel pour `ogc-common`
- [ ] T016 [US2] Lancer la commande de test : `TimestampTypeStrictCaracterisationTest`, `TimestampMapperTest`, `TimestampTypeMapperTest` au vert

**Checkpoint**: US1 et US2 fonctionnent.

---

## Phase 5: Polish & Cross-Cutting Concerns

- [ ] T017 Audit des imports : `grep -rn "org.joda" arlas-core/src/main/java` ; attendu : aucune occurrence dans `ParamsParser`, `CheckParams`, `TimestampType`, et dans `TimestampTypeMapper` seulement `getDateTimeFormatter` déprécié et ses classes d'appui (SC-002)
- [ ] T018 Lancer `mvn -B -q compile` puis la commande de test complète : `ogc-common` compile sans modification (FR-007, SC-003), les trois classes de `caracterisation/` passent (SC-001)
- [ ] T019 Vérifier que `git diff --stat` ne touche ni `ogc-common/` ni les tests existants hors décision de T012, et que la dépendance `joda-time` reste déclarée dans `arlas-core/pom.xml`
- [ ] T020 Consigner dans `research.md` la décision humaine de chaque règle « accident » ou « point à trancher » dont le résultat a changé (SC-004), ou noter qu'aucune n'a changé
- [ ] T021 Dérouler `quickstart.md` de bout en bout

---

## Dependencies & Execution Order

- Phase 1 puis Phase 2 (bloquante), puis US1 et US2, puis Polish.
- US1 dépend de T004. US2 dépend de T004 pour T011 et T015.
- T012 (décision humaine) bloque T013 à T016 ; T010 et T011 progressent sans elle.
- T006 et T007 touchent des fichiers différents mais T008 les valide ensemble.

### Parallel Opportunities

- T001 et T002 (T002 après T001 si la base doit être validée d'abord).
- T003 en parallèle de la lecture de T004.
- Après T005 : US1 (T006 à T009) et US2 (T010, T011) en parallèle ; T013 à T016 attendent T012.

## Implementation Strategy

### MVP First (User Story 1)

1. Phases 1 et 2.
2. Phase 3 : US1.
3. Valider par les tests de caractérisation de `ParamsParser` et `CheckParams`.

### Incremental Delivery

1. US1 livrée, puis T010 et T011 de US2.
2. Décision humaine T012, puis T013 à T016.
3. Polish.

## Notes

- Un test de `caracterisation/` rouge signale un changement de comportement à trancher par un humain.
- Commits petits, un par tâche ou groupe logique.

---

## Phase 6: Convergence

- [ ] T022 Traiter la limite documentée de `JodaPatternTranslator` : un motif qui mêle les champs de semaine (`x`, `w`) aux champs du calendrier (`y`, `M`, `d`) est refusé alors que Joda-Time le lit ; soit le prendre en charge et le couvrir dans `TESTS/utils/JodaPatternTranslatorTest.java`, soit consigner dans `research.md` la décision humaine de l'abandonner (FR-003, FR-004, research.md décision 1) (partial)
- [ ] T023 Justifier ou ramener à `DateTimeParseException` le `catch (DateTimeException | IllegalArgumentException)` de `ParamsParser.parseDate`, plus large que le `DateTimeParseException` prévu par T007 ; consigner le choix dans `research.md` (research.md, décision 7) (unrequested)
