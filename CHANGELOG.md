# Changelog

## [1.2.0] - 2026-12-13

### Ajouté
- Filtrage et recherche des incidents par statut, priorité et texte de la description (`GET /api/incidents/filtrer`). (#26)
- Export CSV des incidents (`GET /api/incidents/export`). (#27)

### Modifié
- Réusinage Magic Numbers : constantes nommées dans `calculerDelaiCibleHeures`. (#25)
- Réusinage Long Method : `assignerTechnicien` découpée en 4 méthodes. (#25)
- Tests ajoutés pour couvrir le réusinage. (#25)

## [1.1.0] - 2026-12-13

### Ajouté
- **Statistiques par local (`GET /api/locaux/{id}/stat`) :**
  - Création du DTO `StatLocalDTO` exposant `localId`, `nbIncidentOuvert`, `tempsMoyenResolution` (en minutes) et `postePlusSignalerId`.
  - Implémentation de `LocalService.getStat(Long localId)` pour agréger le nombre d'incidents ouverts, calculer le temps moyen de résolution des tickets résolus/fermés et identifier le poste le plus fréquemment signalé.
  - Exposition de l'endpoint REST `GET /api/locaux/{id}/stat` dans `LocalController` (avec gestion de l'erreur `404` si le local est introuvable).
- **Suivi de la date de résolution des incidents :**
  - Ajout du champ `dateResolution` dans l'entité `Incident`.
  - Enregistrement automatique de `dateResolution` lors du passage d'un incident au statut `RESOLU` ou `FERME` dans `IncidentService.changerStatut` (et réinitialisation en cas de réouverture).
- **Mise hors service automatique des postes :**
  - Passage automatique de l'état d'un poste `FONCTIONNEL` à `HORS_SERVICE` à la création ou modification d'un incident lorsque le poste atteint le seuil configurable (`incidents.seuil-hors-service`, par défaut `3`) d'incidents de priorité `HAUTE` non résolus.
- **Tests unitaires :**
  - Ajout des tests JUnit 5 dans `LocalServiceTest` couvrant le calcul des statistiques, les locaux sans incidents résolus et les locaux inexistants.
  - Ajout des tests dans `IncidentServiceTest` couvrant la gestion de `dateResolution`, la validation de `modifier` et le basculement automatique d'un poste vers l'état `HORS_SERVICE`.
- **CI/CD et déploiement :**
  - Analyse statique SonarCloud dans le pipeline CI. (#21)
  - Scan de vulnérabilités Trivy de l'image Docker, qui bloque le pipeline si une faille HIGH ou CRITICAL est trouvée. (#21)
  - Mise à jour du job `kube_config` après chaque publication d'image. (#19)

### Corrigé
- La modification d'un incident vérifie maintenant que le poste existe (404 sinon).

### Sécurité
- Versions corrigées de Jackson, Tomcat et Spring Framework, signalées par Trivy. (#21)
- Mise à jour des paquets Alpine dans l'image Docker. (#21)

## [1.0.1] - 2026-12-11

### Modifié
- L'image Docker est aussi taguée avec la version, et construite pour amd64 et arm64.

## [1.0.0] - 2026-12-11

### Corrigé
- Un incident créé sur un poste inexistant renvoie maintenant 404. (#11)
- Le changement de statut d'un incident `FERME` est maintenant refusé (409). (#11)
- `assignerTechnicien` ne rouvre plus un incident `RESOLU`. (#11)

### Ajouté
- Tests unitaires de `IncidentService` (JUnit 5 + Mockito). (#11)
- Couverture de tests avec JaCoCo. (#12)
- Pipeline CI : build, tests, image Docker sur GHCR, Release sur tag. (#9, #13, #14)
- Dockerfile (Java 25, utilisateur non-root). (#13)