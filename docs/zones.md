# Zonage de l'agent de code

Zonage dicté par un humain le 28 novembre 2026, à partir du relevé des tests et des domaines. Une zone passe du jaune au vert sur preuves : tests de caractérisation posés, premiers changements de l'agent de code relus par le propriétaire du module.

## Zone verte : boucle autonome

- `arlas-core/src/main/java/io/arlas/server/core/utils/GeoUtil.java`
- `arlas-core/src/main/java/io/arlas/server/core/impl/elastic/utils/GeoTypeMapper.java`
- `arlas-core/src/main/java/io/arlas/server/core/utils/TimestampTypeMapper.java`

Raison : couvertes par `GeoUtilTest`, `GeoTypeMapperTest` et `TimestampMapperTest`, qui tournent sans Elasticsearch.

## Zone jaune : modifier après des tests de caractérisation

- `arlas-core/src/main/java/io/arlas/server/core/utils/ParamsParser.java`
- `arlas-core/src/main/java/io/arlas/server/core/utils/CheckParams.java`
- `arlas-core/src/main/java/io/arlas/server/core/impl/elastic/services/ElasticFluidSearch.java`
- `ogc-common/src/main/java/io/arlas/server/ogc/common/requestfilter/FilterToElastic.java`

Raison : exercées seulement par des tests d'intégration (`*IT.java`), qui exigent Elasticsearch.

## Zone rouge : binôme avec un humain, sinon aucune modification

- `arlas-commons/src/main/java/io/arlas/filter/` (paquet entier)
- `arlas-core/src/main/java/io/arlas/server/core/utils/ColumnFilterUtil.java`

Raison : contrôle d'accès (`KeycloakPolicyEnforcer`, `Auth0PolicyEnforcer`, `HTTPPolicyEnforcer`) et filtrage des colonnes visibles (`assertRequestAllowed`).
