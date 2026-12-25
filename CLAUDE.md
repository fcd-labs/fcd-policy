# fcd-policy

@../fcd/CLAUDE.md

Hierboven horen de gezamenlijke regels van fcd-labs te staan. Zie je ze niet, haal dan eerst `fcd` op naast deze repository (`git clone https://github.com/fcd-labs/fcd.git ../fcd`) en lees `../fcd/CLAUDE.md` voordat je iets wijzigt.

Het subproduct FCD-policy van het product FCD: sim007 onderhoudt hiermee de basis van FCD (policies, principles, perspectieven, quality gates en stappen). Eén eigenaar: sim007.

- De intent staat in `doc/intent.md`: dat is de bron. Bouw wat daar staat, niet meer. Een wijziging staat eerst in `doc/changes/`, wordt na oplevering verwerkt in `doc/intent.md` en gaat dan met datum naar `doc/changes/archive/` (zie `doc/changes/README.md`).
- De basis: `basis/fcd.fcd.yaml`. FCD-policy schrijft dit bestand; wijzig het niet met de hand. FCD-policy doet niets met git (I1): sim007 commit en pusht.
- Het document *Principles en policies FCD* (`doc/principles-en-policies-fcd-export.md`) was de startinhoud. Niet wijzigen.
- Het datamodel volgt het ERD "Policies, principles en perspectieven" op de site (`../fcd/src/content/docs/model.mdx`). Klopt het ERD niet: een issue in `fcd`.
- Subproduct: containers `policy-frontend` (Angular) en `policy-backend` (Kotlin, Ktor, Maven). Releasen doen we op het subproduct.
- Datamodel first: `contracts/fcd.schema.json` (ook het contract van de output voor FCD-pipeline en FCD-dashboard). Contract first: `contracts/policy-api.openapi.yaml` (frontend–backend).
- De eigen pipeline van FCD: `fcd/fcd-policy.fcd.yaml` (stappen, gates, drempels, afwijkingen). Los van FCD-demo. Niets uit `../fcd-demo` halen.
- Bouwen, testen en controleren: `../fcd-pipeline/fcd ci .` (feiten over dit product in `ci/steps.sh`). Versies in `versions.env`.
- Elke wijziging: een regel in `CHANGELOG.md`. Een security-actie: ook een regel in `SECURITY.md`, in dezelfde commit.
- Niets wijzigen in andere repositories (N2, N6). Geen IAM (N5), geen plaat (N1).
- Ontbreekt iets in de intent of klopt iets niet: niet zelf invullen, maar een wijziging in `doc/changes/` of een issue in fcd-policy.
