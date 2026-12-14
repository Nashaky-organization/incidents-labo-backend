# incidents-labo-backend

API REST Spring Boot (Java 25, architecture MVC) de signalement et de suivi des incidents sur les postes informatiques des locaux du Cégep. Elle est consommée par l'interface React du dépôt [`incidents-labo-frontend`](https://github.com/Nashaky-organization/incidents-labo-frontend.git).

![Backend CI](https://github.com/Nashaky-organization/incidents-labo-backend/actions/workflows/ci.yml/badge.svg)
[![Quality gate status](https://sonarcloud.io/api/project_badges/measure?project=Nashaky-organization_incidents-labo-backend&metric=alert_status&token=b2d00dea51db554c45e4c3eb5e2c51d1f3eab055)](https://sonarcloud.io/summary/new_code?id=Nashaky-organization_incidents-labo-backend)

## Démarrer le projet

```bash
./mvnw spring-boot:run
```

L'API démarre sur `http://localhost:8080`. La documentation interactive Swagger est disponible à `http://localhost:8080/swagger-ui.html`. Les données sont stockées en mémoire, avec des locaux, postes et incidents d'exemple préchargés au démarrage.

## Tests, couverture et build

```bash
# Exécuter les tests unitaires (JUnit 5 + Mockito) et générer le rapport
# de couverture JaCoCo dans target/site/jacoco/index.html
./mvnw test

# Construire le jar dans target/
./mvnw -B package -DskipTests
```

## Architecture

| Package | Rôle |
|---|---|
| `controller` | Points d'entrée REST (`@RestController`) : reçoivent la requête et appellent le service |
| `service` | Logique métier et règles de validation |
| `repository` | Accès aux données, en mémoire (`Map`) |
| `model` | Entités du domaine (`Local`, `Poste`, `Incident`) et DTO (`StatLocalDTO`) |
| `exception` | Exceptions métier et gestion centralisée des erreurs (`@RestControllerAdvice`) : 404, 400 et 409 |

Les tests sont dans `src/test/java` : `IncidentServiceTest`, `LocalServiceTest` et `IncidentRepositoryTest`.

## Points d'entrée (endpoints)

| Méthode | URL | Description |
|---|---|---|
| GET | `/api/locaux` | Liste des locaux |
| GET | `/api/locaux/{id}` | Détail d'un local |
| GET | `/api/locaux/{id}/stat` | Statistiques d'un local |
| POST | `/api/locaux` | Créer un local |
| PUT | `/api/locaux/{id}` | Modifier un local |
| DELETE | `/api/locaux/{id}` | Supprimer un local |
| GET | `/api/postes?localId=` | Liste des postes (filtre optionnel par local) |
| GET | `/api/postes/{id}` | Détail d'un poste |
| POST | `/api/postes` | Créer un poste |
| PATCH | `/api/postes/{id}/etat` | Changer l'état d'un poste |
| DELETE | `/api/postes/{id}` | Supprimer un poste |
| GET | `/api/incidents` | Liste des incidents |
| GET | `/api/incidents/filtrer?statut=&priorite=&recherche=` | Filtrer et rechercher les incidents |
| GET | `/api/incidents/export` | Exporter les incidents en CSV |
| GET | `/api/incidents/{id}` | Détail d'un incident |
| GET | `/api/incidents/{id}/delai-cible?heuresEcoulees=` | Délai cible de résolution |
| POST | `/api/incidents` | Signaler un incident |
| PUT | `/api/incidents/{id}` | Modifier un incident |
| PATCH | `/api/incidents/{id}/statut` | Changer le statut d'un incident |
| PATCH | `/api/incidents/{id}/assigner` | Assigner un technicien |
| DELETE | `/api/incidents/{id}` | Supprimer un incident |

## Bogues corrigés

| Bogue | Correction |
|---|---|
| Un incident pouvait être créé ou modifié sur un poste inexistant | Le service vérifie que le poste existe (404 sinon) |
| Un incident `FERME` pouvait changer de statut | Le changement est refusé (409) |
| `assignerTechnicien` rouvrait un incident `RESOLU` | Seul un incident `OUVERT` passe à `ASSIGNE` |

## Code smells réusinés

| Smell | Réusinage | Preuve que le comportement est préservé |
|---|---|---|
| Magic Numbers dans `calculerDelaiCibleHeures` | Constantes nommées (`MAX_HEURES_HAUTE`, etc.) | Tests des 3 priorités |
| Long Method dans `assignerTechnicien` | Extract Method : 4 méthodes (validation, mise en forme du nom, statut, journalisation) | Tests d'assignation |

Smell identifié mais non réusiné : Primitive Obsession (`priorite` et `statut` en `String`).

## Fonctionnalités ajoutées (backlog)

| # | Fonctionnalité | Route | Version |
|---|---|---|---|
| 4 | Statistiques par local | `GET /api/locaux/{id}/stat` | 1.1.0 |
| 5 | Mise hors service automatique d'un poste | automatique à la création ou à la modification d'un incident | 1.1.0 |
| 3 | Filtrage et recherche des incidents | `GET /api/incidents/filtrer` | 1.2.0 |
| 6 | Export CSV des incidents | `GET /api/incidents/export` | 1.2.0 |

Chaque fonctionnalité est un ajout compatible, donc une version MINEURE en SemVer.

## Déploiement Docker & GitOps (GHCR / AKS)

Le pipeline `.github/workflows/ci.yml` contient 4 jobs :
1. `build-and-test` : compilation, tests, couverture JaCoCo et analyse `SonarCloud`.
2. `build-and-push` : image Docker scannée par `Trivy` (le pipeline bloque si une faille HIGH ou CRITICAL est trouvée), puis publiée en multi-architecture (`linux/amd64` et `linux/arm64`) sur GitHub Container Registry.
3. `release` : création d'une Release GitHub sur un tag `v*.*.*`.
4. `update-kube-config` : sur un tag, met à jour le tag d'image dans le dépôt GitOps [`incidents-labo-kube_config`](https://github.com/Nashaky-organization/incidents-labo-kube_config) pour déclencher le déploiement sur Azure Kubernetes Service (AKS).

Exécution manuelle du conteneur :

```bash
docker pull ghcr.io/nashaky-organization/incidents-labo-backend:latest
docker run -d -p 8080:8080 ghcr.io/nashaky-organization/incidents-labo-backend:latest
```

Construction locale de l'image :

```bash
./mvnw -B package -DskipTests
docker build -t incidents-backend:local .
docker run -p 8080:8080 incidents-backend:local
```
