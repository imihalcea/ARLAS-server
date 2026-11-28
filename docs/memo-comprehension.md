# Mémo de compréhension : requête GET /explore/{collection}/_search

Commit décrit : d307968a477c6a0a8174cf33628bcf2fc6caccc9
Date : 28 novembre 2026
Question de départ : quel chemin suit une requête `GET /explore/{collection}/_search`, du service REST jusqu'à la requête Elasticsearch construite par `ElasticFluidSearch` ?

Chemins relatifs à la racine du dépôt. Chaque affirmation cite un fichier et une ligne.

## Points d'entrée

- `SearchRESTService` est enregistré auprès de Jersey au démarrage : `arlas-server/src/main/java/io/arlas/server/app/ArlasServer.java:160`.
- Préfixe `/explore` porté par la classe mère : `arlas-rest/src/main/java/io/arlas/server/rest/explore/ExploreRESTServices.java:60`.
- `@Path("{collection}/_search")` et `@GET` : `arlas-rest/src/main/java/io/arlas/server/rest/explore/search/SearchRESTService.java:62-63` ; méthode `search` : même fichier, ligne 78.
- Avant l'appel au service, la méthode résout la collection (ligne 188), contrôle `returned_geometries` par `CheckParams.checkReturnedGeometries` (ligne 193) et construit filtre, page et projection par `ParamsParser` (lignes 196 à 198).
- Appel au service : `exploreService.search(request, collectionReference, …, "GET")`, ligne 212.

## Chaîne d'appel

| Étape | Fichier | Ligne |
|---|---|---|
| `SearchRESTService.search` | `arlas-rest/src/main/java/io/arlas/server/rest/explore/search/SearchRESTService.java` | 78, appel ligne 212 |
| `ExploreService.search`, abstraite | `arlas-core/src/main/java/io/arlas/server/core/services/ExploreService.java` | 433 |
| `ElasticExploreService.search` | `arlas-core/src/main/java/io/arlas/server/core/impl/elastic/services/ElasticExploreService.java` | 137 |
| `ElasticExploreService.getSearchHits` | même fichier | 276 |
| `ExploreService.getSearchRequest` : filtres de la collection et de la requête, partition, pagination, projection | `arlas-core/src/main/java/io/arlas/server/core/services/ExploreService.java` | 399 à 407 |
| `ElasticFluidSearch.exec` : construit le `SearchRequest` | `arlas-core/src/main/java/io/arlas/server/core/impl/elastic/services/ElasticFluidSearch.java` | 98 à 109 |
| `ElasticClient.search` | `arlas-core/src/main/java/io/arlas/server/core/impl/elastic/utils/ElasticClient.java` | 298, appelé depuis `ElasticFluidSearch.java:112` |

## Consommateurs

Appels de `ExploreService.search` dans le code de production :

- `SearchRESTService.java:212` (GET) et `SearchRESTService.java:299` (POST sur le même chemin) ;
- `stac-api/src/main/java/io/arlas/server/stac/api/StacRESTService.java:334`, pour une collection au modèle STAC.

Les clients HTTP de `/explore/{collection}/_search` sont hors du dépôt : voir les questions ouvertes.

## Abstractions existantes

- `ExploreService`, classe abstraite : `arlas-core/src/main/java/io/arlas/server/core/services/ExploreService.java:47`. Une seule sous-classe dans le dépôt, `ElasticExploreService` : `ElasticExploreService.java:63`.
- `FluidSearchService`, classe abstraite : `arlas-core/src/main/java/io/arlas/server/core/services/FluidSearchService.java:34`. Une seule sous-classe, `ElasticFluidSearch` : `ElasticFluidSearch.java:56`, créée par `ElasticExploreService.getFluidSearch` (`ElasticExploreService.java:81-82`).
- L'implémentation Elasticsearch est instanciée par `arlas-server/src/main/java/io/arlas/server/impl/ElasticDatabaseToolsFactory.java:59`.

## Tests et commande pour les lancer

- Tous les tests sont dans le module `arlas-tests` ; ceux de la recherche sont des tests d'intégration : `arlas-tests/src/test/java/io/arlas/server/tests/rest/explore/SearchServiceIT.java:37`, avec `ATOMSearchServiceIT` et `GeoSearchServiceIT` dans le même dossier.
- Les classes `*IT` passent par Failsafe (`arlas-tests/pom.xml:61`) et exigent Elasticsearch.
- `pom.xml:33` fixe `<skipTests>true</skipTests>` et `pom.xml:152` lie `skipITs` à cette propriété : `mvn test` ne lance aucun test.
- Script d'intégration : `scripts/ci/tests-integration.sh`, qui lance Elasticsearch 9.3.3 par défaut (ligne 4, option `--es=X.Y.Z`).
- Écart de documentation : `README.md:63` cite `./scripts/tests-integration.sh` et `CONTRIBUTING.md:44` cite `./scripts/test-integration.sh` ; aucun de ces deux fichiers n'existe.

## Historique utile

- `9151b930` (9 mai 2025, « Chore refactor ES impl ») réécrit `ElasticExploreService.java` et touche `SearchRESTService.java`.
- `3afda3aa` (24 avril 2026, « Chore: update ES to 9.3.4 ») modifie `ElasticFluidSearch.java`, `ElasticClient.java` et `scripts/ci/tests-integration.sh` (Elasticsearch 8.13.3 vers 9.3.3).

## Questions ouvertes

1. Comment lancer les tests qui ne demandent pas Elasticsearch ? `pom.xml:33` les désactive tous par défaut.
2. Quel script lance les tests d'intégration ? Les deux documents qui en parlent citent des fichiers absents ; `scripts/ci/tests-integration.sh` est le seul candidat trouvé.
3. Où écrire un nouveau test ? Aucun module autre qu'`arlas-tests` n'a de `src/test`, sans que la règle soit écrite.
4. Quelle version d'Elasticsearch est prise en charge ? `README.md:24` dit 8.13.3 ou plus, `scripts/ci/tests-integration.sh:4` teste 9.3.3, `pom.xml:52` déclare le client 9.3.9.
5. Quels clients appellent `/explore/{collection}/_search`, et sur quels paramètres ? Le dépôt ne le dit pas.
