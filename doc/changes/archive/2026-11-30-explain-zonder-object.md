# Wijziging: explain zonder object

Status: **opgeleverd** in FCD-policy 0.3.0 (besluit sim007, 30 november 2026: "clean model").

- **Verwijderd:** het veld `subject` (Object) van een explain, uit het schema en uit de basis. Een explain verwijst alleen naar zijn policy. Een explain geldt voor elke bevinding met zijn regel op die policy, ook voor het open punt van het principle van die policy.
- **Niet gewijzigd:** fcd-pipeline en fcd-dashboard. FCD-pipeline leest `subject` in de declaratiebestanden van de showcases, waar het optioneel is (leeg betekent elke repository).
- **Nog te doen, buiten fcd-policy:** het model op de site zegt bij Afwijking nog "en naar het object dat afwijkt". Dat gaat via de chat (fcd).
