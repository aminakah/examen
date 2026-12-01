# Compte rendu : API REST sécurisée avec Spring Boot

**Nom :** Aminata Kah · **Classe :** Master 1 ISI · **Date :** 29 novembre 2026
**Dépôt GitHub :** https://github.com/aminakah/examen

> Aucune capture ne doit montrer un mot de passe, un hachage, une clé ou un token (les masquer).

## 1. Objectif
API JSON de gestion de produits et d'utilisateurs : Spring Boot, PostgreSQL, JWT, rôles USER et ADMIN, démonstration par Swagger UI. Installation : voir `README.md`.

## 2. Architecture
Requête → filtre JWT et règles d'accès → contrôleur (DTO validé) → service (règles métier) → repository → PostgreSQL. Les entités JPA ne sont jamais exposées. Les erreurs sont centralisées dans `GlobalExceptionHandler`.

Ce que j'ai compris du rôle de chaque couche :
- **Filtre JWT :** il lit le token, vérifie sa signature et son expiration, puis recharge le compte en base pour connaître son rôle actuel.
- **Règles d'accès :** elles refusent la requête (401 ou 403) avant qu'elle arrive au contrôleur.
- **Contrôleur :** il reçoit la requête HTTP, fait valider le DTO et appelle le service.
- **Service :** il applique les règles métier, par exemple l'email unique ou le rôle USER à l'inscription.
- **Repository :** il lit et écrit dans PostgreSQL.

## 3. Choix techniques
| Sujet | Choix | Raison |
|---|---|---|
| Schéma | `ddl-auto=update`, profil `tp` seulement | Conserver les données entre deux démarrages |
| Prix | `BigDecimal`, `NUMERIC(12,2)` | Exactitude ; `1.230` refusé sans arrondi |
| Email | Nettoyé et en minuscules avant validation, contrainte unique en base | Éviter les doublons, y compris simultanés |
| Mot de passe | BCrypt, contenu conservé tel quel | Jamais stocké en clair |
| JWT | HS256, 900 s, sujet = id | Pas de session ; rôle relu en base à chaque requête |
| CSRF | Désactivé | Token dans l'en-tête seulement, aucun cookie d'authentification |
| Premier ADMIN | Profil `bootstrap` | Ni compte par défaut ni endpoint public |
| Secrets | Variables d'environnement, démarrage refusé si absentes | Rien de secret dans Git |

## 4. Vérifications
Résultat de `./mvnw verify` : 259 tests réussis (57 unitaires, 202 sur PostgreSQL), 0 échec, le 30 novembre 2026.

Les résultats ci-dessous ont été obtenus le 1er décembre 2026 par un script d'appels HTTP, en suivant le README sur une base vierge, sauf indication contraire.

| Vérification | Attendu | Constaté | Capture |
|---|---|---|---|
| Inscription publique | 201, rôle USER | 201, rôle USER | [ ] |
| Connexion | 200, token masqué | 200, `expiresIn` = 900 | [ ] |
| USER lit les produits | 200 | 200 | [ ] |
| USER crée un produit | 403 | 403 | [ ] |
| USER liste les utilisateurs | 403 | 403 | [ ] |
| ADMIN : CRUD produit | 201, 200, 200, 204 | 201, 200, 200, 204 | [ ] |
| ADMIN : CRUD utilisateur | 201, 200, 200, 204 | 201, 200, 200, 204 | [ ] |
| Sans token | 401 | 401 | [ ] |
| Prix négatif | 400 avec `errors.price` | 400 (`errors.price` : tests automatisés) | [ ] |
| Ressource absente | 404 | 404 après suppression | [ ] |
| Email déjà utilisé | 409 | 409, espaces et majuscules compris | [ ] |
| Bootstrap relancé | Aucun compte modifié | « Un ADMIN existe déjà : aucun compte n'a été créé ni modifié » | [ ] |
| Produit présent après redémarrage | 200 | 200, prix 12.34 conservé | [ ] |
| Schéma (`sql/03_inspect_schema.sql`) | Contraintes présentes | `uk_app_user_email`, `app_user_role_check`, `ck_product_price_positive` (base `tp_rest`, 30 novembre) | [ ] |
| Un seul préfixe `Bearer` | Oui | Non vérifié dans le navigateur | [ ] |
| README suivi par une autre personne | Oui | Non fait ; README rejoué sur une base vierge | [ ] |

## 5. Difficultés rencontrées
Défauts trouvés pendant les vérifications puis corrigés :
- l'application démarrait sans `DB_PASSWORD` : ajout de `RequiredSettings` ;
- `"role": 1` était accepté comme ADMIN : les nombres sont refusés pour les énumérations ;
- le pilote PostgreSQL pouvait journaliser une ligne refusée : détail désactivé.

Mes difficultés :
- C'était ma première fois avec Spring Boot : comprendre le rôle de chaque fichier m'a demandé du temps.
- Au début, je ne comprenais pas les commandes du profil `bootstrap`, ni pourquoi il faut le désactiver ensuite.
- J'ai confondu l'ordre des contrôles : les droits sont vérifiés avant le contrôleur et avant la validation des données.
- J'ai dû revoir pourquoi la contrainte unique en base reste nécessaire quand le service vérifie déjà l'email.

## 6. Limites
- Ni renouvellement ni révocation : après un changement de mot de passe, un token émis reste valable 15 minutes au plus.
- BCrypt est limité à 72 octets : un mot de passe de 72 caractères accentués est refusé (400).
- `ddl-auto=update` ne remplace pas des migrations.
- Le PostgreSQL local est en mode `trust` : il ne contrôle pas le mot de passe. Le refus d'un mauvais mot de passe a été vérifié sur un serveur temporaire en `scram-sha-256`.

## 7. Conclusion
C'était ma première fois sur un projet de ce type et j'ai beaucoup appris : organiser une API en couches, sécuriser les accès avec un JWT et des rôles, valider les données, renvoyer les bons statuts HTTP et conserver les données dans PostgreSQL. J'ai retenu en particulier que le token identifie l'utilisateur, mais que ses droits viennent de son rôle actuel en base.
