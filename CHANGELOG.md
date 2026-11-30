# Changelog

Wijzigingen van het subproduct FCD-policy, per versie. Formaat: [Keep a Changelog](https://keepachangelog.com/nl/1.1.0/), versies: [semantic versioning](https://semver.org/lang/nl/).

## [Unreleased]

### Gewijzigd
- Scherm: de controle heeft een eigen menukeuze **Controle** (met het aantal dat stopt), niet meer onder elk menu. De status bovenaan en de melding bij een wijziging gaan erheen.
- Eigen pipeline op FCD-pipeline 0.8.0, met de vier securitystappen. De omweg voor bash 3.2 bij de end-to-end tests (`grep`) is weg.
- Intent 0.2.0: mvp0 opgeleverd. Het voorstel staat in `doc/changes/archive/2026-11-30-voorstel-mvp0.md`.

## [0.1.0] - 2026-11-29

### Toegevoegd
- Intent (`doc/intent.md`) en de export van het document *Principles en policies FCD* (`doc/principles-en-policies-fcd-export.md`). In de kop van de export staat sim007 in plaats van een naam (besluit sim007 B1).
- Voorstel mvp0, goedgekeurd door sim007 (`doc/changes/voorstel-mvp0.md`), en de werkwijze voor wijzigingen (`doc/changes/README.md`).
- Datamodel en contract van de output: `contracts/fcd.schema.json`, volgens het ERD "Principles, perspectieven en policies".
- De basis `basis/fcd.fcd.yaml`: 11 perspectieven, 29 principles, 37 policies, 5 quality gates, 18 stappen en 9 explains (nog niet goedgekeurd) voor de open punten. Nieuw, niet uit het document: menselijke goedkeuring als policy en gate, met het principle nog open (besluit sim007 B7).
- Backend (Kotlin, Ktor, Maven): lezen, wijzigen (toevoegen, wijzigen, hernoemen, verwijderen), controle op juist en volledig met explains, preview met diff, en atomair opslaan. Contract `contracts/policy-api.openapi.yaml`.
- Frontend (Angular): overzicht zoals het document, bewerken met keuze uit wat bestaat, preview met diff, en vastleggen.
- Unittests (backend en frontend), integratietests van het contract, end-to-end tests (Playwright) voor S1 t/m S6, en `ci/output-check.sh` (S4 met de yq van FCD-pipeline).
- Eigen pipeline van FCD: `fcd/fcd-policy.fcd.yaml`, met vier securitystappen en de drempels van besluit B8 (besluit sim007 B4).
- Libraries: Ktor 3.6.1 (Apache-2.0), Jackson 2.23.0 (Apache-2.0), json-schema-validator 2.0.8 (Apache-2.0), java-diff-utils 4.18 (Apache-2.0), Logback 1.6.7 (EPL-1.0/LGPL-2.1), Angular 22 met TypeScript 6.0 (MIT, Apache-2.0), vitest 5 (MIT), Playwright 1.65.1 (Apache-2.0).
