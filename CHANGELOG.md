# Changelog

Wijzigingen van het subproduct FCD-policy, per versie. Formaat: [Keep a Changelog](https://keepachangelog.com/nl/1.1.0/), versies: [semantic versioning](https://semver.org/lang/nl/).

## [Unreleased]

### Toegevoegd
- `doc/makingOf.md`: hoe FCD-policy gemaakt is met Claude Code (tijden en tokens per werkblok).

### Gewijzigd
- `CLAUDE.md` verwijst naar de gezamenlijke regels in `fcd/CLAUDE.md`.

## [0.3.1] - 2026-12-07

### Security
- Images: minimale Alpine-versies voor CVE-2026-140044 (busybox), CVE-2026-107494 en CVE-2026-124709 (openssl), alle HIGH (zie `SECURITY.md`).

### Gewijzigd
- Scherm: alle kolommen van een tabel zijn even breed; de tabellen per groep in het overzicht staan onder elkaar gelijk. Lange tekst breekt af in de cel.
- Scherm: Bewerken is rustiger: Soort en Welke naast elkaar bovenaan, velden even breed (max. 860px), principles, perspectieven en gates in een raster van kolommen, de knoppen onder een lijn.
- Scherm: het veld "Open punt (leeg als het is ingevuld)" heet nu "Nog open (leeg laten als de policy af is)", bij een principle "… als het principle af is".
- Basis: de 9 explains en de 9 open punten zijn verwijderd (via FCD-policy, op verzoek van sim007). sim007 voert ze opnieuw in.
- Tests: de backendtests gebruiken een vaste testbasis (`policy/backend/src/test/resources/start.fcd.yaml`), niet meer `basis/fcd.fcd.yaml`. Zo kan sim007 de basis vrij vullen.

## [0.3.0] - 2026-11-30

### Toegevoegd
- Soort explain (`doc/changes/archive/2026-11-30-soort-explain.md`): het veld `type` op elke explain, met `not-applicable` (niet van toepassing) of `deviation` (afwijking). Schema 0.3.0. Zonder geldige soort is het een bevinding. Bij "Explain toevoegen" kies je de soort; in het overzicht staat de soort bij de explain en filter je erop. De 9 explains in de basis zijn `deviation`.
- Intent 0.4.0: S3b, een explain is een afwijking of niet van toepassing.
- Wijziging van de intent vastgelegd, nog niet verwerkt: een exemplaar van FCD-policy per showcase (`doc/changes/exemplaar-per-showcase.md`).

### Gewijzigd
- Explain zonder object (`doc/changes/archive/2026-11-30-explain-zonder-object.md`): het veld `subject` is weg uit het schema en de basis. Een explain verwijst alleen naar zijn policy. fcd-pipeline en fcd-dashboard zijn niet gewijzigd.
- Scherm: een explain heeft geen eigen naam meer in beeld. In Bewerken kies je bij een explain alleen de policy (één keuze); daaronder staan alle explains van die policy, met Wijzigen en "Nieuwe explain voor deze policy". De naam maakt FCD-policy zelf (policy en regel). In het overzicht staat een explain bij zijn policy. In Bewerken heet de keuze "Object" nu "Welke policy" (of stap, ...); in Controle heet de kolom "Object" nu "Waar".

## [0.2.0] - 2026-11-30

### Toegevoegd
- Overzicht (S6): de policies per policy, of gegroepeerd **per principle** of **per perspectief**. Een policy met twee principles staat in beide groepen. Een tabel Perspectieven met hun policies.
- Controle: een knop **Goedkeuren** bij een bevinding die al een explain heeft (en bij de explain zelf), met de einddatum erboven. "Explain toevoegen" staat er alleen nog als er geen explain is.
- Controle: `policy-principle` en `policy-perspective`. Een policy zonder principle of zonder perspectief stopt, en gaat door met een explain (besluit sim007 B1).

### Gewijzigd
- De basis is de policy (`doc/changes/archive/2026-11-30-de-basis-is-de-policy.md`, volgens het model op de site, fcd#67 en fcd#68): een policy hoort bij minimaal één principle (`principles`, een lijst) en minimaal één perspectief. Schema 0.2.0: `principle` is vervangen door `principles` (besluit B3). De basis en de testbasis zijn omgezet; elke policy heeft voorlopig het ene principle uit de export, sim007 vult de rest (besluit B4).
- Bewerken: de principles van een policy zijn vakjes, zoals de perspectieven. De volgorde is policies, principles, perspectieven.
- Scherm: de controle heeft een eigen menukeuze **Controle** (met het aantal dat stopt), niet meer onder elk menu. De status bovenaan en de melding bij een wijziging gaan erheen.
- Eigen pipeline op FCD-pipeline 0.8.0, met de vier securitystappen. De omweg voor bash 3.2 bij de end-to-end tests (`grep`) is weg.
- Intent 0.3.0: de basis is de policy (S1, S6, W1). Intent 0.2.0: mvp0 opgeleverd. Het voorstel staat in `doc/changes/archive/2026-11-30-voorstel-mvp0.md`.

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
