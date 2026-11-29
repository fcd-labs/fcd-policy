> Export (momentopname 29-11-2026, 21:56) van het Claude Docs-document *Principles en policies FCD*. De bron is het document zelf; deze kopie niet wijzigen. Alleen de naam in de kop is vervangen door sim007 (besluit sim007, 29 november 2026).

# Principles en policies FCD

2026-11-28 · sim007

**Perspectieven.** Een eigenschap van de policy: een policy hoort bij één of meer perspectieven. De lijst groeit mee: voeg een rij toe en gebruik het perspectief bij de policies.

| Perspectief | Toelichting |
|---|---|
| Domein |  |
| Team |  |
| Agile/DevOps | Kan bij elke policy horen |
| Continuous Delivery |  |
| Testen |  |
| Kwaliteit |  |
| Architectuur |  |
| Security |  |
| Operations |  |
| AI | Kan bij elke policy horen |
| Leeg vak | Welk perspectief mist bij jou? |

**Principles:** Eén uitspraak met wat en waarom, Een principle heeft geen perspectieven en geen explain: die staan bij de policy.

| Principle |
|---|
| Geautomatiseerd testen, behalve exploratory ✓ |
| Handmatige test ✓ |
| Test-driven development (TDD) |
| Shift left |
| Test once, run many |
| Shift right |
| Contract first ✓ |
| Datamodel first ✓ |
| Opbouw in lagen ? |
| Het subproduct is de eenheid van deployment |
| Het subproduct heeft een eigen versie |
| Stubs zijn losse containers |
| CI/CD, the only way to production |
| Build once, deploy many |
| Containerization |
| Kubernetes ✓ |
| Omgevingen: OTAP |
| GitOps |
| Automate everything |
| Single source of truth |
| Everything as code |
| Declarative |
| Secure by default ✓ |
| Secure supply chain ✓ |
| Een mens keurt afwijkingen goed ✓ |
| Wat niet beschreven is, is buiten scope |
| Taal: bestanden Nederlands, code Engels |
| ? (statische controle, naam open) |

**Policies****:**** **De concrete invulling van één principle. Principle en perspectieven zijn eigenschappen van de policy: de perspectieven hieronder zijn als start overgenomen van het oude kader, pas ze per policy aan. Comply or explain doe je alleen hier; niet van toepassing is ook een explain.

| Policy | Principle | Perspectieven | Gate | Afwijking |
|---|---|---|---|---|
| Unittesten ✓ | Geautomatiseerd testen | Testen | Codegate |  |
| Integratietesten ✓ | Geautomatiseerd testen | Testen | Bouwgate |  |
| End-to-end testen, keuze Playwright ✓ | Geautomatiseerd testen | Testen | Uitrolgate | EXP-006 |
| Exploratory testen, door een mens ✓ | Handmatige test | Testen | geen |  |
| ? | Test-driven development (TDD) | Testen |  | ? |
| Vóór de merge lokaal testen met hetzelfde script | Shift left | Testen | geen |  |
| ? | Test once, run many | Testen |  | ? explain: één omgeving |
| Key result meten in gebruik: bestelling aan bij keuken, bar en kassa | Shift right | Testen | geen |  |
| Contract, keuze OpenAPI ✓ | Contract first | Architectuur, Testen | Codegate |  |
| Contracttest provider ✓ | Contract first | Architectuur, Testen | Codegate |  |
| Contracttest consumer ✓ | Contract first | Architectuur, Testen | Codegate | backlog |
| Database, keuze PostgreSQL ✓ | Datamodel first | Architectuur | geen | EXP-003, demo-database |
| Micro-frontend (Angular), UX-API (Kotlin), backend (Kotlin), datastore | Opbouw in lagen | Architectuur | geen | demo-structure |
| Hele subproduct met docker-compose | Het subproduct is de eenheid van deployment | Architectuur, Continuous Delivery | Uitrolgate |  |
| Semantic versioning op één plek | Het subproduct heeft een eigen versie | Continuous Delivery | Codegate |  |
| Stubs keuken, bar en kassa | Stubs zijn losse containers | Architectuur | geen |  |
| Eén bash-script | CI/CD, the only way to production | Continuous Delivery | geen |  |
| GitHub Actions roept hetzelfde script aan | CI/CD, the only way to production | Continuous Delivery | geen | EXP-008 |
| Hetzelfde image van bouwen tot uitrol | Build once, deploy many | Continuous Delivery | Uitrolgate |  |
| Container-images | Containerization | Continuous Delivery | Bouwgate |  |
| Draaien op Kubernetes ✓ | Kubernetes | Continuous Delivery |  | explain: docker-compose ✓ |
| Omgevingen O, T, A en P | Omgevingen: OTAP | Continuous Delivery |  | explain: één omgeving |
| Lokale git-server; de pipeline rolt uit | GitOps | Continuous Delivery | geen | EXP-007 |
| Bouwen, testen, uitrollen en releasen gaan automatisch | Automate everything | Agile/DevOps | Bouwgate | EXP-004 |
| ? | Single source of truth | Agile/DevOps |  |  |
| ? | Everything as code | Agile/DevOps |  |  |
| Het declaratieve bestand | Declarative | Agile/DevOps | geen |  |
| Geen geheimen | Secure by default | Security | Securitygate |  |
| Geen onveilige configuratie | Secure by default | Security | Securitygate |  |
| Geen kritieke of hoge kwetsbaarheden | Secure supply chain | Security | Securitygate | EXP-005 |
| Libraries vers: hoogstens één major achter | Secure supply chain | Security | Securitygate | EXP-001, EXP-002 |
| Toegestane licenties, met SBOM ✓ | Secure supply chain | Security, Kwaliteit | Securitygate | EXP-005 |
| De product owner keurt afwijkingen goed ✓ | Een mens keurt afwijkingen goed | Team, Kwaliteit | Goedkeuring |  |
| ? | Wat niet beschreven is, is buiten scope | Kwaliteit ? |  |  |
| ? | Taal: bestanden Nederlands, code Engels | Kwaliteit ? |  |  |
| Statische controle: lint schoon | ? (statische controle, naam open) | Kwaliteit | Codegate |  |

**Quality gates (FCD-demo).** Een gate is een moment in de pipeline. Hij toetst de policies die hem in de tabel hierboven noemen. Een policy kan bij meer gates horen: zet ze met komma's in de cel. De drempels horen bij de policies.

| Volgorde | Pipeline | Quality gate | Toetst |
|---|---|---|---|
| 1 | start | Goedkeuring | De product owner keurt goed |
| 2 |  | Codegate | Unittesten, contract, contracttest provider, contracttest consumer (backlog), versie, statische controle |
| 3 | bouwen |  |  |
| 4 |  | Bouwgate | Integratietesten, container-images, automate everything |
| 5 |  | Securitygate | Kwetsbaarheden, geheimen, configuratie, versheid, licenties |
| 6 | deployen |  |  |
| 7 |  | Uitrolgate | End-to-end testen, hele subproduct, build once deploy many |
| 8 |  | Goedkeuring | De product owner keurt goed |
| 9 | releasen |  |  |

**Stappen****:**** **Een stap zegt hoe het gebeurt. Een stap toetst nul of één policy: bouwen heeft er geen, unittests toetst Unittesten. Daarom is security en versheid gesplitst in vier stappen. Een policy kan ook zonder stap bestaan, zoals Database: PostgreSQL.

| Stap | Niveau | Toetst policy | Gate | Ingekort (✂) |
|---|---|---|---|---|
| Statische controle | container | Statische controle: lint schoon | Codegate |  |
| Unittests | container | Unittesten | Codegate |  |
| Contracttest | container | Contracttest provider | Codegate |  |
| Bouwen | container | geen | Bouwgate | EXP-004 |
| Integratietests | subproduct | Integratietesten | Bouwgate |  |
| Kwetsbaarheden | subproduct | Geen kritieke of hoge kwetsbaarheden | Securitygate | EXP-005 ? |
| Geheimen | subproduct | Geen geheimen | Securitygate | ? |
| Configuratie | subproduct | Geen onveilige configuratie | Securitygate | ? |
| Versheid | subproduct | Libraries vers: hoogstens één major achter | Securitygate | ? |
| SBOM en licenties | subproduct | Toegestane licenties, met SBOM | Securitygate | EXP-005 |
| Deployen | subproduct | geen | Uitrolgate |  |
| End-to-end tests | subproduct | End-to-end testen | Uitrolgate | EXP-006 |
| Releasen | subproduct | geen | Goedkeuring (ervoor) | EXP-007 |
| ESLint | container | backlog |  |  |
| Testdekking | container | backlog |  |  |
| Consumer-contracttest | container | Contracttest consumer (backlog) | Codegate |  |
| DAST | subproduct | backlog |  |  |
| Performancetests | subproduct | backlog |  |  |

**Wat vervalt.**

**De vier kaders per quality gate** (Codegate, Bouwgate, Securitygate, Uitrolgate). Een gate toetst voortaan policies; de drempels gaan naar die policies.

**De losse kaders** Unittests, Integratietests, End-to-end tests, Docker-compose, Bash-script en GitHub Actions. Dat zijn policies of afwijkingen geworden.

Perspectieven bij het principle: ze zijn een eigenschap van de policy (29 november).

Explain op een principle: wie een principle niet volgt, heeft een policy met een explain, zoals Kubernetes en OTAP (29 november).

Explain toegestaan (ja of nee): uitleg mag altijd; een policy heeft voorlopig één grens met comply or explain (29 november).

Contracttest onder Geautomatiseerd testen: de drie contractpolicies staan onder Contract first; via het perspectief Testen zie je ze ook bij testen (29 november).
