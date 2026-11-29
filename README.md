# TP : API REST sécurisée avec Spring Boot

API JSON de gestion des **produits** et des **utilisateurs**, avec persistance PostgreSQL, authentification par email et mot de passe, **JWT HS256** et rôles `USER` / `ADMIN`. La démonstration se fait dans **Swagger UI**.

---

## 1. Versions

| Composant | Version | Où |
|---|---|---|
| Java | 17 | `pom.xml` : `java.version` |
| Spring Boot | 3.5.6 | `pom.xml` : parent |
| Maven | 3.9.10 (wrapper `./mvnw` fourni) | `.mvn/wrapper/maven-wrapper.properties` |
| Spring Web | 6.2.x (géré par Spring Boot) | `spring-boot-starter-web` |
| Sécurité | Spring Security 6.5.x | `spring-boot-starter-security` |
| JPA | Spring Data JPA, Hibernate 6.6.x | `spring-boot-starter-data-jpa` |
| PostgreSQL | pilote JDBC 42.7.x, serveur 14 ou plus | `org.postgresql:postgresql` |
| JWT | JJWT 0.12.6 | `jjwt-api`, `jjwt-impl`, `jjwt-jackson` |
| Documentation (Swagger) | springdoc-openapi 2.8.9 | `springdoc-openapi-starter-webmvc-ui` |

Pour vérifier que Maven utilise bien le JDK 17 :

```bash
./mvnw -v          # la ligne "Java version" doit indiquer 17 ou plus
```

Le `maven-enforcer-plugin` arrête aussi le build si le JDK est inférieur à 17.

---

## 2. Préparer PostgreSQL (base vierge)

Toutes les commandes de cette section sont lancées avec un **compte d'administration** PostgreSQL (`postgres` ci-dessous, à adapter ; avec PostgreSQL installé par Homebrew, retirez simplement `-U postgres`). L'application, elle, se connecte **uniquement avec `tp_api`**.

```bash
# 2.1 Rôle de connexion tp_api (ni superutilisateur, ni CREATEDB, ni CREATEROLE)
psql -U postgres -d postgres -f sql/01_create_role.sql

# 2.2 Définir son mot de passe de façon interactive (il n'apparaît ni dans un fichier ni dans l'historique)
psql -U postgres -d postgres -c '\password tp_api'

# 2.3 Base de démonstration et base de tests séparée, toutes deux propriété de tp_api
psql -U postgres -d postgres -v db_name=tp_rest      -f sql/02_create_database.sql
psql -U postgres -d postgres -v db_name=tp_rest_test -f sql/02_create_database.sql
```

Le script `02_create_database.sql` exécute en substance :

```sql
CREATE DATABASE tp_rest OWNER tp_api;
\connect tp_rest
ALTER SCHEMA public OWNER TO tp_api;            -- tp_api crée et utilise ses tables dans public
REVOKE CREATE ON SCHEMA public FROM PUBLIC;     -- les autres rôles ne peuvent pas y créer d'objets
GRANT USAGE, CREATE ON SCHEMA public TO tp_api;
```

Vérification : `psql -U postgres -c "\du tp_api"` ne doit afficher aucun attribut `Superuser`, `Create role` ou `Create DB`.

---

## 3. Variables d'environnement

| Variable | Exemple (sans secret réel) | Usage |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/tp_rest` | URL JDBC (`spring.datasource.url`) |
| `DB_USERNAME` | `tp_api` | Identifiant (`spring.datasource.username`) |
| `DB_PASSWORD` | `<mot_de_passe_local_a_definir>` | Secret PostgreSQL (`spring.datasource.password`) |
| `JWT_SECRET_BASE64` | `<cle_base64_generee_localement>` | Clé de signature JWT |
| `JWT_TTL_SECONDS` | `900` | Validité de 15 minutes |
| `SPRING_PROFILES_ACTIVE` | `tp` | Profil d'exécution du TP |

Aucun mot de passe ni aucune clé de secours n'est écrit dans le code ou dans `application*.yml`. Au démarrage, la classe `RequiredSettings` vérifie ces réglages avant toute connexion : si une variable indispensable est absente ou vide, l'application **refuse de démarrer** et le message cite son nom, jamais de valeur (dans le profil `tp`, seul `JWT_TTL_SECONDS` a une valeur par défaut : 900). Une clé JWT invalide ou trop courte bloque aussi le démarrage.

### Générer la clé JWT

```bash
openssl rand -base64 32                       # 32 octets aléatoires encodés en Base64
echo -n "<la_cle>" | base64 -d | wc -c        # contrôle : doit afficher 32 ou plus
```

Une phrase ou une suite de 32 caractères tapée à la main ne convient pas. L'application décode la clé au démarrage et refuse toute clé de moins de 32 octets.

### Fichier `.env` (facultatif)

```bash
cp .env.example .env     # puis remplacer les marqueurs <...> par vos valeurs locales
```

`.env` est exclu de Git par `.gitignore` ; seul `.env.example`, sans secret, est versionné. **Spring Boot ne lit pas `.env` tout seul.** Ses valeurs sont exportées dans le shell avant le lancement :

```bash
set -a; source .env; set +a      # exporte toutes les variables du fichier dans le shell courant
```

Vous pouvez aussi les exporter une par une :

```bash
export DB_URL=jdbc:postgresql://localhost:5432/tp_rest
export DB_USERNAME=tp_api
printf 'Mot de passe tp_api : '; read -rs DB_PASSWORD; export DB_PASSWORD; echo
export JWT_SECRET_BASE64="$(openssl rand -base64 32)"
export JWT_TTL_SECONDS=900
export SPRING_PROFILES_ACTIVE=tp
```

> Si la clé JWT est régénérée à chaque démarrage, les tokens déjà émis deviennent invalides. Pour garder une clé stable, enregistrez-la dans `.env`.

---

## 4. Démarrer l'application

```bash
set -a; source .env; set +a
./mvnw spring-boot:run
# ou bien : ./mvnw -DskipTests package && java -jar target/tp-rest-api-1.0.0.jar
```

Si le port 8080 est déjà occupé : `SERVER_PORT=8081 ./mvnw spring-boot:run` (adaptez alors toutes les URL).

### Pourquoi `ddl-auto=update` dans le profil `tp`

* `create` supprime puis recrée les tables à chaque démarrage, et `create-drop` les supprime en plus à l'arrêt : **toutes les données sont perdues**.
* `update` compare les entités au schéma existant. Il crée uniquement ce qui manque (tables, colonnes) et **ne supprime jamais de table ni de ligne**. Les données sont donc **conservées d'un démarrage à l'autre**.
* Limites : `update` ne remplace pas des migrations (Flyway, Liquibase). Il ne supprime pas les colonnes obsolètes, ne change pas un type ou une longueur existante, et n'ajoute pas toujours les contraintes à une table qui existait déjà. Le script idempotent `sql/04_complements.sql` les garantit :

```bash
psql -U tp_api -d tp_rest -f sql/03_inspect_schema.sql   # inspecter tables et contraintes
psql -U tp_api -d tp_rest -f sql/04_complements.sql      # compléter si besoin (sans effet si déjà présent)
```

* `ddl-auto` vaut `none` dans `application.yml` : la mise à jour automatique n'est active **que** dans le profil `tp`. Les migrations de production sont hors périmètre.

Pour vérifier la persistance : créez un produit, arrêtez l'application (Ctrl+C), redémarrez-la, puis `GET /api/products` renvoie toujours le produit.

---

## 5. Premier ADMIN (profil `bootstrap`) et USER de test

Il n'existe ni endpoint public d'initialisation ni mot de passe par défaut. Le premier ADMIN est créé par le profil `bootstrap`, désactivé par défaut et activé **une seule fois**, localement, **en plus de `tp`**, sur **une seule instance**.

```bash
set -a; source .env; set +a
export BOOTSTRAP_ADMIN_NAME="Admin TP"
export BOOTSTRAP_ADMIN_EMAIL="admin@example.com"
printf 'Mot de passe du premier ADMIN : '; read -rs BOOTSTRAP_ADMIN_PASSWORD; export BOOTSTRAP_ADMIN_PASSWORD; echo

SPRING_PROFILES_ACTIVE=tp,bootstrap ./mvnw spring-boot:run
# Journal attendu : "Premier ADMIN créé (admin@example.com). Arrêtez l'application..."
```

Le profil applique les mêmes validations (nom, email normalisé, mot de passe de 8 à 72 caractères) et le même hachage BCrypt que les autres créations. Son comportement selon l'état de la base :

| Situation | Résultat |
|---|---|
| Aucun ADMIN, email libre | ADMIN créé |
| Un ADMIN existe déjà | **Aucun compte créé ni modifié** (message dans le journal) |
| Aucun ADMIN, mais email déjà pris (par un USER, par exemple) | **Démarrage arrêté** avec un message explicite. Le compte existant n'est ni promu ni modifié |
| Variable absente ou invalide | Démarrage arrêté. Le message indique la règle non respectée, jamais la valeur |

**Ensuite, désactivez bootstrap :** arrêtez l'application (Ctrl+C), puis retirez le profil et les variables avant de redémarrer avec `tp` seul :

```bash
unset BOOTSTRAP_ADMIN_NAME BOOTSTRAP_ADMIN_EMAIL BOOTSTRAP_ADMIN_PASSWORD
export SPRING_PROFILES_ACTIVE=tp
./mvnw spring-boot:run
```

### Créer un USER de test (inscription publique)

```bash
printf 'Mot de passe du USER de test : '; read -rs USER_PWD; echo
curl -i -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d "{\"name\":\"Awa Diop\",\"email\":\"awa.diop@example.com\",\"password\":\"$USER_PWD\"}"
# 201 Created, Location: /api/users/{id}, corps {"id":..,"name":"Awa Diop","email":"awa.diop@example.com","role":"USER"}
```

Les deux comptes peuvent aussi être créés depuis Swagger UI (section 7).

---

## 6. Routes HTTP

| Méthode | Chemin | Fonction | Accès | Succès |
|---|---|---|---|---|
| POST | `/api/auth/register` | Inscrire un compte USER | Public | 201 |
| POST | `/api/auth/login` | Authentifier et émettre un JWT | Public | 200 |
| GET | `/api/products` | Lister les produits | USER ou ADMIN | 200 |
| GET | `/api/products/{id}` | Consulter un produit | USER ou ADMIN | 200 |
| POST | `/api/products` | Créer un produit | ADMIN | 201 |
| PUT | `/api/products/{id}` | Modifier un produit | ADMIN | 200 |
| DELETE | `/api/products/{id}` | Supprimer un produit | ADMIN | 204 |
| GET | `/api/users` | Lister les utilisateurs | ADMIN | 200 |
| GET | `/api/users/{id}` | Consulter un utilisateur | ADMIN | 200 |
| POST | `/api/users` | Créer un utilisateur et son rôle | ADMIN | 201 |
| PUT | `/api/users/{id}` | Modifier un utilisateur | ADMIN | 200 |
| DELETE | `/api/users/{id}` | Supprimer un utilisateur | ADMIN | 204 |

Formats des corps :

* Réponse utilisateur : `{id, name, email, role}`.
* Réponse produit : `{id, name, description, price}`.
* Inscription : `{name, email, password}`. Un champ `role`, ou tout autre champ inconnu, entraîne 400 et aucune création.
* Création par un ADMIN : `{name, email, password, role}`.
* Modification d'un utilisateur : `{name, email, role}` plus `password` facultatif. Si `password` est omis, le hachage est conservé ; s'il vaut `null` ou est invalide, la réponse est 400 et le compte n'est pas modifié.
* Produit (POST et PUT) : `{name, price}` plus `description` facultative.
* Connexion : `{email, password}`, réponse `{accessToken, tokenType: "Bearer", expiresIn}`.

Une création renvoie l'en-tête `Location`. Une suppression renvoie 204 sans corps. Une liste vide renvoie `[]`. Un PUT sur un identifiant absent renvoie 404 et ne crée rien.

Les identifiants sont générés par PostgreSQL (`IDENTITY`). Un `id` envoyé dans un corps est refusé (400). Les réponses ne contiennent **jamais** `password` ni le hachage.

### Règles de validation

| Champ | Règle |
|---|---|
| `name` (utilisateur, produit) | Obligatoire. Espaces aux extrémités retirés **avant** le contrôle. Entre 2 et 100 caractères. La valeur nettoyée est stockée |
| `email` | Obligatoire. Espaces retirés et minuscules (`Locale.ROOT`) **avant** validation. Format valide, 254 caractères au plus. Unique (service **et** contrainte `uk_app_user_email`) |
| `password` | Obligatoire à la création. Au moins 8 et au plus 72 caractères Unicode, contrôlés séparément. Contenu conservé tel quel (espaces compris). Haché avec BCrypt |
| `role` | `USER` ou `ADMIN`, stocké par son libellé (`EnumType.STRING`). Une valeur inconnue entraîne 400 |
| `description` | Facultative, 1000 caractères au plus, jamais tronquée |
| `price` | Obligatoire, `BigDecimal` strictement positif, 2 décimales au plus **sans arrondi** (`1.230` est refusé). Stocké en `NUMERIC(12,2)` |

> Limite BCrypt : l'algorithme ne prend en compte que 72 **octets**. Un mot de passe de 72 caractères ASCII passe. En revanche, un mot de passe de 72 caractères non ASCII (accents, émojis) peut dépasser 72 octets : il est alors refusé avec un message explicite plutôt que tronqué en silence.

### Format des erreurs

```json
{"status":400,"message":"Données invalides","errors":{"price":"Le prix doit être strictement positif"},"path":"/api/products","timestamp":"2026-11-25T10:00:00Z"}
```

| Statut | Cas |
|---|---|
| 400 | Donnée invalide, rôle inconnu, identifiant mal formé (`/api/products/abc`), JSON illisible ou champ non autorisé |
| 401 | Identifiants incorrects (message générique identique), token absent, invalide, non signé ou expiré, compte supprimé |
| 403 | Token valide mais rôle insuffisant |
| 404 | Produit ou utilisateur inexistant, pour un appelant autorisé |
| 409 | Email normalisé déjà utilisé (inscription, création, modification) |

Les erreurs de Spring Security (401 et 403) utilisent le même format JSON, jamais une page HTML. Aucune réponse ne contient de mot de passe, de token, de hachage, de détail SQL ou de trace technique.

---

## 7. Swagger UI

* URL : **http://localhost:8080/swagger-ui/index.html** (`/swagger-ui.html` y redirige)
* Document OpenAPI : `http://localhost:8080/v3/api-docs`
* Ces ressources sont accessibles sans token dans le profil `tp`. Les routes métier gardent leurs règles d'accès.
* Le schéma `bearerAuth` (HTTP, `bearer`, format JWT) est appliqué aux routes produits et utilisateurs. `register` et `login` sont déclarées explicitement publiques (pas de cadenas).

### Parcours de démonstration

1. Ouvrir Swagger UI sans token. Lancer `POST /api/auth/register` : la réponse est 201 avec `"role": "USER"`.
2. Lancer `POST /api/auth/login` avec ce compte et copier `accessToken`.
3. Cliquer sur **Authorize**, coller **le JWT seul** (sans guillemets ni `Bearer`), valider puis fermer. Swagger ajoute lui-même le préfixe.
4. `GET /api/products` renvoie 200. `POST /api/products` et `GET /api/users` renvoient **403**.
5. Cliquer sur **Logout** dans Authorize, se connecter avec l'ADMIN et coller le nouveau token. Créer, consulter, modifier puis supprimer un produit, puis faire de même avec un utilisateur.
6. Retirer l'autorisation : `GET /api/products` renvoie **401**. Avec l'ADMIN, montrer une erreur de validation (`price: -1` donne 400) et un conflit d'email (création avec un email existant donne 409).

Dans la commande `curl` générée par Swagger, vérifier qu'il n'y a **qu'un seul** en-tête `Authorization: Bearer <token>`. Masquer token et mots de passe dans les captures.

---

## 8. Choix de sécurité

* **Stateless** : `SessionCreationPolicy.STATELESS`, `NullRequestCache`. Ni formulaire de connexion, ni HTTP Basic, ni logout, ni cookie.
* **CSRF désactivé.** Une attaque CSRF exploite un identifiant que le navigateur envoie **automatiquement**, comme un cookie de session. Ici, le JWT passe **uniquement** par l'en-tête `Authorization`, que le client doit ajouter lui-même, et aucun cookie d'authentification n'existe. Un site tiers ne peut donc pas faire émettre une requête authentifiée.
* **JWT** : HS256, clé d'au moins 32 octets aléatoires fournie en Base64 par `JWT_SECRET_BASE64`. Le token contient `sub` (id stable de l'utilisateur), `iat` et `exp`, sans mot de passe ni hachage. Durée : `JWT_TTL_SECONDS`, soit 900 s dans le profil `tp`. À chaque requête, l'application vérifie la signature, l'algorithme (`HS256` imposé) et l'expiration. Les tokens non signés (`alg: none`), modifiés ou mal formés sont refusés. Les tokens ne sont jamais journalisés.
* **Rôle relu en base à chaque requête** : le filtre charge le compte désigné par `sub`. Un compte supprimé donne 401. Un ADMIN rétrogradé perd ses droits dès la requête suivante, sans créer de session. Les autorités Spring Security sont `ROLE_USER` et `ROLE_ADMIN`, utilisées par `hasRole("ADMIN")`.
* **Connexion** : l'email est normalisé, puis le mot de passe reçu est comparé tel quel au hachage BCrypt. Un email inconnu et un mauvais mot de passe donnent le **même** 401. Si l'email est inconnu, un hachage factice est comparé pour égaliser les temps de réponse.
* **Limites retenues pour le TP** : pas de renouvellement (refresh token) ni de révocation. Après un changement de mot de passe, un token déjà émis **reste valide jusqu'à son expiration** (15 minutes au plus), tant que le compte existe. Ses droits suivent toutefois le rôle **actuel** en base.

---

## 9. Tests

```bash
./mvnw test      # tests unitaires (validation, JWT, règles du service) : aucune base requise
./mvnw verify    # tests unitaires + tests d'intégration *IT sur PostgreSQL
```

Les tests d'intégration utilisent la base **séparée** `tp_rest_test` (section 2.3), en profil `test`, avec la configuration de sécurité réelle. Le schéma y est recréé à chaque lancement et la clé JWT est générée aléatoirement. Variables à définir :

```bash
export TEST_DB_URL=jdbc:postgresql://localhost:5432/tp_rest_test   # valeur par défaut
export TEST_DB_USERNAME=tp_api                                      # valeur par défaut
printf 'Mot de passe tp_api : '; read -rs TEST_DB_PASSWORD; export TEST_DB_PASSWORD; echo
```

| Classe | Couverture |
|---|---|
| `DtoValidationTest` | Limites de tous les champs (2 et 100, 254 et 255, 8 et 72, 1000 et 1001, prix 0.01, 1.230...), normalisation, locale turque, caractères Unicode |
| `JwtServiceTest` | Contenu du token, expiration par horloge contrôlée, token altéré, non signé, signé avec une autre clé ou un autre algorithme, clé trop courte |
| `RequiredSettingsTest` | Refus de démarrer si une variable indispensable est absente ou vide |
| `UserServiceTest` | Rôle USER à l'inscription, BCrypt, hachage conservé si `password` est omis, `password` à null, conflits, logique bootstrap |
| `AuthIT` | Inscription (rôle USER, `role` interdit, 409 après normalisation), connexions réussies et refusées, JSON mal formé |
| `SecurityIT` | Tokens absents, altérés, non signés ou expirés (401), USER et ADMIN sur les mêmes routes (403), compte supprimé, rôle modifié avec un token déjà émis, documentation publique, absence de session et de cookie |
| `ProductIT` | CRUD complet, limites et cas invalides, 404, id mal formé (400), PUT invalide sans effet, précision du prix, écritures USER refusées sans effet |
| `UserIT` | CRUD complet, validations, 409 en création et en modification, conservation de son propre email, changement de mot de passe (nouveau accepté, ancien refusé), hachage conservé, aucune fuite de `password` ou du hachage |
| `ValidationMatrixIT` | Tableau X.3 complet sur l'inscription, POST et PUT de chaque ressource ; base inchangée après chaque refus |
| `PersistenceIT` | Doublon d'email refusé **par PostgreSQL** sans passer par le service, rôle stocké en libellé, `NUMERIC(12,2)`, contraintes et longueurs des colonnes |
| `BootstrapAdminIT` | Création du premier ADMIN, relance sans effet, email déjà pris (aucune promotion), variables manquantes |

---

## 10. Arborescence

```
src/main/java/com/groupeisi/tprest
├── config/        OpenAPI, horloge, BootstrapAdminRunner (profil bootstrap)
├── controller/    AuthController, ProductController, UserController (HTTP → services)
├── dto/           requêtes et réponses (jamais d'entité JPA exposée), ErrorResponse
├── entity/        User (table app_user), Product, Role
├── exception/     exceptions métier et GlobalExceptionHandler
├── repository/    Spring Data JPA
├── security/      SecurityConfig, JwtService, filtre JWT, réponses 401 et 403 en JSON
├── service/       règles métier (UserService, ProductService, AuthService)
└── validation/    normalisation, @ValidPassword, @MaxScale
sql/               création du rôle et des bases, inspection, compléments
```
