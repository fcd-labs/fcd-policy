# fcd-policy

Het subproduct **FCD-policy** van [Full Circle Delivery](https://fcd-labs.github.io/fcd/): hiermee onderhoudt sim007 de **basis** van FCD. De basis bevat de policies, principles, perspectieven, quality gates en stappen. De basis is de policy: elke policy hoort bij minimaal één principle en minimaal één perspectief. FCD-policy controleert of de basis juist en volledig is: zonder explain stopt hij, met een explain gaat hij door. Vóór het opslaan zie je wat er verandert. De basis is de output voor FCD-pipeline en FCD-dashboard, en later voor de plaat.

| | Wat |
|---|---|
| Intent | [doc/intent.md](doc/intent.md): als sim007 wil ik de perspectieven, principles en policies van de basis onderhouden |
| De basis | [basis/fcd.fcd.yaml](basis/fcd.fcd.yaml) |
| Datamodel en contract van de output | [contracts/fcd.schema.json](contracts/fcd.schema.json), volgens het [FCD-model](https://fcd-labs.github.io/fcd/model/) |
| Contract frontend–backend | [contracts/policy-api.openapi.yaml](contracts/policy-api.openapi.yaml) |
| Subproduct | frontend (Angular) en backend (Kotlin, Ktor) |
| Eigen pipeline | [fcd/fcd-policy.fcd.yaml](fcd/fcd-policy.fcd.yaml) |
| Startinhoud | het document *Principles en policies FCD* ([export](doc/principles-en-policies-fcd-export.md)) |
| Hoe FCD-policy gemaakt is | [doc/makingOf.md](doc/makingOf.md): tijden en tokens per werkblok, met Claude Code |

## Werken aan de basis

**Randvoorwaarde: Docker** (een container-runtime met `docker` en `docker compose`). Alles draait lokaal, in containers, alleen op deze machine (127.0.0.1). Inloggen is er niet (mvp0).

Start FCD-policy op de basis in deze clone:

```bash
BASIS_DIR=./basis docker compose --env-file versions.env up -d --build
```

Open http://127.0.0.1:8060.

- **Overzicht**: de tabellen zoals in het document, met filter op perspectief. Open punten en explains zijn gemarkeerd.
- **Bewerken**: toevoegen, wijzigen, hernoemen of verwijderen. Een policy kiest alleen uit bestaande principles en perspectieven.
- **Wijziging**: elke bewerking wordt eerst een preview, met de diff van de YAML en de controle. **Vastleggen** schrijft `basis/fcd.fcd.yaml`; dat kan alleen als de controle doorgaat.
- **Controle**: een bevinding zonder explain stopt. Met **Explain toevoegen** leg je uit waarom, en keur je hem goed als sim007.

Daarna commit en push je zelf; FCD-policy doet niets met git.

Stoppen: `docker compose down`.

Zonder `BASIS_DIR` gebruikt FCD-policy een eigen volume met de testbasis ([e2e/fixtures](e2e/fixtures/fcd.fcd.yaml)). Zo draait de Pipeline hem voor de tests, zonder de echte basis te raken.

## Bouwen en testen

Clone deze repository naast [fcd-pipeline](https://github.com/fcd-labs/fcd-pipeline).

```bash
../fcd-pipeline/fcd ci .
```

`fcd ci` doorloopt de stappen en quality gates van de eigen pipeline ([fcd/fcd-policy.fcd.yaml](fcd/fcd-policy.fcd.yaml)). Voor de contracttest moet het API-register van FCD draaien: `../fcd-pipeline/fcd up --showcase .`.

`ci/output-check.sh` leest de basis met dezelfde yq als FCD-pipeline en controleert of de pipeline hem kan lezen.

Versies: [versions.env](versions.env). Wijzigingen: [CHANGELOG.md](CHANGELOG.md). Security: [SECURITY.md](SECURITY.md). Licentie: [MIT](LICENSE).
