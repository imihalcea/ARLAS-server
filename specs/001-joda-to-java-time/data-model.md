# Modèle de données

Aucune persistance. Trois éléments sont manipulés.

## Format de date client

- Source : paramètre `dateformat` (chaîne).
- Règles : `null` ou vide accepté ; présence de `||` : `NotAllowedException` ; lettre hors de l'ensemble Joda-Time ou motif mal formé : `InvalidParameterException`.
- Traduction : motif Joda-Time vers `DateTimeFormatter` en UTC, voir [contracts/dateformat-letters.md](contracts/dateformat-letters.md).

## Type d'horodatage (`TimestampType`)

- Énumération : `epoch_millis`, `epoch_second`, variantes ISO, 33 variantes `strict_*`, `UNKNOWN`.
- Champ `dateTimeFormatter` : `java.time.format.DateTimeFormatter` (`null` pour les epoch et `UNKNOWN`).
- Invariant : une variante `strict_X` référence la même instance que `X`.

## Valeur de date

- Entrée : chaîne, éventuellement suivie de `||` et d'une opération de date (`+1d`).
- Sortie : millisecondes depuis l'epoch (UTC) sous forme de chaîne ; l'opération de date est recopiée après `||`.
- Cas particuliers : `now` rendu tel quel ; sans format ou sans conversion, valeur rendue telle quelle.
