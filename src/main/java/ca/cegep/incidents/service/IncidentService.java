package ca.cegep.incidents.service;

import ca.cegep.incidents.exception.RessourceIntrouvableException;
import ca.cegep.incidents.model.Incident;
import ca.cegep.incidents.model.Poste;
import ca.cegep.incidents.repository.IncidentRepository;
import ca.cegep.incidents.repository.PosteRepository;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/** Logique métier des incidents. */
@Service
public class IncidentService {

    private static final int FACTEUR_HAUTE = 2;
    private static final int MAX_HEURES_HAUTE = 4;
    private static final int MAX_HEURES_MOYENNE = 24;
    private static final int DIVISEUR_BASSE = 2;
    private static final int MAX_HEURES_BASSE = 72;

    private final IncidentRepository repository;
    private final PosteRepository posteRepository;

    @Value("${incidents.seuil-hors-service:3}")
    private int seuilHorsService = 3;

    public IncidentService(IncidentRepository repository, PosteRepository posteRepository) {
        this.repository = repository;
        this.posteRepository = posteRepository;
    }

    public List<Incident> lister() {
        return repository.findAll();
    }

    public List<Incident> filtrer(String statut, String priorite, String recherche) {
        return repository.findAll().stream()
                .filter(i -> statut == null || statut.equals(i.getStatut()))
                .filter(i -> priorite == null || priorite.equals(i.getPriorite()))
                .filter(i -> recherche == null
                        || i.getDescription().toLowerCase().contains(recherche.toLowerCase()))
                .toList();
    }

    public Incident trouver(Long id) {
        return repository.findById(id).orElseThrow(() -> new RessourceIntrouvableException("Incident", id));
    }

    // NOTE (bogue connu, à corriger) : posteId n'est jamais validé ici contre
    // PosteRepository.
    // Un incident peut donc être créé avec un posteId qui ne correspond à aucun
    // poste existant.
    public Incident creer(String description, String priorite, Long posteId, String technicienAssigne) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("La description est obligatoire");
        }
        if (priorite == null || priorite.isBlank()) {
            throw new IllegalArgumentException("La priorité est obligatoire");
        }
        if (posteId == null) {
            throw new IllegalArgumentException("Le posteId est obligatoire");
        }
        posteRepository.findById(posteId)
                .orElseThrow(() -> new RessourceIntrouvableException("Poste", posteId));
        Incident incident = new Incident(null, description, priorite, "OUVERT", posteId,
                LocalDateTime.now(), technicienAssigne);

        repository.save(incident);

        miseHorsServiceAuto(posteId);

        return incident;
    }

    public Incident modifier(Long id, String description, String priorite, Long posteId, String technicienAssigne) {
        Incident incident = trouver(id);
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("La description est obligatoire");
        }
        if (priorite == null || priorite.isBlank()) {
            throw new IllegalArgumentException("La priorité est obligatoire");
        }
        if (posteId == null) {
            throw new IllegalArgumentException("Le posteId est obligatoire");
        }
        posteRepository.findById(posteId).orElseThrow(() -> new RessourceIntrouvableException("Poste", posteId));
        incident.setDescription(description);
        incident.setPriorite(priorite);
        incident.setPosteId(posteId);
        incident.setTechnicienAssigne(technicienAssigne);
        repository.save(incident);

        miseHorsServiceAuto(posteId);

        return incident;
    }

    public void supprimer(Long id) {
        trouver(id);
        repository.deleteById(id);
    }

    // NOTE (bogue connu, à corriger) : aucune vérification n'empêche de changer le
    // statut d'un
    // incident déjà FERME. Un incident fermé devrait rester immuable.
    public Incident changerStatut(Long id, String nouveauStatut) {
        Incident incident = trouver(id);
        if ("FERME".equals(incident.getStatut())) {
            throw new IllegalStateException("Un incident fermé ne peut plus changer de statut");
        }
        incident.setStatut(nouveauStatut);

        if ("RESOLU".equals(nouveauStatut) || "FERME".equals(nouveauStatut)) {
            if (incident.getDateResolution() == null)
                incident.setDateResolution(LocalDateTime.now());
        } else
            incident.setDateResolution(null);

        return repository.save(incident);
    }

    /**
     * Assigne un technicien à un incident et met à jour son statut.
     * Code smell volontaire (semaine 6) : Long Method — cette méthode mélange
     * validation,
     * mise en forme du nom, journalisation et transition de statut, au lieu de
     * déléguer
     * chacune de ces responsabilités à une méthode dédiée.
     */
    public Incident assignerTechnicien(Long id, String technicien) {
        Incident incident = trouver(id);

        validerNomTechnicien(technicien);
        incident.setTechnicienAssigne(mettreEnFormeNom(technicien));
        mettreAJourStatutApresAssignation(incident);
        journaliserAssignation(incident);

        return repository.save(incident);
    }

    private void validerNomTechnicien(String technicien) {
        if (technicien == null || technicien.isBlank()) {
            throw new IllegalArgumentException("Le nom du technicien est obligatoire");
        }
    }

    private String mettreEnFormeNom(String nom) {
        String nomNettoye = nom.trim();
        StringBuilder nomMisEnForme = new StringBuilder();
        for (int i = 0; i < nomNettoye.length(); i++) {
            char caractere = nomNettoye.charAt(i);
            if (i == 0) {
                nomMisEnForme.append(Character.toUpperCase(caractere));
            } else {
                nomMisEnForme.append(Character.toLowerCase(caractere));
            }
        }
        return nomMisEnForme.toString();
    }

    private void mettreAJourStatutApresAssignation(Incident incident) {
        if ("FERME".equals(incident.getStatut())) {
            throw new IllegalStateException("Impossible d'assigner un technicien à un incident fermé");
        }
        if ("OUVERT".equals(incident.getStatut())) {
            incident.setStatut("ASSIGNE");
        }
    }

    private void journaliserAssignation(Incident incident) {
        System.out.println("Technicien " + incident.getTechnicienAssigne()
                + " assigné à l'incident #" + incident.getId());
    }

    /**
     * Calcule le délai cible de résolution (en heures) selon la priorité, plafonné.
     * Deux smells volontaires (semaine 6) : nombres magiques (plafonds/facteurs
     * codés en dur)
     * et chaîne de conditions répétée sur une String (la même structure « facteur ×
     * heures,
     * plafonné » est répétée 3 fois). À réusiner avec des constantes nommées et un
     * enum Priorite
     * (voir aussi le smell Primitive Obsession documenté sur
     * {@link ca.cegep.incidents.model.Incident}).
     */
    public int calculerDelaiCibleHeures(String priorite, int heuresEcoulees) {
        int delai = 0;
        if (heuresEcoulees > 0) {
            if (priorite.equals("HAUTE")) {
                delai = heuresEcoulees * FACTEUR_HAUTE;
                if (delai > MAX_HEURES_HAUTE) {
                    delai = MAX_HEURES_HAUTE;
                }
            } else if (priorite.equals("MOYENNE")) {
                delai = heuresEcoulees;
                if (delai > MAX_HEURES_MOYENNE) {
                    delai = MAX_HEURES_MOYENNE;
                }
            } else {
                delai = heuresEcoulees / DIVISEUR_BASSE;
                if (delai > MAX_HEURES_BASSE) {
                    delai = MAX_HEURES_BASSE;
                }
            }
        }
        return delai;
    }

    private void miseHorsServiceAuto(Long posteId) {
        if (seuilHorsService <= 0)
            return;

        Poste poste = posteRepository.findById(posteId).orElse(null);
        if (poste == null || "HORS_SERVICE".equals(poste.getEtat()))
            return;

        long nbHauteNonResolus = repository.findAll().stream()
                .filter(i -> posteId.equals(i.getPosteId()))
                .filter(i -> "HAUTE".equals(i.getPriorite()))
                .filter(i -> !"RESOLU".equals(i.getStatut()) && !"FERME".equals(i.getStatut()))
                .count();

        if (nbHauteNonResolus >= seuilHorsService) {
            poste.setEtat("HORS_SERVICE");
            posteRepository.save(poste);
        }
    }

    public String exporterCsv() {
        StringBuilder csv = new StringBuilder(
                "id,description,priorite,statut,posteId,dateSignalement,technicienAssigne\n");
        for (Incident incident : repository.findAll()) {
            csv.append(champCsv(incident.getId())).append(',')
                    .append(champCsv(incident.getDescription())).append(',')
                    .append(champCsv(incident.getPriorite())).append(',')
                    .append(champCsv(incident.getStatut())).append(',')
                    .append(champCsv(incident.getPosteId())).append(',')
                    .append(champCsv(incident.getDateSignalement())).append(',')
                    .append(champCsv(incident.getTechnicienAssigne())).append('\n');
        }
        return csv.toString();
    }

    private String champCsv(Object valeur) {
        if (valeur == null) {
            return "";
        }
        return "\"" + valeur.toString().replace("\"", "\"\"") + "\"";
    }

}
