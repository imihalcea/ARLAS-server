# Feature Specification: Remplacer Joda-Time par java.time dans arlas-core

**Feature Branch**: `demo-06`

**Created**: 2026-11-29

**Status**: Draft

**Input**: User description: "Remplacer Joda-Time par `java.time` dans `arlas-core` : `ParamsParser`, `CheckParams`, `TimestampType`, `TimestampTypeMapper`. Le comportement actuel est figé par les tests de `arlas-tests/src/test/java/io/arlas/server/tests/caracterisation/`. Hors périmètre : `ogc-common` et les tests existants."

## Clarifications

### Session 2026-11-29

- Q: Les lettres `Y` et `x` d'un `dateformat` client doivent-elles garder le sens Joda-Time après la migration ? → A: Oui, le sens Joda-Time est conservé (`Y` = année de l'ère, `x` = année de semaine) ; l'implémentation traduit ces lettres vers `java.time`.
- Q: Comment `TimestampTypeMapper.getDateTimeFormatter` doit-il évoluer, `ogc-common` en consommant la version Joda-Time ? → A: Ajouter une méthode parallèle basée sur `java.time` et garder l'ancienne, marquée dépréciée, pour `ogc-common`.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Les dates reçues par l'API restent lues comme aujourd'hui (Priority: P1)

Un client de l'API d'exploration envoie une date accompagnée d'un `dateformat`. Après le remplacement de Joda-Time, la date est convertie en millisecondes et les formats invalides sont rejetés comme avant.

**Why this priority**: l'analyse des dates est le chemin que traversent toutes les requêtes à filtre temporel.

**Independent Test**: lancer les tests de `arlas-tests/src/test/java/io/arlas/server/tests/caracterisation/` sans Elasticsearch, sans modifier ces tests.

**Acceptance Scenarios**:

1. **Given** le format `yyyy-MM-dd`, **When** le client envoie `2026-01-05`, **Then** la valeur convertie est `1767571200000`.
2. **Given** le format `yyyy-MM-dd`, **When** le client envoie `2026-01-05||+1d`, **Then** la valeur est `1767571200000||+1d`.
3. **Given** le format `yyyy-MM-dd q`, **When** la validité du format est contrôlée, **Then** le format est rejeté comme paramètre invalide.
4. **Given** un format contenant `||`, **When** sa validité est contrôlée, **Then** l'accès est refusé comme aujourd'hui.

---

### User Story 2 - Les types d'horodatage gardent leurs formateurs (Priority: P2)

Un développeur d'ARLAS-server utilise les types d'horodatage (`TimestampType`) et leur conversion (`TimestampTypeMapper`) pour lire ou écrire des dates. Après le remplacement, chaque type lit et écrit les mêmes valeurs qu'avant.

**Why this priority**: ces types alimentent la conversion des champs date, mais moins de requêtes clientes que l'analyse des paramètres.

**Independent Test**: lancer `TimestampTypeStrictCaracterisationTest` et les tests existants de `TimestampMapperTest`.

**Acceptance Scenarios**:

1. **Given** le type `strict_date`, **When** la date `2026-1-5` est lue, **Then** le résultat est `1767571200000`.
2. **Given** le type `strict_date`, **When** la date `26-01-05` est lue, **Then** l'année lue est 26.
3. **Given** chaque variante `strict_*`, **When** son formateur est comparé à celui de la variante non stricte, **Then** ils sont identiques.

---

### Edge Cases

- Un format client dont une lettre change de sens entre Joda-Time et `java.time` (`YYYY`, `xxxx`) : le sens Joda-Time est conservé (voir « Invariants »).
- Un format `null` ou vide : accepté sans erreur par `checkDateFormat`.
- Un horodatage en millisecondes ou `now-1d` accompagné d'un format : rejeté comme invalide.

## Comportement actuel *(obligatoire)*

| Règle actuelle | Preuve | Statut proposé |
|---|---|---|
| `checkDateFormat` accepte un format `null` ou vide | `CheckDateFormatCaracterisationTest#formatAbsentAccepte` | point à trancher |
| `checkDateFormat` accepte `yyyy-MM-dd'T'HH:mm:ss` | `CheckDateFormatCaracterisationTest#formatUsuelAccepte` | contrat |
| `checkDateFormat` refuse un format contenant `\|\|` | `CheckDateFormatCaracterisationTest#deuxBarresInterditesDansUnFormat` | contrat |
| `checkDateFormat` rejette une lettre de motif inconnue de Joda-Time (`q`) | `CheckDateFormatCaracterisationTest#lettreInconnueDeJodaRejetee` | point à trancher |
| `checkDateFormat` accepte `YYYY-MM-dd` et `xxxx-'W'ww` | `CheckDateFormatCaracterisationTest#formatsClientsAcceptes` | contrat |
| `parseDate` convertit une date au format en millisecondes | `ParseDateCaracterisationTest#dateAuFormatConvertieEnMillisecondes` | contrat |
| `parseDate` rend `now` tel quel | `ParseDateCaracterisationTest#nowRenduTelQuel` | contrat |
| `parseDate` rejette `now-1d` quand un format est fourni | `ParseDateCaracterisationTest#nowMoinsUnJourRejeteAvecUnFormat` | accident |
| `parseDate` conserve l'opération de date après `\|\|` | `ParseDateCaracterisationTest#operationDeDateConserveeApresLesDeuxBarres` | contrat |
| `parseDate` rejette trois parties séparées par `\|\|` | `ParseDateCaracterisationTest#troisPartiesSepareesParDeuxBarresRejetees` | point à trancher |
| `parseDate` rejette un horodatage en millisecondes quand un format est fourni | `ParseDateCaracterisationTest#horodatageEnMillisecondesRejeteAvecUnFormat` | accident |
| `parseDate` rend la valeur telle quelle sans format ou sans conversion | `ParseDateCaracterisationTest#sansFormatValeurRendueTelleQuelle`, `#sansConversionValeurRendueTelleQuelle` | contrat |
| `parseDate` lit `YYYY` comme l'année de l'ère (`2024-12-30` donne `1735516800000`) | `ParseDateCaracterisationTest#formatClientAnneeEnMajuscules` | contrat |
| `parseDate` lit `x` comme l'année de semaine (`2026-W01` donne `1766966400000`) | `ParseDateCaracterisationTest#formatClientSemaineIso` | contrat |
| Chaque variante `strict_*` (33) reprend le formateur de la variante non stricte | `TimestampTypeStrictCaracterisationTest#chaqueVarianteStricteReprendLeFormateurNonStrict` | accident |
| `strict_date` accepte un mois et un jour à un chiffre | `TimestampTypeStrictCaracterisationTest#strictDateAccepteMoisEtJourAUnChiffre` | accident |
| `strict_date` lit une année à deux chiffres comme l'an 26 | `TimestampTypeStrictCaracterisationTest#strictDateLitUneAnneeADeuxChiffresCommeLAn26` | accident |
| `TimestampTypeMapper` convertit les horodatages et les dates selon un format ou un type | aucun test | point à trancher |

## Comportement cible *(obligatoire)*

- `ParamsParser`, `CheckParams`, `TimestampType` et `TimestampTypeMapper` s'appuient sur `java.time`. Seule exception : la méthode dépréciée `TimestampTypeMapper.getDateTimeFormatter`, conservée en Joda-Time pour `ogc-common`.
- Les règles classées « contrat » ci-dessus produisent les mêmes résultats qu'avant.
- Pour chaque règle classée « accident » ou « point à trancher », la décision de la conserver ou de l'abandonner est prise par un humain avant l'implémentation, jamais par modification silencieuse d'un test.

## Invariants *(obligatoire)*

- Les lettres `Y` (année de l'ère) et `x` (année de semaine) d'un `dateformat` client gardent leur sens Joda-Time (principe I de la constitution). Les clients qui les envoient ne sont pas identifiés dans le dépôt, donc le sens est préservé par défaut.

## Frontière du périmètre *(obligatoire)*

- Hors périmètre : le module `ogc-common`, dont `FilterToElastic` importe Joda-Time et consomme `TimestampTypeMapper.getDateTimeFormatter`. `TimestampTypeMapper` reçoit une méthode parallèle basée sur `java.time` ; `getDateTimeFormatter` (Joda-Time) reste en place, marquée `@Deprecated`, pour `ogc-common`, qui n'est pas modifié.
- Hors périmètre : les tests existants, qu'aucune modification ne touche. Les tests de caractérisation ne sont modifiés que sur décision humaine.
- Hors périmètre : la dépendance `joda-time` du `pom.xml` reste déclarée tant qu'`ogc-common` l'utilise.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Le code de `ParamsParser`, `CheckParams` et `TimestampType` ne MUST importer aucune classe `org.joda`. `TimestampTypeMapper` n'en importe que pour la méthode dépréciée `getDateTimeFormatter`.
- **FR-008**: `TimestampTypeMapper` MUST exposer une méthode parallèle à `getDateTimeFormatter`, basée sur `java.time`, et conserver `getDateTimeFormatter` avec sa signature Joda-Time, marquée `@Deprecated`.
- **FR-002**: Les tests de `arlas-tests/src/test/java/io/arlas/server/tests/caracterisation/` MUST rester au vert sans modification.
- **FR-003**: Les règles du tableau « Comportement actuel » classées « contrat » MUST produire les mêmes résultats qu'avant.
- **FR-004**: Tout écart sur une règle « accident » ou « point à trancher » MUST être décidé par un humain et consigné avant d'être introduit.
- **FR-005**: Les modifications MUST respecter la zone de chaque fichier définie dans `docs/zones.md` (principe IV de la constitution).
- **FR-006**: Tout test ajouté MUST se placer dans `arlas-tests` (principe II de la constitution).
- **FR-007**: Le module `ogc-common` MUST rester compilable après le changement, sans y modifier aucun fichier.

### Key Entities

- **Format de date client** : motif transmis dans le paramètre `dateformat`, interprété selon des lettres dont le sens dépend de la bibliothèque.
- **Type d'horodatage** : valeur de `TimestampType` associée à un formateur, reprise telle quelle par les variantes `strict_*`.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Les tests du répertoire de caractérisation passent à 100 % sans Elasticsearch, avec la commande de `AGENTS.md`.
- **SC-002**: Zéro import `org.joda` dans `ParamsParser`, `CheckParams` et `TimestampType`, et dans `TimestampTypeMapper` hors méthode dépréciée `getDateTimeFormatter`.
- **SC-003**: Le build du projet complet, `ogc-common` compris, réussit.
- **SC-004**: Chaque règle « accident » ou « point à trancher » dont le résultat change a une décision humaine consignée.

## Assumptions

- Les trois tests de caractérisation décrivent fidèlement le comportement de la partie touchée ; `TimestampTypeMapper` n'a pas de test dédié dans ce répertoire.
- Les statuts « contrat », « accident » et « point à trancher » sont proposés d'après les commentaires des tests et la constitution, et restent à valider par l'équipe.
- L'interprétation `null` ou vide d'un format reste acceptée tant que personne ne tranche.
