# Contrat : lettres du paramètre `dateformat`

Le sens des lettres est celui de Joda-Time (principe I). Table de traduction vers `java.time`, à confirmer par `JodaPatternTranslatorTest`.

| Lettre Joda-Time | Sens | Équivalent `java.time` |
|---|---|---|
| `G` | ère | `ChronoField.ERA` |
| `y` | année (`yy` : pivot 2000) | `ChronoField.YEAR` |
| `Y` | année de l'ère | `ChronoField.YEAR_OF_ERA` |
| `x` | année de semaine ISO | `IsoFields.WEEK_BASED_YEAR` |
| `w` | semaine de l'année de semaine ISO | `IsoFields.WEEK_OF_WEEK_BASED_YEAR` |
| `e`, `E` | jour de semaine (numéro, texte) | `ChronoField.DAY_OF_WEEK` |
| `D` | jour de l'année | `ChronoField.DAY_OF_YEAR` |
| `M`, `d` | mois, jour du mois | `MONTH_OF_YEAR`, `DAY_OF_MONTH` |
| `a` | matin ou après-midi | `AMPM_OF_DAY` |
| `K`, `h`, `k`, `H` | heures | champs `java.time` correspondants |
| `m`, `s`, `S` | minute, seconde, fraction | `MINUTE_OF_HOUR`, `SECOND_OF_MINUTE`, `NANO_OF_SECOND` |
| `Z`, `z` | décalage, nom de zone | `appendOffset`, `appendZoneText` |
| `'...'` | littéral | `appendLiteral` |
| toute autre lettre (`q`, `Q`, `u`, `n`) | invalide | `IllegalArgumentException` |

Cas de référence (tests de caractérisation) : `yyyy-MM-dd` sur `2026-01-05` donne `1767571200000` ; `YYYY-MM-dd` sur `2024-12-30` donne `1735516800000` ; `xxxx-'W'ww` sur `2026-W01` donne `1766966400000`.
