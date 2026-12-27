# À vérifier avec une vraie base Supabase

Checklist des validations qui nécessitent PostgreSQL (Flyway + `ddl-auto=validate`).  
En local sans base, on se limite à `./mvnw.cmd -q verify` avec le profil `test` (sans JDBC).

## Phase 2 — Schéma & JPA

- [x] Démarrage de l’API avec `.env` renseigné (`DB_URL` Session pooler port **5432**, `sslmode=require`).
- [x] Flyway applique `V1__schema_initial.sql` dans le schéma `app` sans erreur.
- [x] Hibernate `ddl-auto=validate` : alignement entités ↔ tables (colonnes, contraintes `CHECK`, uniques) au démarrage.
- [ ] **Types PostgreSQL spécifiques** (lecture/écriture réelle) :
  - `offre.competences` (`text[]`) ↔ `List<String>` + `@JdbcTypeCode(SqlTypes.ARRAY)` sur `Offre`.
  - `analyse_cv.competences` / `experiences` / `formations` (`jsonb`) ↔ champs annotés `@JdbcTypeCode(SqlTypes.JSON)` sur `AnalyseCv` (payload JSON sérialisé en `String` ou structure équivalente).
- [ ] Contrainte d’unicité e-mail (`lower(email)`) et anti-doublon candidature `(offre_id, candidat_id)`.
- [ ] Règles `ON DELETE` (CASCADE documents/étapes/réponses ; RESTRICT ailleurs) via tests manuels ou scripts SQL.
- [ ] Pool Hikari (max 3) stable avec plusieurs postes de dev sur la même instance.

## M7 — Extraction CV (OpenRouter / LLM)

OpenRouter gratuit : ~**50 req/jour**, ~**20/min** ; les appels en échec comptent. Choisir un modèle `*:free` avec `response_format` :

```powershell
(Invoke-RestMethod "https://openrouter.ai/api/v1/models").data |
  Where-Object { $_.id -like "*:free" -and $_.supported_parameters -contains "response_format" } |
  Select-Object id, context_length | Format-Table -AutoSize
```

`.env` : `AI_BASE_URL=https://openrouter.ai/api/v1`, `AI_MODEL=<id>:free`. **Veille de soutenance** : refaire la liste + un POST de sonde JSON (`{"ok":true}`) ; changer `AI_MODEL` si le modèle n’est plus gratuit ou renvoie 404 / `response_format` refusé.

- [ ] `AI_API_KEY` OpenRouter + modèle `:free` : dépôt ou `relancer` → `EN_ATTENTE` puis `TERMINEE` (CV fictif).
- [ ] `GET /api/candidatures/{id}/analyse-cv` (recruteur propriétaire / RH) : JSON sans `texteBrut`.
- [ ] Recruteur d’une autre offre : **403** sur GET/relancer.
- [ ] Sans clé IA : statut `ECHEC` après dépôt (pas de blocage applicatif).

## Phase 3 — Authentification & comptes

- [x] Comptes de démo créés au démarrage profil `dev` si `DEMO_PASSWORD` est défini.
- [x] Connexion JWT HS256 : `POST /api/auth/connexion` → **200** + token, puis `GET /api/auth/moi` → **200** pour `rh@demo.fr`, `recruteur@demo.fr`, `candidat@demo.fr`.
- [ ] Connexion refusée pour `actif = false` **après** mot de passe correct ; mauvais mot de passe = même réponse qu’e-mail inconnu.
- [ ] Flux mot de passe oublié : enregistrement du jeton en base, expiration 1 h, usage unique.
- [ ] Réinitialisation mot de passe met à jour `mot_de_passe_hash` et marque le jeton utilisé.
- [x] `POST /api/auth/mot-de-passe-oublie` retourne **200** que l’e-mail existe ou non.
- [ ] Unicité e-mail à l’inscription et à la création RH (contrainte + API).

## Phase 4 — Services communs

- [ ] `FileStorageService` : fichiers réellement écrits sous `STORAGE_PATH/<categorie>/`, lecture via `Resource`.
- [ ] Rejet des uploads multipart > 5 Mo au niveau Spring (`413` — `MaxUploadSizeExceededException` + handler).
- [ ] Publication d’un événement métier en transaction : listener notification exécuté après commit (`@TransactionalEventListener(AFTER_COMMIT)` + `@Async`), persistance en **nouvelle** transaction (`NotificationEvenementService` et `NotificationDispatchService.envoyer` avec `@Transactional(propagation = REQUIRES_NEW)`).

## Phase 5 — Notifications (M6)

- [ ] Déposer une candidature (module **A2**) : notification `CANDIDATURE_RECUE` pour le recruteur de l’offre + e-mail Mailtrap.
- [ ] Passage statut acceptée / refusée : notification candidat + e-mail.
- [ ] Planification ou modification d’entretien : candidat + participants.
- [ ] Envoi d’un test : notification candidat.
- [ ] API connectée : pagination, compteur non lues, marquer lue / tout lire ; impossible d’accéder à la notification d’un autre utilisateur.
- [ ] Échec SMTP : action métier déjà commitée, erreur seulement dans les logs.