# Intégration Claude sur GitHub (Mohamed / équipe)

Permet à **Claude Code** d’agir sur le dépôt (répondre à `@claude` sur une PR/issue, proposer des commits).  
Ce n’est **pas** obligatoire pour un `git push` classique en terminal.

## 1. Mahdi (admin du repo) — une fois

1. Ouvrir : [Installer l’app GitHub **Claude**](https://github.com/apps/claude)
2. **Install** → compte **Mehdi1025** → **Only select repositories** → cocher **`projet-inane`**
3. Valider les permissions (lecture/écriture code, PR, issues)

## 2. Mohamed — secret API (son compte Anthropic)

1. Repo → **Settings** → **Secrets and variables** → **Actions** → **New repository secret**
2. Name : `ANTHROPIC_API_KEY`
3. Value : clé créée sur [console.anthropic.com](https://console.anthropic.com/) (compte **Mohamed**, pas Mahdi)
4. Alternative abonnement Claude : `claude setup-token` en local → secret `CLAUDE_CODE_OAUTH_TOKEN` (voir doc Anthropic)

Sans ce secret, le workflow `.github/workflows/claude.yml` ne pourra pas appeler l’API.

## 3. Utilisation

- Ouvrir une **PR** ou une **issue**
- Commentaire : `@claude` + consigne (ex. « corrige le proxy Vite pour F5 »)
- Claude peut pousser sur la branche de la PR (selon config)

## 4. Règles projet

- **`main`** : merge seulement par PR revue par Mahdi
- Ne jamais committer `.env`, clés Supabase, OpenRouter
- Repo **public** : le code est visible ; les **secrets** Actions restent chiffrés

## Référence

- [GitHub App Claude](https://github.com/apps/claude)
- [Claude Code GitHub Actions](https://code.claude.com/docs/en/github-actions)