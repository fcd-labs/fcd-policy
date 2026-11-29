# Voorstel mvp0: FCD-policy

versie 0.1.0 · mijlpaal mvp0 · status opgeleverd (30 november 2026), verwerkt in `doc/intent.md` 0.2.0 · goedgekeurd door sim007 op 29 november 2026

Bron: `doc/intent.md` (W1 t/m W4, S1 t/m S6) en `doc/principles-en-policies-fcd-export.md`. Het datamodel volgt het ERD "Principles, perspectieven en policies" op de site (`fcd`, main `d0f6d67`, #65). De startinhoud staat volledig in [basis/fcd.fcd.yaml](../../../basis/fcd.fcd.yaml), de eigen pipeline in [fcd/fcd-policy.fcd.yaml](../../../fcd/fcd-policy.fcd.yaml).

Na akkoord: bouwen, daarna de repository `fcd-labs/fcd-policy` op GitHub aanmaken en pushen. Er is nog niets aangemaakt of gepusht; alleen de lokale map `fcd-policy/` met `doc/` bestaat.

---

## 0. Besluiten

Besloten door sim007 (29 november 2026):

| # | Besluit | Verwerkt |
|---|---|---|
| B1 | Echte naam in de kop van de export: sim007 | `doc/principles-en-policies-fcd-export.md`: naam vervangen, met een regel in de kop dat alleen dat is aangepast |
| B2 | ✓ betekent "bevestigd"; niet overnemen | Geen veld `confirmed` |
| B3 | Subproduct, zoals de site | Overal subproduct |
| B4 | FCD heeft zijn eigen pipeline, los van FCD-demo | De basis staat apart in `basis/fcd.fcd.yaml`. De eigen pipeline van fcd-policy staat in `fcd/fcd-policy.fcd.yaml` (hoofdstuk 8). Geen `--showcase ../fcd-demo` |
| B5 | Titel letterlijk, keuze daarnaast als `decisions` | Zo in de startinhoud |
| B7 | Menselijke goedkeuring wordt een policy en een gate; het principle blijft open | Nieuwe policy "De product owner keurt goed bij de start en vóór het releasen" in gate Goedkeuring, met principle "?" en een explain zonder goedkeurder (hoofdstuk 3) |

Nog te besluiten:

| # | Vraag | Voorstel |
|---|---|---|
| B6 | De eigen pipeline heeft vier securitystappen (Kwetsbaarheden, Geheimen, Configuratie, Versheid). FCD-pipeline voert een stap uit met een functie die zo heet als de stap (`step_<naam>`); nu bestaat alleen `step_security_freshness`, die de vier samen doet. Met alleen configuratie loopt de run dus vast op `vulnerabilities`. | Een eigen wijziging in fcd-pipeline: vier stappen `vulnerabilities`, `secrets`, `configuration`, `freshness`, uit de bestaande code gesplitst. `security-freshness` blijft werken voor wie hem nog gebruikt. Eerst een voorstel in fcd-pipeline, apart van fcd-policy; fcd-policy wacht daarop vóór de eerste groene run. |
| B8 | Drempels, licentielijst, poorten en de manier van goedkeuren van de eigen pipeline staan niet in het document. | Zoals in [fcd/fcd-policy.fcd.yaml](../../../fcd/fcd-policy.fcd.yaml): alles 0 fouten, kwetsbaarheden en configuratie CRITICAL/HIGH, hoogstens één major achter (uit de policy), Goedkeuring via merge op main met een hogere versie, door sim007. |

---

## 1. Datamodel en schema van de basis

De basis is `basis/fcd.fcd.yaml`: meerdere YAML-documenten, elk `apiVersion: fcd/v0`, `kind`, `metadata` (`name`, `title`) en `spec`, zoals de bestaande declaratieve bestanden. `metadata.name` is code: Engels, kebab-case, uniek per kind. Titels en teksten Nederlands.

Het schema is `contracts/fcd.schema.json` (JSON Schema 2020-12). Datamodel first: eerst het schema, dan de code. Het is ook het contract van de output naar FCD-pipeline en FCD-dashboard (op de site: het schema is onderdeel van het contract).

| Kind | Velden in `spec` | Uit het ERD |
|---|---|---|
| `Perspective` | `description`?, `placeholder`? (het lege vak) | PERSPECTIEF |
| `Principle` | `statement` (verplicht), `partOf`? (lijst van principles), `open`? | PRINCIPLE, "is onderdeel van" |
| `Policy` | `principle` (precies één), `perspectives` (één of meer), `decisions`? (lijst), `environment`?, `subProduct`?, `wayOfWorking`?, `thresholds`?, `open`? | POLICY "vult in", "hoort bij", "bevat" (KEUZE), "geldt op/voor" |
| `QualityGate` | `policies` (één of meer), `beforeSteps`?, `approver`? (de rol), `afterSteps` (afgeleid) | QUALITY_GATE "toetst" |
| `Step` | `policy`? (nul of één), `gate`?, `level` (`container` of `subProduct`), `status`? (`backlog`), `after`? | STAP "toetst" |
| `Pipeline` | `steps` (volgorde), `backlog` | niet in het ERD (zie PR hieronder) |
| `Explanation` | `policy` (verplicht), `rule`, `subject`?, `reason`, `approver`, `approved`, `until` | AFWIJKING "legt uit" |

Keuzes:
- **Principle en perspectief zijn eigenschappen van de policy.** Een principle heeft geen perspectieven en geen explain; het veld `explainAllowed` uit de oude bestanden vervalt (document, "Wat vervalt").
- **Keuze (`Decision`)** staat in de policy als lijst (`decisions`), geen eigen kind: de keuze bestaat alleen binnen de policy (ERD: `POLICY ||--o{ KEUZE "bevat"`).
- **De relatie gate–policy staat één keer: bij de gate** (`QualityGate.spec.policies`, zoals in het ERD en de objectentabel). Het scherm toont en bewerkt hem ook bij de policy (kolom Gate, zoals in het document), maar schrijft hem naar de gate.
- **`afterSteps` is afgeleid**: FCD-policy rekent hem uit bij het opslaan (de stappen met `gate: <naam>`, in de volgorde van de Pipeline, zonder backlog). Niet bewerkbaar. Dat houdt één bron en laat FCD-pipeline en FCD-dashboard lezen wat ze nu lezen.
- **Drempels** horen bij de policy (document). Het schema heeft `Policy.spec.thresholds`; het document geeft geen waarden, dus de startinhoud heeft ze niet.
- **Open punten** krijgen het veld `open: "<wat er open is>"` op het object.
- **Omgeving, subproduct en way of working** bij de policy: optioneel in het schema, leeg in de startinhoud (het document noemt ze niet). `Environment` als eigen kind komt pas als een policy er een gebruikt.

### Verschillen ERD en document, en een pull request op fcd

| Verschil | Voorstel |
|---|---|
| Het document zet een gate bij elke stap (kolom Gate); FCD-pipeline leest `Step.spec.gate`. Het ERD heeft geen relatie stap–gate. | PR: `STAP }o--o| QUALITY_GATE : "hoort bij"` |
| Goedkeuring staat vóór een stap (volgorde 1 en 8, "Goedkeuring (ervoor)"); FCD-pipeline leest `beforeSteps`. | PR: `QUALITY_GATE }o--o{ STAP : "staat vóór"` |
| Het document heeft een volgorde (stappen en gates); het ERD niet. Pipeline staat in de objectentabel als "opgenomen". | PR: `PIPELINE ||--|{ STAP : "bevat, in volgorde"` |
| ERD: principle "is onderdeel van" principle, policy "geldt op/voor" omgeving, subproduct, way of working. Het document vult die niet in. | Geen PR: optioneel in het schema, leeg in de basis. |

De pull request op fcd wijzigt alleen het Mermaid-diagram "Principles, perspectieven en policies" in `src/content/docs/model.md`, met deze uitleg. Ik maak hem pas na jouw akkoord; jij merget.

## 2. Eén bestand

Eén bestand: `basis/fcd.fcd.yaml`, zoals de intent het noemt (`fcd.fcd.yaml`). Niet in `fcd/`: daar staat de eigen pipeline van fcd-policy, en FCD-pipeline leest alle bestanden in `fcd/` samen (B4).
- **Preview en diff**: één wijziging is één diff in één bestand (S6).
- **Verwijzingen** (policy → principle, gate → policy, stap → policy) staan in één bestand en worden in één keer gecontroleerd.
- **Klein**: ruim honderd documenten.
- **FCD-pipeline en FCD-dashboard** lezen de bestanden van een map samen; één bestand of meer maakt voor hen niets uit. Splitsen kan later zonder hun code te wijzigen.

FCD-policy schrijft het hele bestand, in een vaste volgorde: Perspective, Principle, Policy, QualityGate, Pipeline, Step, Explanation; binnen een kind in de volgorde van het document (stappen in pipelinevolgorde). Daardoor blijft een diff klein. Opmerkingen (`#`) gaan bij het schrijven verloren, behalve een vaste kop; uitleg staat daarom in velden (`description`, `reason`, `open`). Wie het bestand met de hand wijzigt, krijgt bij het openen de controle te zien.

## 3. De startinhoud

Volledig in [basis/fcd.fcd.yaml](../../../basis/fcd.fcd.yaml). Aantallen: 11 perspectieven, 29 principles, 37 policies, 5 quality gates, 18 stappen (13 in de pipeline, 5 backlog), 9 explains voor open punten. Elk principle heeft een policy; alle verwijzingen bestaan (gecontroleerd).

Overgenomen zoals het document zegt: de perspectieven (met AI, Operations en het lege vak als `placeholder`), de principles, de policies met principle, perspectieven en gate(s), de gates (Goedkeuring één keer, vóór de eerste stap en vóór Releasen), de stappen met niveau, policy en gate. De vier securitystappen staan apart (Kwetsbaarheden, Geheimen, Configuratie, Versheid).

Nieuw, niet uit het document (B7): principle `open-human-approval` ("?") en policy `product-owner-approves-start-release`, "De product owner keurt goed bij de start en vóór het releasen", perspectieven Team en Continuous Delivery (voorstel). Gate Goedkeuring toetst deze policy en "De product owner keurt afwijkingen goed", staat vóór de eerste stap en vóór Releasen, en heeft `approver: product owner` (de rol). Wie het is en hoe (knop of merge) staat in de way of working, zoals in de eigen pipeline.

Niet overgenomen: de kolommen Afwijking en Ingekort, dus ook "explain: docker-compose", "explain: één omgeving" en "backlog" bij Contracttest consumer.

Open punten (`open:`), elk met een explain **zonder goedkeurder**: de controle stopt tot sim007 het punt invult of de explain goedkeurt.

| Open punt | Object |
|---|---|
| Opbouw in lagen ? | Principle `layered-structure` (explain via policy `layers`) |
| ? (statische controle, naam open) | Principle `open-static-check` (explain via policy `static-check-lint`) |
| Policy ? bij TDD, Test once run many, Single source of truth, Everything as code | Policies `*-open`, titel "?" |
| Policy ? en perspectief "Kwaliteit ?" bij Buiten scope en Taal | Policies `out-of-scope-open`, `language-open` |
| Principle van de menselijke goedkeuring (B7) | Principle `open-human-approval` (explain via policy `product-owner-approves-start-release`) |

Wat opvalt (geen open punt, wel ter controle):
- Lege gate-cel bij "Draaien op Kubernetes" en "Omgevingen O, T, A en P": gelezen als "geen gate".
- De backlogstappen hebben in het document geen plek (`after`). Dat veld blijft leeg.
- Perspectieven Domein, Operations, AI en het lege vak hebben nog geen policy: een melding, geen stop.
- "Key result meten in gebruik: bestelling aan bij keuken, bar en kassa" en "Stubs keuken, bar en kassa" gaan over ShowKitchen, niet over de basis. Overgenomen omdat het document leidend is.

## 4. Juist en volledig (W2, S3)

De controle draait bij openen, bij elke preview en vóór elk opslaan. Elke bevinding heeft een regel (`rule`), een object (`subject`, zoals `Policy/tdd-open`) en zo mogelijk de policy waar hij bij hoort.

**Juist**
| Regel | Controle | Explain mogelijk |
|---|---|---|
| `yaml` | Het bestand is te lezen; elk document heeft `apiVersion: fcd/v0` en een bekend kind | nee: dan is er geen output |
| `schema` | Voldoet aan `contracts/fcd.schema.json` (verplichte velden, typen, één principle, nul of één policy per stap) | nee |
| `unique-name` | `metadata.name` uniek per kind | nee |
| `reference` | Elke verwijzing bestaat (principle, perspectieven, policies, stap, gate, `partOf` zonder kring) | ja, als hij bij een policy hoort |
| `step-gate` | De gate van een stap toetst ook de policy van die stap (Unittests → Unittesten → Codegate) | ja, via de policy van de stap |
| `pipeline-order` | Elke stap staat precies één keer in `steps` of `backlog`; `beforeSteps` en `after` wijzen naar stappen | nee |
| `explanation` | Een explain heeft een policy, reden, goedkeurder (een mens), datum en einddatum, en is niet verlopen | nee |

**Volledig**
| Regel | Controle | Explain mogelijk |
|---|---|---|
| `principle-policy` | Elk principle heeft minstens één policy | nee: maak een policy met een explain (site, regel 4) |
| `open` | Geen open punt (`open:`) | ja |
| `gate-policy` | Elke gate toetst minstens één policy en heeft stappen of `beforeSteps` | nee |
| `perspective-unused` | Een perspectief zonder policy | melding, stopt niet |

**Gedrag**
- Zonder explain: FCD-policy stopt. Opslaan kan niet (S3a); het scherm toont de bevindingen.
- Met een explain: FCD-policy gaat door (S3b). Een explain past op een bevinding als `policy` en `rule` gelijk zijn (en `subject`, als die is ingevuld), en hij goedgekeurd en niet verlopen is.
- Een explain hoort alleen bij een policy (ERD, site). Een bevinding die niet bij een policy hoort, kan niet met een explain door.

**Zo ziet een explain eruit**, met dezelfde veldnamen als FCD-pipeline nu leest (`rule`, `subject`, `reason`, `approver`, `until`):

```yaml
apiVersion: fcd/v0
kind: Explanation
metadata: {name: open-tdd}
spec:
  policy: tdd-open
  rule: open
  subject: Policy/tdd-open
  reason: "Open punt uit het document: invulling van de policy open."
  approver: sim007
  approved: 2026-11-29
  until: 2026-12-31
```

**Meegaan in de output**: de explain staat in `basis/fcd.fcd.yaml`, naast het object waar hij over gaat. Wie de output leest (FCD-pipeline, FCD-dashboard, later de plaat) ziet zo waar het stuk loopt. Goedkeuren is een handeling van sim007 in het scherm: die vult `approver: sim007` en `approved` met de datum.

## 5. Output (I2, I3, I4)

De basis is de output: FCD-pipeline en FCD-dashboard kunnen hem lezen zoals ze nu `fcd-‹naam›/fcd/*.fcd.yaml` lezen.

| Wie | Leest nu | Sluit aan |
|---|---|---|
| FCD-pipeline (`showcase_load`, yq) | `Pipeline.spec.steps` en `backlog`; `Step.spec` (gate, level, …); `QualityGate.spec.afterSteps`, `beforeSteps`, `thresholds`, `approval`, `approver`; `Explanation.spec` (gate, rule, subject(s), approver, until) | Zelfde kinds en veldnamen; `afterSteps` uitgerekend; explains met `rule`, `subject`, `approver`, `until` |
| FCD-dashboard (`ShowcaseConfig`, map `FCD_CONFIG_DIR`) | Pipeline (steps, backlog, trigger, demo), Step (gate, level, testType, shortened, after), QualityGate (afterSteps, beforeSteps, approval, approver), Explanation (rule, reason, until), SubProduct, Container, Dashboard | Zelfde kinds en veldnamen; wat de way of working invult, ontbreekt |
| Plaat (later, N1) | — | Alle objecten en relaties staan erin, ook perspectieven en principles |

Wat bewust **niet** in de basis staat, omdat het bij een way of working of een product hoort: `Factory`, `Pipeline.spec.uses/trigger/demo/release`, waarden van drempels, `approval` (hoe er goedgekeurd wordt) en de naam van de goedkeurder, `Environment` met poorten, `SubProduct`, `Container`, `Contract`, `Dashboard`. Die komen erbij als een fcd-‹naam› vanuit de basis wordt opgebouwd (N2, N6).

Eerlijk over de aansluiting:
- FCD-pipeline voert alleen stappen uit die hij kent. De vier securitystappen kent hij nog niet (B6).
- Zonder `approval` ziet FCD-dashboard Goedkeuring niet als een gate van een mens. Dat vult de way of working in, zoals de eigen pipeline van fcd-policy doet.

## 6. Preview (S6)

- **Vóór het opslaan.** Elke wijziging in het scherm wordt eerst een preview: de backend past de wijziging toe in het geheugen, rekent het afgeleide uit, schrijft de YAML als tekst en draait de controle. Het scherm toont het verschil met het bestand op schijf (unified diff, regels erbij groen, eraf rood), de hele nieuwe YAML, en de bevindingen. Pas met **Vastleggen** schrijft FCD-policy het bestand.
- **Niemand anders tussendoor.** Bij elke preview hoort de hash van het bestand. Is het bestand intussen veranderd (handwerk, `git checkout`), dan weigert Vastleggen (409) en laadt het scherm opnieuw.
- **Leesbaar overzicht.** Tabellen zoals in het document: perspectieven; principles met hun policies; policies met principle, perspectieven, gate(s), keuzes en explain; gates in volgorde met policies en stappen; stappen met niveau, policy en gate. Open punten en explains zijn gemarkeerd. Filter op perspectief.

## 7. Contract frontend–backend (OpenAPI)

`contracts/policy-api.openapi.yaml` (OpenAPI 3.1), met `$ref` naar `contracts/fcd.schema.json`.

| Methode en pad | Doet |
|---|---|
| `GET /api/v1/basis` | De basis: objecten per kind, `version` (sha256 van het bestand), controle |
| `GET /api/v1/basis/yaml` | Het bestand als tekst |
| `POST /api/v1/preview` | `ChangeSet` → nieuwe YAML, diff, controle, `canSave` |
| `POST /api/v1/changes` | `ChangeSet` → opgeslagen (200, nieuwe `version`), verouderd (409) of gestopt door de controle (422, met bevindingen) |
| `GET /api/v1/check` | De controle van het bestand op schijf |
| `GET /health` | Draait de backend |

`ChangeSet = {baseVersion, operations: [{op: add | update | delete | rename, kind, name, newName?, title?, spec?}]}`.
- `rename` past alle verwijzingen mee aan.
- `delete` van iets waar nog naar verwezen wordt, weigert met 422 en noemt wie verwijst. Er wordt niets automatisch meeverwijderd.
- Kiezen uit wat bestaat (S2): het scherm biedt alleen bestaande principles en perspectieven aan; de backend controleert het nog een keer (`reference`).
- `Finding = {rule, subject, policy?, severity: error | warning, message, explainedBy?}`.

## 8. Architectuur (zoals sk-bestellen)

```
fcd-policy/
  basis/fcd.fcd.yaml                   de basis (de bron en de output)
  fcd/fcd-policy.fcd.yaml              de eigen pipeline van fcd-policy (B4)
  contracts/fcd.schema.json            datamodel en contract van de output
  contracts/policy-api.openapi.yaml    contract frontend–backend
  policy/frontend/                     Angular, container policy-frontend
  policy/backend/                      Kotlin, Ktor, Maven, container policy-backend
  e2e/                                 Playwright
  docker-compose.yml                   ./basis gemount in policy-backend (lezen en schrijven)
  ci/steps.sh, versions.env, CLAUDE.md, README.md, CHANGELOG.md, SECURITY.md, LICENSE, doc/
```

- Versies beginnen bij 0.1.0 (`SUBPRODUCT_VERSION`, `POLICY_FRONTEND_VERSION`, `POLICY_BACKEND_VERSION`); product `fcd`, subproduct `policy`.
- Poort: `8060` op de werkplek (vrij naast 8070–8093 van FCD-demo).
- YAML in de backend: Jackson YAML, op SnakeYAML (Apache-2.0); schemacontrole: networknt json-schema-validator (Apache-2.0), zoals sk-bestellen; diff: java-diff-utils (Apache-2.0). Frontend: Angular (MIT). Exacte versies bij het bouwen, met licentie in de CHANGELOG.
- FCD-policy doet niets met git (I1). Geen IAM (N5): de backend luistert alleen op localhost.
- GitHub: openbaar, MIT, topics `fcd`, `full-circle-delivery` (zoals fcd-pipeline en fcd-dashboard).

**De eigen pipeline** (B4): `fcd/fcd-policy.fcd.yaml`, concept in [fcd/fcd-policy.fcd.yaml](../../../fcd/fcd-policy.fcd.yaml). FCD-pipeline vindt hem zelf: hij zoekt in `fcd-*/fcd/` naast de repository naar een `SubProduct` met `repository: fcd-policy`. Zo werkt gewoon `../fcd-pipeline/fcd ci .`, zonder FCD-demo en zonder wijziging in fcd-pipeline (behalve B6).
- `Factory` met `showcase: fcd`: de gegevens van FCD staan apart van de showcases.
- Stappen en gates zoals de basis; drempels als voorstel (B8); Goedkeuring via merge op main met een hogere versie, door sim007.
- `SubProduct` policy met containers `policy-frontend` en `policy-backend`; contracten `policy-api` en `basis` (het schema van de output).
- De afwijkingen hieronder staan als `Explanation` in dat bestand, zonder goedkeurder tot sim007 ze goedkeurt.

**Comply or explain** (afwijkingen van de architectuur van sk-bestellen en van de basis):
| Policy | Afwijking | Waarom |
|---|---|---|
| Database, keuze PostgreSQL | Geen database: het bestand in de lokale clone is de opslag | De intent (I1) zegt dat de basis in `fcd.fcd.yaml` staat en sim007 commit en pusht |
| Micro-frontend, UX-API, backend, datastore | Frontend en backend, geen UX-API | Zoals sk-bestellen; één gebruiker, één scherm |
| Draaien op Kubernetes | docker-compose | Zoals sk-bestellen |
| Contracttest consumer | Alleen provider (schemathesis in de integratietests, zoals sk-bestellen) | Consumer is backlog, ook in sk-bestellen |

## 9. Tests

Unittests (backend: Kotest/JUnit; frontend: Vitest), integratietests met contractcontrole van `policy-api` (zoals sk-bestellen), end-to-end met Playwright. Per scenario minstens één:

| Scenario | Test |
|---|---|
| S1 Onderhouden | e2e: perspectief, principle, policy (met principle en perspectieven), gate en stap toevoegen, wijzigen en verwijderen; het bestand op schijf klopt na elke stap. Unit: elke `op` in de `ChangeSet`, `rename` met verwijzingen, `afterSteps` afgeleid. |
| S2 Alleen wat bestaat | e2e: in het formulier van de policy staan alleen bestaande principles en perspectieven. API: een policy met een onbekend principle geeft 422 `reference`. |
| S3a Stoppen | API: open policy zonder explain → `canSave: false`, opslaan 422; een verlopen explain of een explain zonder goedkeurder stopt ook. |
| S3b Explain | API en e2e: met een goedgekeurde explain wordt opgeslagen; de explain staat in het bestand en het overzicht toont de bevinding als uitgelegd. |
| S4 Output | Integratie: de output wordt gelezen met dezelfde yq-query en hetzelfde image als `showcase_load` in fcd-pipeline (`TOOL_YQ` uit `../fcd-pipeline/tools.env`); stappen, gates en `afterSteps` kloppen. Daarnaast: het image van FCD-dashboard (vastgelegde versie) start met de output als `FCD_CONFIG_DIR` en toont de stappen en gates. Beide alleen lezen. Plus: de output voldoet aan `contracts/fcd.schema.json`. |
| S5 Terug naar af | e2e: een basis met een fout (stap Unittests met gate Bouwgate) → de controle meldt `step-gate` → sim007 herstelt in FCD-policy → opgeslagen, controle groen, en de S4-lezer leest de herstelde output. |
| S6 Preview | e2e: een titel wijzigen toont vooraf de diff (−/+), het bestand blijft ongewijzigd tot Vastleggen; het overzicht toont de tabellen. API: 409 als het bestand intussen veranderde. |

## 10. Na akkoord, in deze volgorde

1. Besluiten B6 en B8 verwerken.
2. Schema (`contracts/fcd.schema.json`) en contract (`contracts/policy-api.openapi.yaml`).
3. `basis/fcd.fcd.yaml` en `fcd/fcd-policy.fcd.yaml` uit de concepten; backend, frontend, tests; vaste bestanden.
4. Bouwen en testen met `../fcd-pipeline/fcd ci .` (de eigen pipeline; volledig groen na B6).
5. Controle op geheimen en namen, dan repo `fcd-labs/fcd-policy` aanmaken en pushen op een branch; mergen naar main beslist sim007.
6. Pull request op fcd voor het ERD (hoofdstuk 1). De vier securitystappen in fcd-pipeline: apart, na een eigen voorstel (B6).
