package ca.cegep.incidents.service;

import ca.cegep.incidents.exception.RessourceIntrouvableException;
import ca.cegep.incidents.model.Incident;
import ca.cegep.incidents.model.Local;
import ca.cegep.incidents.model.Poste;
import ca.cegep.incidents.model.StatLocalDTO;
import ca.cegep.incidents.repository.IncidentRepository;
import ca.cegep.incidents.repository.LocalRepository;
import ca.cegep.incidents.repository.PosteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LocalServiceTest {

    @Mock
    private LocalRepository localRepository;

    @Mock
    private PosteRepository posteRepository;

    @Mock
    private IncidentRepository incidentRepository;

    @InjectMocks
    private LocalService service;

    @Test
    void getStat_localInexistant_lanceRessourceIntrouvableException() {
        when(localRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RessourceIntrouvableException.class, () -> service.getStat(99L));
    }

    @Test
    void getStat_avecIncidentsOuvertsEtResolus_calculeToutesLesStatistiques() {
        // Arrange : Local 1 possède les postes 10 et 20
        when(localRepository.findById(1L)).thenReturn(Optional.of(new Local(1L, "S-021", "S")));
        when(posteRepository.findByLocalId(1L)).thenReturn(List.of(
                new Poste(10L, "Poste 1", "FONCTIONNEL", 1L),
                new Poste(20L, "Poste 2", "FONCTIONNEL", 1L)
        ));

        LocalDateTime base = LocalDateTime.of(2026, 12, 13, 10, 0);

        // Incident 1 : poste 10, RESOLU en 30 min
        Incident incident1 = new Incident(1L, "Écran", "HAUTE", "RESOLU", 10L, base, "Julie");
        incident1.setDateResolution(base.plusMinutes(30));

        // Incident 2 : poste 10, FERME en 90 min (moyenne avec incident1 = 60.0 min)
        Incident incident2 = new Incident(2L, "Clavier", "BASSE", "FERME", 10L, base, "Julie");
        incident2.setDateResolution(base.plusMinutes(90));

        // Incident 3 : poste 20, OUVERT (non résolu)
        Incident inc3 = new Incident(3L, "Souris", "MOYENNE", "OUVERT", 20L, base, null);

        // Incident 4 : poste 99 d'un autre local (doit être ignoré)
        Incident incAutreLocal = new Incident(4L, "Autre", "HAUTE", "OUVERT", 99L, base, null);

        when(incidentRepository.findAll()).thenReturn(List.of(incident1, incident2, inc3, incAutreLocal));

        // Act
        StatLocalDTO stats = service.getStat(1L);

        // Assert
        assertEquals(1L, stats.localId());
        assertEquals(1L, stats.nbIncidentOuvert());
        assertEquals(60.0, stats.tempsMoyenResolution());
        assertEquals(10L, stats.postePlusSignalerId());
    }

    @Test
    void getStat_aucunIncidentResolu_tempsMoyenEstNull() {
        // Arrange
        when(localRepository.findById(1L)).thenReturn(Optional.of(new Local(1L, "S-021", "S")));
        when(posteRepository.findByLocalId(1L)).thenReturn(List.of(
                new Poste(10L, "Poste 1", "FONCTIONNEL", 1L)
        ));
        Incident ouvert = new Incident(1L, "Réseau", "HAUTE", "ASSIGNE", 10L, LocalDateTime.now(), "Marc");
        when(incidentRepository.findAll()).thenReturn(List.of(ouvert));

        // Act
        StatLocalDTO stats = service.getStat(1L);

        // Assert
        assertEquals(1L, stats.nbIncidentOuvert());
        assertNull(stats.tempsMoyenResolution());
        assertEquals(10L, stats.postePlusSignalerId());
    }

    @Test
    void getStat_localSansIncident_retourneZerosEtNulls() {
        // Arrange
        when(localRepository.findById(2L)).thenReturn(Optional.of(new Local(2L, "S-028", "S")));
        when(posteRepository.findByLocalId(2L)).thenReturn(List.of(
                new Poste(30L, "Poste 1", "FONCTIONNEL", 2L)
        ));
        when(incidentRepository.findAll()).thenReturn(List.of());

        // Act
        StatLocalDTO stats = service.getStat(2L);

        // Assert
        assertEquals(2L, stats.localId());
        assertEquals(0L, stats.nbIncidentOuvert());
        assertNull(stats.tempsMoyenResolution());
        assertNull(stats.postePlusSignalerId());
    }
}