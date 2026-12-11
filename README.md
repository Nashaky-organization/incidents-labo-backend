# incidents-labo-api — Backend

API REST de signalement et de suivi des incidents sur les postes informatiques des locaux du Cégep.

## Démarrer le projet

```bash
./mvnw spring-boot:run
```

L'API démarre sur `http://localhost:8080`. La documentation interactive Swagger est disponible à
`http://localhost:8080/swagger-ui.html`.

## Lancer les tests

```bash
./mvnw test
```

## Architecture (packages)

| Package | Rôle |
|---|---|
| `model` | Entités du domaine (`Local`, `Poste`, `Incident`) |
| `repository` | Accès aux données, en mémoire (`Map`), avec données d'exemple préchargées |
| `service` | Logique métier et règles de validation |
| `controller` | Points d'entrée REST (`@RestController`) |
| `exception` | Exceptions métier et gestion centralisée des erreurs (`@RestControllerAdvice`) |

## Points d'entrée (endpoints) principaux

| Méthode | URL | Description |
|---|---|---|
| GET | `/api/locaux` | Liste des locaux |
| GET | `/api/locaux/{id}` | Détail d'un local |
| POST | `/api/locaux` | Créer un local |
| PUT | `/api/locaux/{id}` | Modifier un local |
| DELETE | `/api/locaux/{id}` | Supprimer un local |
| GET | `/api/postes?localId=` | Liste des postes (filtre optionnel par local) |
| GET | `/api/postes/{id}` | Détail d'un poste |
| POST | `/api/postes` | Créer un poste |
| PATCH | `/api/postes/{id}/etat` | Changer l'état d'un poste |
| DELETE | `/api/postes/{id}` | Supprimer un poste |
| GET | `/api/incidents` | Liste des incidents |
| GET | `/api/incidents/{id}` | Détail d'un incident |
| POST | `/api/incidents` | Signaler un incident |
| PUT | `/api/incidents/{id}` | Modifier un incident |
| PATCH | `/api/incidents/{id}/statut` | Changer le statut d'un incident |
| PATCH | `/api/incidents/{id}/assigner` | Assigner un technicien |
| DELETE | `/api/incidents/{id}` | Supprimer un incident |

## État du build

![CI](https://github.com/Nashaky-organization/incidents-labo-backend/actions/workflows/ci.yml/badge.svg)

## Modèle de données

Voir `ENONCE_PROJET.md` à la racine du projet pour le détail du modèle `Local` / `Poste` / `Incident`
et le backlog de fonctionnalités à implémenter.


## Bogues corrigés

| Bogue | Correction |
|---|---|
| Un incident pouvait être créé ou modifié sur un poste inexistant | Le service vérifie que le poste existe (404 sinon) |
| Un incident `FERME` pouvait changer de statut | Le changement est refusé (409) |
| `assignerTechnicien` rouvrait un incident `RESOLU` | Seul un incident `OUVERT` passe à `ASSIGNE` |

## Code smells identifiés (réusinage à venir)

- Magic Numbers : `calculerDelaiCibleHeures`
- Long Method : `assignerTechnicien`
- Primitive Obsession : `priorite` et `statut` en `String`

## Pipeline CI/CD

Le fichier `.github/workflows/ci.yml` contient 3 jobs :
- `build-and-test` : compilation, tests et couverture JaCoCo
- `build-and-push` : image Docker publiée sur GHCR
- `release` : Release GitHub créée sur un tag `vX.Y.Z`

## Lancer avec Docker

./mvnw -B package -DskipTests
docker build -t incidents-backend:local .
docker run -p 8080:8080 incidents-backend:local