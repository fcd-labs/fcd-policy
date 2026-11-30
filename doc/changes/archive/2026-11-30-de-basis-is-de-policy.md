# Wijziging: de basis is de policy

Status: **opgeleverd** (FCD-policy 0.2.0), verwerkt in `doc/intent.md` 0.3.0. Goedgekeurd door sim007 op 30 november 2026 (zie Besluiten onderaan).

Bron: het model op de site, bijgewerkt op 30 november 2026 (fcd#67 en fcd#68). Bovenaan "Policies, principles en perspectieven" in `../fcd/src/content/docs/model.md`:

> De basis is de policy: toetsbaar, in een stap, bij een gate of door een mens. Een policy hoort bij minimaal één principle (het waarom) en bij minimaal één perspectief (de view).

Het ERD op de site zegt al `POLICY }|--|{ PRINCIPLE`. Een pull request op fcd voor het ERD is dus niet nodig.

## Wat er verandert ten opzichte van het voorstel mvp0

Het voorstel mvp0 is al gemaakt, gebouwd en opgeleverd (`2026-11-30-voorstel-mvp0.md`, hier in het archief). Het gearchiveerde voorstel blijft zoals het is. Dit document is het voorstel voor de wijziging, bovenop mvp0.

| | mvp0 (nu) | Na deze wijziging |
|---|---|---|
| Principle van een policy | `principle`: één naam, verplicht | `principles`: een lijst, minimaal één |
| Perspectieven van een policy | `perspectives`: een lijst, minimaal één | Ongewijzigd |
| Dezelfde invulling bij twee principles | Twee policies | Eén policy met twee principles |
| Volgorde van de woorden | perspectieven, principles, policies | policies, principles, perspectieven |
| Overzicht (S6) | Tabel principles en tabel policies (filter op perspectief) | Per policy, en gegroepeerd per principle of per perspectief. Een policy met twee principles staat in beide groepen |

## Toegevoegd, gewijzigd en verwijderd

### 1. Datamodel en schema (`contracts/fcd.schema.json`, 0.1.0 → 0.2.0)

- **Gewijzigd:** in `$defs/policy` wordt `principle` (één naam) vervangen door `principles` (`$ref: names`, een lijst met unieke namen). `required` wordt `["principles", "perspectives"]`.
- `perspectives` blijft een lijst.
- Of het schema zelf ook `minItems: 1` eist, hangt af van besluit **B1**.
- **Gewijzigd:** in de beschrijving staat "The core: what is testable, in a step, at a gate or by a human. Belongs to at least one principle (the why) and at least one perspective (the view)."
- **Gewijzigd:** het principle krijgt in de beschrijving "The what and why. No perspectives and no explain of its own; belongs to at least one policy."
- Een principle behoudt `open`. Een open punt op een principle wordt uitgelegd via een explain op een policy van dat principle, zoals nu (besluit **B2**).
- Het contract met FCD-pipeline en FCD-dashboard wijzigt niet. Ik heb gezocht: geen van beide leest `Policy.principle`.

### 2. Juist en volledig (W2, S2, S3)

- **Gewijzigd, regel `reference`:** elke naam in `principles` en `perspectives` moet bestaan (S2). Gaat door met een explain op die policy, zoals nu.
- **Toegevoegd, regels `policy-principle` en `policy-perspective`:** een policy heeft minimaal één principle en minimaal één perspectief. Of dat altijd stopt of door kan gaan met een explain: besluit **B1**.
- **Gewijzigd, regel `principle-policy`:** elk principle hoort bij minstens één policy. Een policy met twee principles telt bij beide mee.
- **Ongewijzigd:** een explain staat alleen op een policy (`Explanation.policy`). Er is geen explain op een principle of perspectief. Niet van toepassing is ook een explain.
- **Gewijzigd, hernoemen:** hernoem je een principle, dan wordt de naam in `principles` van elke policy mee hernoemd. Verwijder je een principle dat nog in een policy staat, dan stopt de controle (`reference`).

### 3. Preview en overzicht (S6)

- **Gewijzigd, overzicht per policy:** de kolom "Principle" wordt "Principles", met de lijst.
- **Toegevoegd, keuze "groeperen":** het overzicht van de policies heeft een keuze **Per policy**, **Per principle** of **Per perspectief**. Per principle en per perspectief is één groep per principle of perspectief, met daaronder de policies. Een policy met twee principles staat in beide groepen. Een policy zonder principle of perspectief staat in de groep "zonder", zodat je hem ziet.
- **Gewijzigd, volgorde:** de tabellen en het menu volgen de volgorde van de site: policies, principles, perspectieven.

### 4. Bewerken (S1, S2)

- **Gewijzigd:** bij een policy worden de principles keuzevakjes, zoals de perspectieven nu. Je kiest uit bestaande principles (S2), en minimaal één.
- Een nieuw principle maken en meteen een policy erbij, zoals in S1 nu, blijft werken.

### 5. De basis omzetten (eenmalig)

- Het veld `principle` wordt vervangen door `principles` (besluit **B3**: we zitten nog in de inner circle). `principle: x` wordt `principles: [x]` in `basis/fcd.fcd.yaml` en in de testbasis `e2e/fixtures/fcd.fcd.yaml`; daarna schrijft FCD-policy ze opnieuw met `normalize`. Geen code voor het oude veld: het schema keurt het af.
- De inhoud blijft gelijk. Elke policy krijgt als enige principle de waarde uit de kolom Principle van de export.
- De export `doc/principles-en-policies-fcd-export.md` blijft ongewijzigd en wordt niet meer onderhouden. Vanaf nu is FCD-policy de plek voor policies, principles en perspectieven.
- De zin "De concrete invulling van één principle" in de export is achterhaald: het model op de site gaat voor.

### 6. Tests

- **Backend, `CheckerTest`:**
  - een policy met twee principles is juist. Beide principles hebben een policy, dus geen `principle-policy`;
  - een policy zonder principle stopt, en een policy zonder perspectief stopt. Volgens B1 gaat hij door met een goedgekeurde explain, of stopt hij altijd;
  - een niet bestaand principle in de lijst stopt (`reference`), en gaat door met een explain.
- **Backend, `ChangesTest`:** een principle hernoemen hernoemt het in de lijst van de policy.
- **Backend, `BasisYamlTest`:** `normalize` zet `principle` om naar `principles`.
- **Frontend, `overview.spec.ts`:** een policy met twee principles staat per principle in beide groepen. Per perspectief, idem.
- **Frontend, `app.spec.ts` en S2:** het formulier biedt alleen bestaande principles en perspectieven.
- **End-to-end, S1 en S6:** een policy met twee principles toevoegen en terugzien in beide groepen. Een policy zonder principle stopt.
- **`ci/output-check.sh` (S4):** leest `Policy/<naam>/principles/0` met de yq van FCD-pipeline.

### 7. Versies

- Subproduct FCD-policy 0.1.0 → 0.2.0 (minor), met containers en contract `policy-api` mee.
- Schema `basis` 0.1.0 → 0.2.0.
- Het veld wijzigt, maar wat FCD-pipeline en FCD-dashboard lezen niet.

## Voorstel voor de intent (sim007 beslist; `doc/intent.md` wijzig ik niet zelf)

- **S1:** "Een perspectief en een principle zijn eigenschappen van de policy" wordt "De basis is de policy: toetsbaar, in een stap, bij een gate of door een mens. Een policy hoort bij minimaal één principle (het waarom) en bij minimaal één perspectief (de view)."
- **S1 en W1:** de volgorde wordt "policies, principles, perspectieven, quality gates en stappen".
- **S6:** de zin "Ook kan hij de yaml(s) als leesbaar overzicht (lijst of tabel) nalezen" krijgt erbij: "per policy, en gegroepeerd per principle of per perspectief".
- **Vision of Achtergrond:** "De basis begint met het document Principles en policies FCD" krijgt erbij: "Het document wordt niet meer onderhouden: FCD-policy is de plek."

Na oplevering verwerk ik dit in `doc/intent.md` (versie 0.3.0). Daarna gaat dit document naar `doc/changes/archive/`.

## Voorstel: policies die volgens mij bij meer principles horen (niet toegevoegd)

Besluit B4: een policy heeft meer principles. De inhoud vult sim007 zelf in FCD-policy, na deze wijziging; deze tabel is alleen een suggestie.

| Policy | Nu | Erbij, volgens mij | Gevolg |
|---|---|---|---|
| Het declaratieve bestand (`declarative-file`) | declarative | single-source-of-truth, everything-as-code | De policies `single-source-of-truth-open` en `everything-as-code-open` ("?") kunnen dan weg |
| Vóór de merge lokaal testen met hetzelfde script (`local-test-before-merge`) | shift-left | test-once-run-many | `test-once-run-many-open` ("?") kan dan weg |
| GitHub Actions roept hetzelfde script aan (`github-actions-same-script`) | only-way-to-production | test-once-run-many | |
| Hetzelfde image van bouwen tot uitrol (`same-image`) | build-once-deploy-many | containerization | |
| Contracttest provider en consumer (`contract-test-provider`, `contract-test-consumer`) | contract-first | automated-testing | |
| Lokale git-server; de pipeline rolt uit (`local-git-server`) | gitops | only-way-to-production | |
| Eén bash-script (`one-bash-script`) | only-way-to-production | automate-everything | |
| De product owner keurt goed bij de start en vóór het releasen (`product-owner-approves-start-release`) | open-human-approval | human-approves | |

## Besluiten voor sim007

- **B1. Een policy zonder principle of zonder perspectief.**
  - *(a), mijn voorstel:* de controle stopt (`policy-principle`, `policy-perspective`), en gaat door met een goedgekeurde explain op die policy. Dat is comply or explain, zoals bij elke andere bevinding (S3). Het schema eist dan de lijst, maar niet `minItems: 1`.
  - *(b):* het schema eist `minItems: 1`, en het stopt altijd, zonder explain.
- **B2. Het open punt op een principle.** Ik stel voor het te houden, en uit te leggen via een policy van dat principle (zoals nu). Het principle zelf heeft geen explain. Het alternatief: `open` alleen op de policy, en de drie principles met een open punt (`layered-structure`, `open-static-check`, `open-human-approval`) zetten hun open punt op hun policy.
- **B3. Het oude veld `principle`.** Ik stel voor het eenmalig om te zetten met `normalize` en daarna af te keuren (geen twee vormen naast elkaar).
- **B4. Meer principles per policy:** welke uit de tabel hierboven voeg ik toe, of geen?
- **B5. De intent:** akkoord met de voorgestelde regels hierboven?

### Besluiten (sim007, 30 november 2026)

- **B1, B2, B5:** zoals voorgesteld.
- **B3:** het veld wordt vervangen, zonder omzetcode: we zitten nog in de inner circle.
- **B4:** een policy heeft meer principles. sim007 vult de inhoud zelf, na deze wijziging. FCD-policy voegt niets toe.
