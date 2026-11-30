# Zonage

## Définition des zones

Zone verte : code bien testé, périmètre bien défini. L'agent d'IA peut modifier les fichiers en autonomie.

Zone jaune : tests manquants, ou uniquement des tests d'intégration. L'agent peut écrire des tests de caractérisation en autonomie, mais doit demander la permission avant de modifier le code source.

Zone rouge : l'agent peut lire mais ne peut pas modifier du code. Tout accès en écriture est interdit.

## Zone verte

`GeoUtil`, `GeoTypeMapper`, `TimestampTypeMapper`.

Raison : utilitaires de géométrie, de conversion de champs géo et de dates, couverts par des tests unitaires directs sans Elasticsearch (`GeoUtilTest`, `GeoTypeMapperTest`, `TimestampMapperTest`).

## Zone jaune

`ParamsParser`, `CheckParams`, `ElasticFluidSearch`, `FilterToElastic`.

Raison : parsing et validation des paramètres de requête, construction des requêtes Elasticsearch et traduction des filtres OGC, sans test direct et couverts seulement par des `*IT` qui exigent Elasticsearch.

## Zone rouge

Paquet `io.arlas.filter`, `ColumnFilterUtil`.

Raison : authentification, autorisation et restriction d'accès par collection et par champ, sans test direct (le module `arlas-commons` n'a aucun test), couverts seulement par `AuthServiceIT` et `STACServiceHeaderFilterIT` qui exigent Elasticsearch.
