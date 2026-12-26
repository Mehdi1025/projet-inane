# Livrables contenu — Amira (AM1–AM10)

Copies de référence des fichiers remis par Amira. Les données **intégrées dans l’application** sont :

| Livrable | Emplacement dans le projet |
|----------|---------------------------|
| **AM1** référentiel compétences | `backend/src/main/resources/ia/referentiel-competences.json` |
| **AM4** offres fictives | `backend/src/main/resources/demo/offres-am4.json` + seed `AmiraDonneesInitializer` (profil `dev`) |
| **AM5** CV PDF | `docs/fixtures/cv-am5/` |
| **AM7** banque QCM | `backend/src/main/resources/demo/questions-am7.json` + `QuestionsAmiraInitializer` |
| **AM8** checklist onboarding | `ContenuOnboardingParDefaut.java` |
| **AM6** modèles e-mails | `backend/src/main/resources/templates/mail/*.html` (structure + formules AM6) |
| **AM9** FAQ / RGPD | `docs/contenu-am9-faq.md`, `docs/contenu-am9-rgpd.md` + pages `/faq`, `/rgpd` |
| **AM10** recette | `docs/recette/AM10_Scenarios_Recette_Passerelle.xlsx` |

Fichiers sources (Excel, Word, zip) conservés dans ce dossier.

**Seed dev** : avec `DEMO_PASSWORD` défini, au premier démarrage sur une base vide, 10 offres publiées et 30 questions sont importées automatiquement.