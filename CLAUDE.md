# fcd-policy

Het subproduct FCD-policy van het product FCD: sim007 onderhoudt hiermee de basis van FCD (perspectieven, principles, policies, quality gates en stappen). Eén eigenaar: sim007. Wat voor alle repositories geldt staat in `../CLAUDE.md`.

- De intent staat in `doc/intent.md`: dat is de bron. Bouw wat daar staat, niet meer. Een wijziging staat eerst in `doc/changes/`, wordt na oplevering verwerkt in `doc/intent.md` en gaat dan met datum naar `doc/changes/archive/` (zie `doc/changes/README.md`).
- De basis: `basis/fcd.fcd.yaml`. FCD-policy schrijft dit bestand; wijzig het niet met de hand. FCD-policy doet niets met git (I1): sim007 commit en pusht.
- Het document *Principles en policies FCD* (`doc/principles-en-policies-fcd-export.md`) was de startinhoud. Niet wijzigen.
- Het datamodel volgt het ERD "Principles, perspectieven en policies" op de site (`../fcd/src/content/docs/model.md`). Klopt het ERD niet: een pull request op fcd, alleen voor het ERD; sim007 merget.
- Subproduct: containers `policy-frontend` (Angular) en `policy-backend` (Kotlin, Ktor, Maven). Releasen doen we op het subproduct.
- Datamodel first: `contracts/fcd.schema.json` (ook het contract van de output voor FCD-pipeline en FCD-dashboard). Contract first: `contracts/policy-api.openapi.yaml` (frontend–backend).
- De eigen pipeline van FCD: `fcd/fcd-policy.fcd.yaml` (stappen, gates, drempels, afwijkingen). Los van FCD-demo. Niets uit `../fcd-demo` halen.
- Bouwen, testen en controleren: `../fcd-pipeline/fcd ci .` (feiten over dit product in `ci/steps.sh`). Versies in `versions.env`.
- Elke wijziging: een regel in `CHANGELOG.md`. Een security-actie: ook een regel in `SECURITY.md`, in hetzelfde pull request.
- Niets wijzigen in andere repositories (N2, N6). Geen IAM (N5), geen plaat (N1).
- Ontbreekt iets in de intent of klopt iets niet: niet zelf invullen, maar een wijziging in `doc/changes/` of een issue in fcd-policy.
