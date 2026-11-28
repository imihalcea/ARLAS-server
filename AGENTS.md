# AGENTS.md

- Tests sans Elasticsearch : `mvn -B test -pl arlas-tests -am -DskipTests=false` (`mvn test` n'en lance aucun).
- Tests d'intégration : `scripts/ci/tests-integration.sh` ; les scripts cités par `README.md` et `CONTRIBUTING.md` n'existent pas.
- Tout nouveau test va dans le module `arlas-tests`.
