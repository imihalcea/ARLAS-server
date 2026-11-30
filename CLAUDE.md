# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

ARLAS-server est une API REST Dropwizard (JDK 17, Maven 3) qui expose des collections Elasticsearch (recherche, agrégations, collections, OGC CSW/WFS, STAC). Branche principale : `develop`.

## Commandes

- Build : `mvn clean package` (jar exécutable : `arlas-server/target/arlas-server-x.x.jar`).
- Lancer : `java -jar arlas-server/target/arlas-server-x.x.jar server conf/configuration.yaml` ; Swagger sur `http://localhost:9999/arlas/swagger`.
- Docker : `docker build --tag=gisaia/arlas-server:latest .`

### Tests

`pom.xml` fixe `<skipTests>true</skipTests>` et Failsafe lie `skipITs` à cette propriété : `mvn test` et `mvn verify` n'exécutent rien par défaut. Passer `-DskipTests=false` pour les activer.

Tous les tests vivent dans le module `arlas-tests` (`arlas-tests/src/test/java/io/arlas/server/tests/...`), ce sont des tests d'intégration `*IT` (Failsafe) qui exigent Elasticsearch. Tout nouveau test se place dans `arlas-tests`, jamais dans un autre module.

- Suite complète avec conteneurs Docker : `./scripts/ci/tests-integration.sh [--es=X.Y.Z]` (Elasticsearch 9.3.3 par défaut). Elle enchaîne `scripts/ci/tests-integration-stage.sh --stage=<REST|REST_WKT_GEOMETRIES|STAC|STAC_FILTER|WFS|CSW|DOC|AUTH>`.
- Contre un Elasticsearch et un ARLAS déjà lancés : `export ARLAS_HOST=localhost ARLAS_PORT=9999 ARLAS_PREFIX=/arlas/ ARLAS_ELASTIC_NODES=localhost:9200` puis `mvn clean install -DskipTests=false`.
- Un seul test : `mvn verify -DskipTests=false -pl arlas-tests -Dit.test=SearchServiceIT` (même environnement ; les dépendances des autres modules doivent être installées).

Les chemins `./scripts/tests-integration.sh` (README) et `./scripts/test-integration.sh` (CONTRIBUTING) n'existent pas ; le script valide est dans `scripts/ci/`.

## Architecture

Modules Maven (voir `pom.xml`) : `arlas-commons`, `arlas-core`, `arlas-admin`, `arlas-rest`, `arlas-opensearch`, `ogc-common`, `ogc-csw`, `ogc-wfs`, `stac-api`, `arlas-server` (assemblage), `arlas-tests`.

- `arlas-rest` : services JAX-RS (`io.arlas.server.rest.*`). L'API explore est sous `/explore` (`ExploreRESTServices`) ; chaque service (ex. `SearchRESTService`) valide les paramètres (`CheckParams`, `ParamsParser`) puis délègue à `ExploreService`.
- `arlas-core` : logique métier. Les abstractions `ExploreService` et `FluidSearchService` (`core/services`) ont chacune une seule implémentation, Elasticsearch, dans `core/impl/elastic` (`ElasticExploreService`, `ElasticFluidSearch`, `ElasticClient`). La construction de la requête Elasticsearch (filtres, partition, pagination, projection) est répartie entre `ExploreService.getSearchRequest` et `ElasticFluidSearch`.
- `arlas-server` : classe `app/ArlasServer` (enregistrement des ressources Jersey, bootstrap Dropwizard) et `impl/ElasticDatabaseToolsFactory` (instanciation de l'implémentation Elasticsearch).
- `stac-api`, `ogc-*` : API STAC et OGC qui réutilisent `ExploreService`.

`docs/memo-comprehension.md` détaille le parcours complet d'une requête `GET /explore/{collection}/_search` avec fichiers et lignes.

## Notes

- Versions Elasticsearch : version de référence 9.3.x. README annonce >= 8.13.3, la CI teste 9.3.3, le client déclaré dans `pom.xml` est 9.3.x.
- Formatage : règles par défaut d'IntelliJ.
- Les corrections et fonctionnalités passent par une issue GitHub (voir `CONTRIBUTING.md`).
