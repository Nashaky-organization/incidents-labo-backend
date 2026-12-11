# Changelog

## [1.0.0] - 2026-12-11

### Corrigé
- Un incident créé ou modifié sur un poste inexistant renvoie maintenant 404. (#11)
- Le changement de statut d'un incident `FERME` est maintenant refusé (409). (#11)
- `assignerTechnicien` ne rouvre plus un incident `RESOLU`. (#11)

### Ajouté
- Tests unitaires de `IncidentService` (JUnit 5 + Mockito). (#11)
- Couverture de tests avec JaCoCo. (#12)
- Pipeline CI : build, tests, image Docker sur GHCR, Release sur tag. (#9, #13, #14)
- Dockerfile (Java 25, utilisateur non-root). (#13)

### À venir
- Réusinage des code smells, SonarCloud, Trivy.

## [1.0.1] - 2026-12-11

### Corrigé
- La modification d'un incident vérifie maintenant que le poste existe (404 sinon).

### Modifié
- L'image Docker est aussi taguée avec la version, et construite pour amd64 et arm64.