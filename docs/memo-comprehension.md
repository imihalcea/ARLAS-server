# Mémo : `GET /explore/{collection}/_search` jusqu'à ElasticFluidSearch

Commit décrit : `d307968a477c6a0a8174cf33628bcf2fc6caccc9` (branche `demo-01`, `git rev-parse HEAD`).

Chemins relatifs à la racine du dépôt. Les lignes ont été relevées par un agent d'exploration, puis les points clés (@Path, appels à `exploreService.search`, `getSearchRequest`, `new ElasticFluidSearch`, `client.search`, commandes `-Dit.test`) revérifiés par grep.

## 1. Points d'entrée (chaîne ordonnée)

1. `SearchRESTService` est instanciée avec `exploreService` dans `arlas-server/src/main/java/io/arlas/server/app/ArlasServer.java:143,160`. Les filtres `PolicyEnforcer`, `PrettyPrintFilter` et `InsensitiveCaseFilter` sont enregistrés aux lignes 174-195, 264 et 265.
2. `@Path("/explore")` : `arlas-rest/src/main/java/io/arlas/server/rest/explore/ExploreRESTServices.java:60`. `@Path("{collection}/_search")` et `@GET` : `arlas-rest/src/main/java/io/arlas/server/rest/explore/search/SearchRESTService.java:62-63`. Méthode `search(...)` : `SearchRESTService.java:78`.
3. Résolution de la collection : `SearchRESTService.java:188-189`, puis `CollectionReferenceService.getCollectionReference` (`arlas-core/src/main/java/io/arlas/server/core/services/CollectionReferenceService.java:89`), qui passe par le cache (ligne 90) puis le DAO (ligne 92). L'implémentation ES est `ElasticCollectionReferenceService.java:80` (même répertoire `impl/elastic/services/`).
4. Conversion des paramètres en `Search` (`SearchRESTService.java:195-210`) via `ParamsParser.getFilter` (`arlas-core/src/main/java/io/arlas/server/core/utils/ParamsParser.java:289/307`), `getPage` (566), `getProjection` (605), `enrichIncludes` (615), `getPartitionFilter` (265), `ColumnFilterUtil.assertRequestAllowed` (`.../utils/ColumnFilterUtil.java:74/81`) et `getCollectionRelatedColumnFilter` (258). `ExploreService.setValidGeoFilters` est appelée à `SearchRESTService.java:208` (définition `arlas-core/src/main/java/io/arlas/server/core/services/ExploreService.java:78-89`). Le tout est regroupé dans un `MixedRequest` (`SearchRESTService.java:206-210`).
5. Appel du service : `SearchRESTService.java:212`. L'implémentation est `ElasticExploreService.search` (`arlas-core/src/main/java/io/arlas/server/core/impl/elastic/services/ElasticExploreService.java:137`), qui appelle `getSearchHits` (138, défini 276) puis `getSearchRequest` (277).
6. `ExploreService.getSearchRequest` (`ExploreService.java:399-407`) applique dans l'ordre : `getFluidSearch` (400), filtre de la collection (401), filtre de la requête (402), `applyPartitionFilter` (403), `paginate` (404), `applyProjection` (405). `getFluidSearch` crée `new ElasticFluidSearch(...)` (`ElasticExploreService.java:82`).
7. Construction de la requête ES dans `arlas-core/src/main/java/io/arlas/server/core/impl/elastic/services/ElasticFluidSearch.java` :
   - constructeur (70-79) ;
   - `filter` (116-123 et 156-215) ;
   - `partitionFilter` (126-151, `should` + `minimumShouldMatch("1")` à la ligne 152 au dernier relevé) ;
   - `filterQ` (329-333) ;
   - `filterSize` (417-420) ;
   - `searchAfter` (423-426) ;
   - `sort` (430-455) et tri géo (457-468) ;
   - `exec()` (98-113) : requête `bool` + partition à la ligne 108, `client.search(request)` à la ligne 112, qui mène à `ElasticClient.java:298`.
   - `include`/`exclude` et `computeIncludeExclude` : `arlas-core/src/main/java/io/arlas/server/core/services/FluidSearchService.java:103-150`.
8. Câblage : `arlas-server/src/main/java/io/arlas/server/impl/ElasticDatabaseToolsFactory.java:57-60`.

## 2. Consommateurs

- `POST {collection}/_search` appelle le même service (`SearchRESTService.java:217,299`).
- `searchAsRaw` (`ElasticExploreService.java:266-274`) est utilisé par `arlas-rest/src/main/java/io/arlas/server/rest/plugins/eo/TileRESTService.java:252`.
- `getFeatures` (`ElasticExploreService.java:282`) sert `GeoSearchRESTService` (`arlas-rest/src/main/java/io/arlas/server/rest/explore/search/GeoSearchRESTService.java:57`).
- STAC : `stac-api/src/main/java/io/arlas/server/stac/api/StacRESTService.java:334`.
- WFS : `ogc-wfs/src/main/java/io/arlas/server/ogc/wfs/services/ElasticWFSToolService.java:171` convertit en `ElasticFluidSearch` (lignes 192, 223, 245).
- `ogc-common/.../requestfilter/ElasticFilter.java:29` importe `ElasticFluidSearch`.
- `count`, `compute` et `getFeatures` appellent `exec()` (`ElasticExploreService.java:88,100,333`).
- Modules (`pom.xml:20-30`) : `arlas-commons` < `arlas-core` < `arlas-rest`, `arlas-admin`, `ogc-common`, `stac-api` ; `ogc-wfs` et `ogc-csw` dépendent de `ogc-common` ; `arlas-server` agrège ; `arlas-tests` dépend de `arlas-server`.

## 3. Abstractions existantes

- `ExploreService` abstraite (`ExploreService.java:47`), implémentée par `ElasticExploreService` (`ElasticExploreService.java:62`).
- `FluidSearchService` abstraite (`FluidSearchService.java:34`), implémentée par `ElasticFluidSearch` (`ElasticFluidSearch.java:56`). Aucune interface `FluidSearch` séparée.
- `CollectionReferenceService` abstraite (`CollectionReferenceService.java:74-86`).
- `DatabaseToolsFactory` abstraite (`arlas-server/src/main/java/io/arlas/server/app/DatabaseToolsFactory.java:31,38`), implémentée par `ElasticDatabaseToolsFactory` (ligne 45).
- `PolicyEnforcer` chargé par `ServiceLoader` (`arlas-commons/src/main/java/io/arlas/filter/core/PolicyEnforcer.java:41`), choisi par `ArlasServer.java:174`.
- Le module `arlas-opensearch` dépend de `arlas-rest` et `ogc-common` (poms), ce qui en fait une seconde cible de backend ; son code n'a pas été lu.

## 4. Tests et commandes

- Tous les tests sont des intégrations dans `arlas-tests/src/test/java/io/arlas/server/tests/` : `rest/explore/SearchServiceIT.java:37,41`, `ATOMSearchServiceIT.java:46`, `AbstractFilteredTest.java:48`, `GeoSearchServiceIT.java`, `RawServiceIT.java`, `CountServiceIT.java`, `ogc/wfs/WFSServiceIT.java`. Aucun répertoire `src/test` hors `arlas-tests` (vérifié par `find`).
- Prérequis : Docker, `docker-compose-elasticsearch.yml:5` (ES 9.3.3 par défaut), `README.md:20-25`.
- Les scripts cités par la documentation sont absents du dépôt (vérifié par `test -e`) : `./scripts/tests-integration.sh` (`README.md:63`, `.github/workflows/release.yaml:167`) et `./scripts/test-integration.sh` (`CONTRIBUTING.md:44`).
- Le script réel est `scripts/ci/tests-integration.sh`. Il accepte `--es=X.Y.Z` (lignes 22-24), vaut ES 9.3.3 par défaut (ligne 4) et enchaîne les stages REST, REST_WKT_GEOMETRIES, STAC, STAC_FILTER, WFS, CSW, DOC et AUTH (lignes 40-47). Commande : `./scripts/ci/tests-integration.sh [--es=X.Y.Z]`.
- Étape REST de la CI : `scripts/ci/tests-integration-stage.sh --stage=REST` (`.github/workflows/tests.yaml:18`), qui exécute `mvn "-Dit.test=*,!AuthServiceIT,!CollectionTool,!CSWServiceIT,!WFSService*IT,!STACService*IT" verify -DskipTests=false -DfailIfNoTests=false -B` (`scripts/ci/tests-integration-stage.sh:100`).
- Sans Docker, ES et ARLAS déjà lancés : variables et `mvn clean install -DskipTests=false` (`README.md:74-80`).
- Test ciblé (non exécuté, déduit du motif `-Dit.test` de `tests-integration-stage.sh:131`) : `mvn -Dit.test=SearchServiceIT verify -DskipTests=false -DfailIfNoTests=false -pl arlas-tests`, avec un serveur ARLAS et ES actifs.
- `skipTests` vaut `true` par défaut (`pom.xml:33`).

## 5. Historique utile

- `ElasticFluidSearch.java` : `8f469ce3` (2025-05-07, refactor ESFluidSearch), `5667cca5` (2025-05-12), `65abba7e` (2024-05-30, partition filter dans la requête ES), `a1caebe9` (2023-07-04, `like`), `b6e25481` (2022-11-21, ES 8.5.1), `3afda3aa` (2026-04-24, ES 9.3.4).
- `SearchRESTService.java` : `9151b930` (2025-05-09, refactor ES impl), `65abba7e`, `2e003c85` (2023-01-05, organisation), `f27b1e05` (2022-03-25, `righthand`), `541e6e77` (2022-02-22, multi-collection partition-filter).
- `ElasticExploreService.java` : `3b2daffe` (2025-10-09, `_geosearch` avec `before`), `cd027116` (2024-02-23, search after via source), `2ea4b84c` (2023-06-22, page précédente par inversion).
- `ExploreService.java` : `cf57e316` (2025-02-26), `65abba7e`.
- HEAD `d307968a` (29.0.1-SNAPSHOT) suit la release 29.0.4 `e0e68749`.

## 6. Questions ouvertes

- Version d'ES déployée : le README annonce >= 8.13.3 (`README.md:20-25`), le compose prend 9.3.3 (`docker-compose-elasticsearch.yml:5`), un commit cite 9.3.4 (`3afda3aa`).
- Valeur de `arlasElasticMaxPrecisionThreshold` et configuration de `ElasticClient` : fichiers YAML et variables d'environnement non lus.
- `ColumnFilter` : dans `getSearchRequest` (`ExploreService.java:399-407`) il n'est passé qu'à `applyProjection` (239-254, non relu). Son absence comme filtre ES est à confirmer comme voulue.
- JSON ES réellement émis : aucun test lancé, aucune capture de requête.
- Règles exactes de `CheckParams.checkFilter` et `checkPageAfter` : non lues.
- README.md:63, CONTRIBUTING.md:44 et `release.yaml:167` pointent vers des scripts inexistants : la documentation est à corriger, ou des scripts ont été déplacés sous `scripts/ci/` sans mise à jour des références (historique git non consulté).
- `scripts/tests-integration-elasticsearch.sh` (non référencé ailleurs, d'après grep) itère sur ES 7.2.1 à 7.17.6 d'après l'agent, ce qui contredit le README ; usage actuel inconnu.
- Rôle de `arlas-opensearch` vis-à-vis de ce chemin : non examiné.
- Clients externes (UI, SDK) et trafic réel : hors dépôt.
- Configuration d'authentification derrière `PolicyEnforcer` : non lue.
- Quelques lignes (`getSearchRequest` dans `getFeatures`, import unique dans `ElasticFilter`) restent à confirmer ; elles proviennent d'un grep de l'agent.
