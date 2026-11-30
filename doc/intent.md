# Intent: FCD-policy

versie 0.4.0 · mijlpaal mvp0 · status opgeleverd · eigenaar sim007 · 2026-11-30

Subproduct FCD-policy (repo fcd-policy) van Product FCD. De basis begint met het document Principles en policies FCD (policies, principles, perspectieven, quality gates en stappen). Het document wordt niet meer onderhouden: FCD-policy is de plek. Het datamodel volgt het ERD op de site.

**Hoe dit bestand werkt.** Dit bestand is altijd volledig: het is de bron. Een wijziging staat eerst apart in `doc/changes/‹wijziging›.md` (wat wordt toegevoegd, gewijzigd of verwijderd). Is de wijziging opgeleverd, dan wordt ze in dit bestand verwerkt, krijgt dit bestand een nieuwe versie en gaat de wijziging naar `doc/changes/archive/JJJJ-MM-DD-‹wijziging›.md`.

Open punten staan als "open" en zijn backlog (issues in fcd-policy).

---

## Intent

### 1. Persona en userstory

Persona: **sim007**, eigenaar van Product FCD.

> Als sim007 wil ik de perspectieven, principles en policies van de basis onderhouden, zodat ik deze juist en volledig kan invullen en dit bestand als input gebruikt kan worden voor de FCD-plaat, FCD-pipeline en FCD-dashboard.

### 2. Waarom (objective)

De bron moet goed zijn. De bron is moeilijk in één keer te definiëren, omdat er wijzigingen zijn. Wijzigen moet nauwkeurig en snel kunnen.

### 3. Meten (key result)

De plaat, FCD-pipeline en FCD-dashboard kunnen vanuit de output gemaakt worden.

### 4. Gedrag

- **S1. Onderhouden; de policy is de basis.** Gegeven de basis, wanneer sim007 een policy, principle, perspectief, quality gate of stap toevoegt, wijzigt of verwijdert, dan legt FCD-policy dat vast. De basis is de policy: toetsbaar, in een stap, bij een gate of door een mens. Een policy hoort bij minimaal één principle (het waarom) en bij minimaal één perspectief (de view).
- **S2. Alleen wat bestaat.** Gegeven een policy, wanneer sim007 er een perspectief of principle aan koppelt, dan kan hij alleen kiezen uit bestaande perspectieven en principles.
- **S3. Juist en volledig, of een explain.** Gegeven een bestand dat op een punt niet juist of niet volledig is:
  - S3a. zonder explain stopt FCD-policy;
  - S3b. met een explain gaat FCD-policy juist door, en de explain gaat mee in de output, zodat in het vervolg zichtbaar is waar het stuk loopt. Een explain is een afwijking (de policy past, maar wordt bewust niet gevolgd) of niet van toepassing (de policy past niet bij deze FCD).
- **S4. Output.** Gegeven een juist en volledig bestand, wanneer FCD-policy de output maakt, dan kunnen FCD-pipeline en FCD-dashboard die gebruiken.
- **S5. Terug naar af.** Gegeven een fout in de plaat, FCD-pipeline of FCD-dashboard, wanneer sim007 die ziet, dan herstelt hij die in FCD-policy (de bron), en daarna loopt alles opnieuw.
- **S6. Preview.** Gegeven een wijziging, wanneer sim007 die wil vastleggen, dan ziet hij vooraf hoe de yaml(s) eruitzien en wat er verandert ten opzichte van nu. Ook kan hij de yaml(s) als leesbaar overzicht (lijst of tabel) nalezen: per policy, en gegroepeerd per principle of per perspectief.

---

## Afbakening

### Verantwoordelijkheid

Wel:
- **W1.** Policies, principles, perspectieven, quality gates en stappen van de basis toevoegen, wijzigen en verwijderen.
- **W2.** Controleren of het bestand juist en volledig is; zonder explain stoppen, met een explain doorgaan (de explain gaat mee in de output).
- **W3.** Preview: vóór het opslaan, en als leesbaar overzicht.
- **W4.** De output leveren voor FCD-pipeline en FCD-dashboard, en waaruit later de plaat gemaakt kan worden.

Niet (in mvp0):
- **N1.** De plaat maken (volgende iteratie).
- **N2.** Onderhoud in fcd-template, FCD-demo, FCD-classic en FCD-ideal (later).
- **N3.** Samen op het device van prospect werken (later).
- **N4.** fcd-template kopiëren: buiten FCD-policy.
- **N5.** Geen IAM: geen inloggen, geen rollen.
- **N6.** De kopie van de basis naar fcd (later, op dezelfde manier als N2).

### Gebruikers

- **G1.** sim007 (intern): de enige gebruiker in mvp0.
- **G2.** prospect (extern): vanaf een volgende iteratie, niet in mvp0.

### Interfaces

- **I1.** FCD-policy leest en schrijft de basis (`fcd.fcd.yaml`) in de lokale clone van zijn eigen repo fcd-policy. sim007 commit en pusht zelf; daarna neemt FCD-pipeline het over. FCD-policy doet niets met git. Eén of meer bestanden: keuze van de bouwer, met uitleg. Gekozen: één bestand, `basis/fcd.fcd.yaml` (uitleg in `doc/changes/archive/2026-11-30-voorstel-mvp0.md`, hoofdstuk 2).
- **I2.** FCD-pipeline leest de output.
- **I3.** FCD-dashboard leest de output.
- **I4.** De generator van de plaat leest de output (de plaat zelf: N1).

### Architectuur

De architectuur zit in de policies van de basis. Voorlopig volgt FCD-policy de architectuur van sk-bestellen. FCD-policy heeft een eigen pipeline, los van FCD-demo: `fcd/fcd-policy.fcd.yaml` (besluit sim007, 29 november 2026).

---

## Volgende iteraties (backlog)

- Situatie 1: sim007 onderhoudt de policies van fcd-template, FCD-demo, FCD-classic en FCD-ideal in hun git-repo's.
- Situatie 3: sim007 en prospect bepalen op hun device de policies en genereren de platen.
- De plaat maken (N1).
- De kopie van de basis naar fcd (N6).
- FCD-demo opnieuw opbouwen vanuit de basis (gates, stappen en afwijkingen van FCD-demo).
- Open: situatie 1 en 3 in één iteratie of na elkaar.

---

## Versies

- **0.4.0** (2026-11-30): soort explain, volgens `doc/changes/archive/2026-11-30-soort-explain.md`. Verwerkt: S3b.
- **0.3.0** (2026-11-30): de basis is de policy, volgens `doc/changes/archive/2026-11-30-de-basis-is-de-policy.md`. Verwerkt: S1, S6, W1 en de achtergrond.
- **0.2.0** (2026-11-30): mvp0 opgeleverd volgens `doc/changes/archive/2026-11-30-voorstel-mvp0.md`. Verwerkt: de keuze voor één bestand (I1) en de eigen pipeline (Architectuur).
- **0.1.0** (2026-11-29): eerste versie.
