# Implementation Plan: Remplacer Joda-Time par java.time dans arlas-core

**Branch**: `demo-06` (feature `001-joda-to-java-time`) | **Date**: 2026-11-29 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/001-joda-to-java-time/spec.md`

## Summary

`ParamsParser`, `CheckParams`, `TimestampType` et `TimestampTypeMapper` passent de Joda-Time à `java.time`. Les motifs `dateformat` des clients gardent leur sens Joda-Time : un traducteur de motif Joda-Time vers `java.time` (`JodaPatternTranslator`) construit le `DateTimeFormatter`, rejette les lettres inconnues de Joda-Time et fixe les valeurs par défaut que Joda-Time applique. `TimestampTypeMapper.getDateTimeFormatter` reste en Joda-Time, marquée `@Deprecated`, pour `ogc-common` ; une méthode parallèle `getJavaTimeFormatter` porte la version `java.time`. Les tests de caractérisation jugent chaque étape.

## Technical Context

**Language/Version**: Java 17 (`<release>17</release>`, `pom.xml`)

**Primary Dependencies**: `java.time` (JDK) ; `joda-time` 2.14.1 reste déclarée dans `arlas-core/pom.xml` pour `ogc-common` et la méthode dépréciée

**Storage**: N/A

**Testing**: JUnit 5 dans `arlas-tests` ; `mvn -B test -pl arlas-tests -am -DskipTests=false` (commande de `AGENTS.md`), sans Elasticsearch pour `caracterisation/` et `TimestampMapperTest`

**Target Platform**: service REST sur JVM (Linux)

**Project Type**: web-service multi-modules Maven (`arlas-commons`, `arlas-core`, `ogc-common`, `stac-api`, `arlas-tests`)

**Performance Goals**: N/A ; le formateur est construit à chaque requête comme aujourd'hui, sans cache

**Constraints**: `ogc-common` non modifié (FR-007) ; zones de `docs/zones.md`

**Scale/Scope**: 4 fichiers de production modifiés, 1 classe ajoutée dans `arlas-core`, tests ajoutés dans `arlas-tests`

## Constitution Check

*GATE : à passer avant la phase 0, revérifié après la phase 1.*

| Principe | Verdict | Justification |
|---|---|---|
| I. `dateformat` compatible | Passe sous condition | Le traducteur conserve `Y` (année de l'ère) et `x` (année de semaine) ; les lettres inconnues de Joda-Time restent rejetées (research.md, décisions 1 à 4) |
| II. Tests dans `arlas-tests` | Passe | Tout test ajouté va dans `arlas-tests/src/test/java/io/arlas/server/tests/` |
| III. Caractérisation comme juge | **Conflit à trancher** | `TimestampTypeStrictCaracterisationTest` lit le champ public `TimestampType.dateTimeFormatter` avec l'API Joda-Time (`withZoneUTC().parseDateTime(..).getMillis()`, `getYear()`). Un champ `java.time` ne compile plus avec ce test (research.md, décision 5) |
| IV. Zonage | Passe | `TimestampTypeMapper` en zone verte ; `ParamsParser` et `CheckParams` en zone jaune, tests de caractérisation posés par la démonstration 4. `TimestampType` et le nouveau traducteur ne figurent pas dans `docs/zones.md` : traités en zone jaune |

Après conception, le conflit du principe III reste ouvert. Il exige une décision humaine consignée (FR-004) avant l'implémentation de `TimestampType`. Aucune autre violation.

## Project Structure

### Documentation (this feature)

```text
specs/001-joda-to-java-time/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── dateformat-letters.md
└── tasks.md             # produit par /speckit-tasks
```

### Source Code (repository root)

```text
arlas-core/src/main/java/io/arlas/server/core/
├── model/response/TimestampType.java   # formateurs java.time
└── utils/
    ├── CheckParams.java                # checkDateFormat via le traducteur
    ├── ParamsParser.java               # parseDate via le traducteur
    ├── TimestampTypeMapper.java        # getJavaTimeFormatter, formatDate, parseDate
    └── JodaPatternTranslator.java      # nouveau : motif Joda-Time vers DateTimeFormatter

arlas-tests/src/test/java/io/arlas/server/tests/
├── caracterisation/                    # juge, inchangé sauf décision humaine
└── utils/JodaPatternTranslatorTest.java  # nouveau : lettres, défauts, rejets

ogc-common/                             # non modifié
```

**Structure Decision**: structure multi-modules existante conservée ; le traducteur est un utilitaire de `arlas-core/utils`, à côté de `TimestampTypeMapper`.

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| Deux formateurs coexistent dans `TimestampTypeMapper` (Joda-Time déprécié, `java.time`) | `ogc-common` hors périmètre consomme la version Joda-Time (décision de clarification) | Migrer `ogc-common` sort du périmètre (FR-007) |
