# Wijziging: soort explain

Status: **opgeleverd** (FCD-policy 0.3.0), verwerkt in `doc/intent.md` 0.4.0. Goedgekeurd door sim007 op 30 november 2026.

Een explain blijft een los object (`kind: Explanation`) dat naar precies één policy verwijst. In het overzicht en de preview staat hij onder zijn policy. Niet van toepassing is ook een explain.

**Formaat (schema 0.3.0).** Er komt een verplicht veld `type` bij, met twee waarden:
- `not-applicable`: de policy past niet bij deze FCD, bijvoorbeeld geen consumer, dus geen consumer-contracttest;
- `deviation`: de policy past wel, maar wordt bewust niet gevolgd, bijvoorbeeld docker-compose in plaats van Kubernetes.

Beide soorten hebben dezelfde velden: policy, reden, goedkeurder (een mens), datum en einddatum. Ook `not-applicable` heeft een einddatum. De velden die FCD-pipeline nu leest (`policy`, `rule`, `subject`, `approver`, `until`) blijven zoals ze zijn. fcd-pipeline en fcd-dashboard wijzig ik niet. De soort gaat mee in de output, zodat FCD-dashboard live alleen de afwijkingen kan tonen.

*Waarom `type`:* het is kort en gangbaar. `kind` is al bezet door het document zelf. De waarden zijn Engels, in kebab-case, zoals alle codes in de basis.

```yaml
kind: Explanation
metadata: {name: consumer-contract-test-na}
spec:
  policy: contract-test-consumer
  type: not-applicable
  reason: Bestellen heeft geen consumer; de stubs ontvangen alleen.
  approver: sim007
  approved: 2026-11-30
  until: 2027-03-01
```

**Controle.** Een explain zonder `type`, of met een andere waarde, is een bevinding (`schema`, stopt). Een explain naar een policy die niet bestaat is ook een bevinding (`reference`, al zo).

**Scherm.** Bij "Explain toevoegen" kies je de soort. In het overzicht staat de explain met zijn soort onder de policy, en filter je op soort (alle, niet van toepassing, afwijking).

**Basis.** De 9 bestaande explains voor de open punten krijgen `deviation`. Een open punt is (nog) niet ingevuld, maar de policy past wel. Ik zie geen reden voor `not-applicable`.

**Tests.** Een explain van elke soort, een explain zonder soort en een explain naar een policy die niet bestaat (beide een bevinding).

**Object (`subject`).** Blijft optioneel in het formaat: FCD-pipeline leest het. In het formulier verdwijnt het uit beeld; Controle vult het zelf in. Dit is een kleine wijziging aan het scherm, die ik meeneem.

**Intent.** In S3b komt erbij: "Een explain is een afwijking of niet van toepassing." Verwerkt.

**Versies.** FCD-policy 0.3.0 en schema 0.3.0.
