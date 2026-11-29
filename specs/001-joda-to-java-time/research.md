# Research : Joda-Time vers java.time

Les décisions 1 à 4 reposent sur la documentation des deux bibliothèques et restent à confirmer par exécution (`JodaPatternTranslatorTest`) ; elles ne sont pas observées dans ce dépôt.

## 1. Traduire le motif

- **Decision**: `JodaPatternTranslator` convertit le motif Joda-Time en `DateTimeFormatterBuilder` `java.time`.
- **Rationale**: le même motif change de sens selon la bibliothèque. `Y` : année de l'ère (Joda-Time), année de semaine (`java.time`). `x` : année de semaine (Joda-Time), décalage de zone (`java.time`). `w` : semaine ISO (Joda-Time), semaine selon la locale (`java.time`). Le principe I impose le sens Joda-Time.
- **Alternatives**: passer le motif tel quel (casse `formatClientAnneeEnMajuscules` et `formatClientSemaineIso`) ; ajouter un paramètre de version de syntaxe (change le contrat public).

## 2. Correspondance des lettres

Voir [contracts/dateformat-letters.md](contracts/dateformat-letters.md). `Y` devient `YEAR_OF_ERA`, `x` devient `IsoFields.WEEK_BASED_YEAR`, `w` devient `IsoFields.WEEK_OF_WEEK_BASED_YEAR`.

## 3. Rejet des lettres inconnues de Joda-Time

- **Decision**: le traducteur refuse toute lettre hors de l'ensemble Joda-Time et lève `IllegalArgumentException`, que `checkDateFormat` convertit en `InvalidParameterException`.
- **Rationale**: `q` est valide en `java.time` (trimestre) et rejeté par Joda-Time (`lettreInconnueDeJodaRejetee`). Cette règle reste « point à trancher » : le plan reproduit le comportement actuel, un humain décide d'ouvrir de nouveaux motifs.

## 4. Valeurs par défaut de Joda-Time

- **Decision**: les champs absents du motif reçoivent les défauts de Joda-Time (année 1970, mois 1, jour 1, heures à 0 ; lundi pour un motif de semaine sans jour) par `parseDefaulting`, fuseau UTC.
- **Rationale**: `java.time` échoue sur un motif sans jour (`yyyy-MM`) et sur `xxxx-'W'ww` (valeur attendue `1766966400000`, le lundi 2025-12-29). Les années à deux chiffres suivent le pivot Joda-Time (`appendValueReduced`).
- **Alternatives**: `ResolverStyle.LENIENT` (accepte des jours hors limites que Joda-Time rejette).

## 5. Champ public `TimestampType.dateTimeFormatter` : conflit avec le juge

`TimestampTypeStrictCaracterisationTest` accède à `strict.dateTimeFormatter` par `assertSame` et par l'API Joda-Time (`parseDateTime`, `getMillis`, `getYear`). FR-001 interdit l'import Joda-Time dans `TimestampType` et FR-002 interdit de modifier le test : les deux ne tiennent pas ensemble.

- **A (recommandée)** : décision humaine consignée de faire évoluer ce test (principe III). Les assertions deviennent : identité du formateur `java.time`, `2026-1-5` donne `1767571200000`, `26-01-05` donne l'année 26. Les règles sont conservées, seul le type change.
- **B** : garder dans `TimestampType` un second champ Joda-Time à côté du champ `java.time`. Viole FR-001 et SC-002.
- **C** : ne pas migrer `TimestampType`. Retire `TimestampType` du périmètre.

Le plan retient A sous réserve de la décision. Les tâches de `TimestampType` restent bloquées jusque-là, les autres progressent.

## 6. Variantes ISO et `strict_*`

Les formateurs `ISODateTimeFormat` sont permissifs : un chiffre suffit pour le mois et le jour, l'année tient sur un nombre quelconque de chiffres. `ISO_LOCAL_DATE` impose 4, 2 et 2 chiffres. Les formateurs `java.time` se construisent donc par `DateTimeFormatterBuilder` (`appendValue(field, 1, n, SignStyle.NORMAL)`) pour que `strict_date` lise encore `2026-1-5` et `26-01-05` (règles « accident » : tout écart est décidé par un humain, FR-004). Les 33 variantes `strict_*` partagent l'instance de leur variante non stricte.

## 7. Exceptions

`DateTimeFormatter.parse` lève `DateTimeParseException`, qui n'est pas une `IllegalArgumentException`. `ParamsParser.parseDate` l'attrape déjà. `TimestampTypeMapper.getTimestamp` n'attrape que `IllegalArgumentException` : il doit aussi attraper `DateTimeParseException` pour passer au format suivant de la liste `a||b`.

## 8. Formateurs d'epoch

`EpochTimeParser` et `EpochTimePrinter` (Joda-Time) n'ont pas d'équivalent direct. `getJavaTimeFormatter` les remplace par `appendValue(ChronoField.INSTANT_SECONDS)` pour `epoch_second` et une conversion via `Instant.ofEpochMilli` pour `epoch_millis`. `TimestampTypeMapper.parseDate` et `formatDate` n'ont aucun test : des tests sont ajoutés dans `arlas-tests` avant la migration pour figer leur comportement actuel.

## 9. À vérifier avant l'implémentation

- Lancer la commande de `AGENTS.md` pour confirmer la base verte.
- Comparer Joda-Time et `java.time` sur un tableau de motifs et de valeurs (`JodaPatternTranslatorTest`) : `YYYY`, `xxxx`, `yy`, `q`, `Z`, `z`, `SSS`, `a`.
