# Changelog

Toutes les modifications notables de ce projet sont documentées dans ce fichier.

Le format s'inspire de [Keep a Changelog](https://keepachangelog.com/fr/1.0.0/).

## [7.3-Beta] - 2026-09-13

### Corrigé
- Corrigé : le plugin ne détectait jamais qu'une connexion MySQL avait été coupée par le serveur de base de données (redémarrage, timeout d'inactivité, coupure réseau), ce qui provoquait un spam en boucle de `Could not get the value "..." from the table "..."` / `No operations allowed after connection closed.` (par exemple à chaque rafraîchissement du BankTop) jusqu'à un reload ou un redémarrage. Le plugin détecte maintenant une connexion morte et se reconnecte automatiquement (au plus une tentative toutes les 10 secondes).

## [7.2-Beta] - 2026-08-26

### Sécurité
- Corrigé : les requêtes SQL (`SELECT`, `UPDATE`, `DELETE`) construisaient leurs clauses `WHERE`/`SET` par concaténation de texte avant de les passer à un `PreparedStatement`, ce qui annulait sa protection. Elles utilisent maintenant de vrais paramètres liés (`?`). Le risque concernait surtout le stockage MySQL avec `Use-UUIDs: false`, où le pseudo du joueur finissait directement dans la requête.
- Corrigé : `BPSQLMethods.removeFrom` générait une requête `REMOVE FROM ...` (syntaxe SQL invalide) ; elle utilise maintenant `DELETE FROM ...` avec un paramètre lié.

### Ajouté
- Workflow CI GitHub Actions qui compile le plugin avec Gradle à chaque push et pull request.
- Fichier `LICENSE` (MIT).

## [7.1-Beta] - 2026-08-09
### Ajouté
- Support de Paper 26.2, en plus de 26.1.2.

## [7.0-Beta] - 2026-08-07
### Ajouté
- Compatibilité initiale avec Paper 26.1.2.

## Avant le fork

Ce dépôt est un fork maintenu du plugin original de **Pulsi_** ([Pulsih/BankPlus](https://github.com/Pulsih/BankPlus)). L'historique détaillé des versions 1.0 à 6.2 (2021-2025) est disponible dans l'historique Git de ce dépôt et dans le dépôt d'origine.
