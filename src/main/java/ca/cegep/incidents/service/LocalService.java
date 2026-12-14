package ca.cegep.incidents.service;

import ca.cegep.incidents.exception.RessourceIntrouvableException;
import ca.cegep.incidents.model.Incident;
import ca.cegep.incidents.model.Local;
import ca.cegep.incidents.model.Poste;
import ca.cegep.incidents.model.StatLocalDTO;
import ca.cegep.incidents.repository.IncidentRepository;
import ca.cegep.incidents.repository.LocalRepository;
import ca.cegep.incidents.repository.PosteRepository;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.time.ZoneId;

/** Logique métier des locaux. */
@Service
public class LocalService {

    private final LocalRepository repository;
    private final PosteRepository posteRepository;
    private final IncidentRepository incidentRepository;

    public LocalService(LocalRepository repository, PosteRepository posteRepository,
            IncidentRepository incidentRepository) {
        this.repository = repository;
        this.posteRepository = posteRepository;
        this.incidentRepository = incidentRepository;
    }

    public List<Local> lister() {
        return repository.findAll();
    }

    public Local trouver(Long id) {
        return repository.findById(id).orElseThrow(() -> new RessourceIntrouvableException("Local", id));
    }

    public Local creer(String nom, String batiment) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du local est obligatoire");
        }
        Local local = new Local(null, nom, batiment);
        return repository.save(local);
    }

    public Local modifier(Long id, String nom, String batiment) {
        Local local = trouver(id);
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du local est obligatoire");
        }
        local.setNom(nom);
        local.setBatiment(batiment);
        return repository.save(local);
    }

    public void supprimer(Long id) {
        trouver(id);
        repository.deleteById(id);
    }

    public StatLocalDTO getStat(Long localId) {
        trouver(localId);

        List<Long> postes = posteRepository.findByLocalId(localId).stream().map(Poste::getId).toList();
        List<Incident> incidents = incidentRepository.findAll().stream().filter(i -> postes.contains(i.getPosteId()))
                .toList();

        Long nbIncidentsOuvert = incidents.stream()
                .filter(i -> !"RESOLU".equals(i.getStatut()) && !"FERME".equals(i.getStatut())).count();
        Double tempsMoyen = calculerMoyen(incidents);
        Long postePlusSignaleId = trouverIdPostePlusSignale(incidents);

        return new StatLocalDTO(localId, nbIncidentsOuvert, tempsMoyen, postePlusSignaleId);
    }

    private Double calculerMoyen(List<Incident> incidents) {
        List<Incident> incidentsClean = incidents.stream()
                .filter(i -> i.getDateSignalement() != null && i.getDateResolution() != null).toList();
        double total = 0.0;

        if (incidentsClean.isEmpty())
            return null;

        for (Incident incident : incidentsClean) {
            total += Duration.between(
                    incident.getDateSignalement().atZone(ZoneId.systemDefault()),
                    incident.getDateResolution().atZone(ZoneId.systemDefault())).toMinutes();
        }

        return (double) Math.round(total / incidentsClean.size());
    }

    private Long trouverIdPostePlusSignale(List<Incident> incidents) {
        if (incidents.isEmpty())
            return null;

        Map<Long, Long> compteurParPoste = new HashMap<>();
        for (Incident incident : incidents) {
            compteurParPoste.merge(incident.getPosteId(), 1L, Long::sum);
        }

        Long posteId = null;
        long maxCount = 0;
        for (Map.Entry<Long, Long> entry : compteurParPoste.entrySet()) {
            if (entry.getValue() > maxCount) {
                posteId = entry.getKey();
                maxCount = entry.getValue();
            }
        }

        return posteId;
    }
}
