# Compte rendu : API REST sécurisée avec Spring Boot

**Nom :** [À COMPLÉTER] · **Classe :** [À COMPLÉTER] · **Date :** [À COMPLÉTER]
**Dépôt GitHub :** [À COMPLÉTER]

> Aucune capture ne doit montrer un mot de passe, un hachage, une clé ou un token (les masquer).

## 1. Objectif
API JSON de gestion de produits et d'utilisateurs : Spring Boot, PostgreSQL, JWT, rôles USER et ADMIN, démonstration par Swagger UI. Installation : voir `README.md`.

## 2. Architecture
Requête → filtre JWT et règles d'accès → contrôleur (DTO validé) → service (règles métier) → repository → PostgreSQL. Les entités JPA ne sont jamais exposées. Les erreurs sont centralisées dans `GlobalExceptionHandler`.

Ce que j'ai compris du rôle de chaque couche : [À COMPLÉTER avec vos mots]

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
Lancer `./mvnw verify` et reporter le résultat constaté : [À COMPLÉTER : nombre de tests, échecs, date]

| Vérification | Attendu | Constaté | Capture |
|---|---|---|---|
| Inscription publique | 201, rôle USER | [À COMPLÉTER] | [ ] |
| Connexion | 200, token masqué | [À COMPLÉTER] | [ ] |
| USER lit les produits | 200 | [À COMPLÉTER] | [ ] |
| USER crée un produit | 403 | [À COMPLÉTER] | [ ] |
| USER liste les utilisateurs | 403 | [À COMPLÉTER] | [ ] |
| ADMIN : CRUD produit | 201, 200, 200, 204 | [À COMPLÉTER] | [ ] |
| ADMIN : CRUD utilisateur | 201, 200, 200, 204 | [À COMPLÉTER] | [ ] |
| Sans token | 401 | [À COMPLÉTER] | [ ] |
| Prix négatif | 400 avec `errors.price` | [À COMPLÉTER] | [ ] |
| Ressource absente | 404 | [À COMPLÉTER] | [ ] |
| Email déjà utilisé | 409 | [À COMPLÉTER] | [ ] |
| Bootstrap relancé | Aucun compte modifié | [À COMPLÉTER] | [ ] |
| Produit présent après redémarrage | 200 | [À COMPLÉTER] | [ ] |
| Schéma (`sql/03_inspect_schema.sql`) | Contraintes présentes | [À COMPLÉTER] | [ ] |
| Un seul préfixe `Bearer` | Oui | [À COMPLÉTER] | [ ] |
| README suivi par une autre personne | Oui | [À COMPLÉTER] | [ ] |

## 5. Difficultés rencontrées
Défauts trouvés pendant les vérifications puis corrigés :
- l'application démarrait sans `DB_PASSWORD` : ajout de `RequiredSettings` ;
- `"role": 1` était accepté comme ADMIN : les nombres sont refusés pour les énumérations ;
- le pilote PostgreSQL pouvait journaliser une ligne refusée : détail désactivé.

Mes difficultés : [À COMPLÉTER]

## 6. Limites
- Ni renouvellement ni révocation : après un changement de mot de passe, un token émis reste valable 15 minutes au plus.
- BCrypt est limité à 72 octets : un mot de passe de 72 caractères accentués est refusé (400).
- `ddl-auto=update` ne remplace pas des migrations.

## 7. Conclusion
[À COMPLÉTER]
