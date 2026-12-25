# Making of FCD-policy

Hoe FCD-policy gemaakt is met Claude Code: per werkblok de tijd, het werk en de tokens. Recente eerst.

Bron: de sessielogs van Claude Code op de Mac van sim007 (hoofdsessie `c8dfabd6`, zijsessie `b094f9db`) en `git log` van deze repository. Model: Claude Opus 5.5.

- **Tijd**: van het eerste tot het laatste bericht van die dag. **Actief** is een schatting: de som van de pauzes tussen berichten, met hoogstens 15 minuten per pauze.
- **Beurten**: antwoorden van Claude (elke tool-aanroep telt als een beurt).
- **Tokens**: *uit* = tokens die Claude schreef; *in* = nieuwe invoer zonder cache; *cache lezen* = context uit de cache; *cache schrijven* = context die in de cache werd gezet.

## Log

| Datum | Tijd | Actief | Beurten | Uit | In | Cache lezen | Cache schrijven | Wat |
|---|---|---|---|---|---|---|---|---|
| 2026-12-07 | 15:34–20:57 | 64 min | 46 | 18.854 | 106 | 8,3 mln | 459.581 | FCD-policy gestart; **0.3.1**: kolommen even breed, tab Bewerken rustiger (15:57). Vragen over de principles op localhost:8060. |
| 2026-12-03 | 15:31 | 1 min | 4 | 1.285 | 8 | 1,0 mln | 290.225 | Korte vraag. De basis zelf (open policies ingevuld, principle 'Een mens keurt goed') is om 14:26 gecommit. |
| 2026-12-02 | 19:41–20:15 | 34 min | 19 | 8.347 | 42 | 5,9 mln | 286.553 | Scherm: tekst "Nog open"; images: Alpine-fixes voor busybox en openssl. Merge, en FCD-policy gestart. |
| 2026-11-30 | 00:00–17:11 | 311 min | 239 | 143.244 | 540 | 56,0 mln | 651.165 | mvp0 opgeleverd (intent 0.2.0). Daarna de findings van sim007: Controle als eigen menukeuze; de basis is de policy (**0.2.0**); knop Goedkeuren; soort explain (**0.3.0**); explain zonder eigen object; tests op een vaste testbasis. |
| 2026-11-29 | 23:44–23:53 | 10 min | 43 | 28.516 | 94 | 5,2 mln | 105.300 | Zijsessie: de vier securitystappen (vulnerabilities, secrets, configuration, freshness) in FCD-pipeline, als eigen wijziging (B6). |
| 2026-11-29 | 22:38–23:59 | 81 min | 155 | 210.315 | 350 | 44,1 mln | 362.279 | De prompt voor FCD-policy mvp0: plan, aanpassingen (B1–B5), akkoord om 23:03. **0.1.0** gebouwd en gepusht om 23:22: intent, startinhoud, backend, frontend, contracten, lint, e2e S1–S6. Usage limit bijna bereikt om 23:35. |

## Totaal

| Actief | Beurten | Uit | In | Cache lezen | Cache schrijven |
|---|---|---|---|---|---|
| ± 8 uur 21 min | 506 | 410.561 | 1.140 | 120,6 mln | 2.155.103 |

Van het eerste plan tot de eerste werkende versie (0.1.0): 44 minuten (22:38–23:22). Tot de oplevering van mvp0: 1 uur 22 min.
