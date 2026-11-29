# Security

Meld een kwetsbaarheid via **Security → Report a vulnerability** in deze repository (privé). Maak er geen openbaar issue van. Je krijgt binnen een week antwoord.

FCD-policy heeft in mvp0 geen inloggen (N5). Daarom luistert hij alleen op 127.0.0.1. De backend heeft geen poort naar buiten, en de containers draaien zonder root, met een alleen-lezen bestandssysteem.

## Log

| Datum | Actie |
|---|---|
| 2026-11-29 | FCD-policy 0.1.0: containers zonder root, alleen-lezen, zonder capabilities; frontend alleen op 127.0.0.1, met security-headers; alleen de routes van het contract gaan naar de backend. |
