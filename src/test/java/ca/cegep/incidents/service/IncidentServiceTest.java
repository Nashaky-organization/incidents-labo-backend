package ca.cegep.incidents.service;

import ca.cegep.incidents.repository.IncidentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ca.cegep.incidents.exception.RessourceIntrouvableException;
import ca.cegep.incidents.model.Incident;
import ca.cegep.incidents.model.Poste;
import ca.cegep.incidents.repository.PosteRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Squelettes de tests à compléter (voir ENONCE_PROJET.md).
 * Implémentez les 3 tests ci-dessous : 1 simple (sans mock), 1 sur une
 * exception
 * (assertThrows), 1 avec mock (Mockito, vérifiez les interactions avec
 * verify(...)).
 */
@ExtendWith(MockitoExtension.class)
class IncidentServiceTest {

    @Mock
    private IncidentRepository repository;

    @Mock
    private PosteRepository posteRepository;

    @Test
    // @Disabled("À implémenter : calculerDelaiCibleHeures HAUTE avec plafond (4h)")
    void calculerDelaiCibleHeures_prioriteHaute_estPlafonneA4Heures() {
        // Arrange : service sans dépendance à mocker pour ce test
        IncidentService service = new IncidentService(repository, posteRepository);
        // Act : appeler calculerDelaiCibleHeures("HAUTE", ...) avec une valeur qui
        // dépasse le plafond
        int delai = service.calculerDelaiCibleHeures("HAUTE", 10);
        // Assert : le résultat ne doit jamais dépasser 4
        assertEquals(4, delai);
    }

    @Test
    // @Disabled("À implémenter : changerStatut sur un incident déjà FERME doit
    // lever une exception (bogue à corriger avant ce test)")
    void changerStatut_incidentDejaFerme_lanceIllegalStateException() {
        // Arrange : mock repository.findById(...) retournant un incident avec statut
        // FERME
        IncidentService service = new IncidentService(repository, posteRepository);
        Incident ferme = new Incident(1L, "Écran noir", "HAUTE", "FERME", 1L, LocalDateTime.now(), null);
        when(repository.findById(1L)).thenReturn(Optional.of(ferme));
        // Act + Assert : assertThrows(IllegalStateException.class, () -> ...)
        assertThrows(IllegalStateException.class, () -> service.changerStatut(1L, "OUVERT"));
        verify(repository, never()).save(any());
        // Vérifiez aussi que repository.save(...) n'est jamais appelé
        // (verify(repository, never())...)
    }

    @Test
    // @Disabled("À implémenter : creer() doit enregistrer l'incident via le
    // repository (mock)")
    void creer_incidentValide_estSauvegardeParLeRepository() {
        // Arrange : when(repository.save(any())).thenAnswer(...) pour retourner
        // l'argument
        IncidentService service = new IncidentService(repository, posteRepository);
        when(posteRepository.findById(1L)).thenReturn(Optional.of(new Poste(1L, "Poste 1", "FONCTIONNEL", 1L)));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        // Act : service.creer(...)
        service.creer("Souris brisée", "BASSE", 1L, null);

        // Assert : verify(repository).save(any())
        verify(repository).save(any());
    }

    @Test
    void creer_posteInexistant_lanceRessourceIntrouvableException() {
        // Arrange : le poste 99 n'existe pas
        IncidentService service = new IncidentService(repository, posteRepository);
        when(posteRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert : la création doit être refusée
        assertThrows(RessourceIntrouvableException.class,
                () -> service.creer("Écran noir", "HAUTE", 99L, null));

        // Assert : rien n'a été sauvegardé
        verify(repository, never()).save(any());
    }

    @Test
    void assignerTechnicien_incidentResolu_garderStatutResolu() {
        // Arrange : un incident déjà RESOLU
        IncidentService service = new IncidentService(repository, posteRepository);
        Incident resolu = new Incident(1L, "Souris", "BASSE", "RESOLU", 1L, LocalDateTime.now(), null);
        when(repository.findById(1L)).thenReturn(Optional.of(resolu));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        // Act : on assigne une technicienne
        Incident resultat = service.assignerTechnicien(1L, "julie");

        // Assert : le statut n'a pas changé, mais la technicienne est bien assignée
        assertEquals("RESOLU", resultat.getStatut());
        assertEquals("Julie", resultat.getTechnicienAssigne());
    }

    @Test
    void changerStatut_versResolu_enregistreDateResolution() {
        IncidentService service = new IncidentService(repository, posteRepository);
        Incident ouvert = new Incident(1L, "Écran noir", "HAUTE", "OUVERT", 1L, LocalDateTime.now().minusMinutes(20), "Julie");
        when(repository.findById(1L)).thenReturn(Optional.of(ouvert));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Incident resultat = service.changerStatut(1L, "RESOLU");

        assertEquals("RESOLU", resultat.getStatut());
        assertNotNull(resultat.getDateResolution());
    }

    @Test
    void changerStatut_versEnCoursApresResolu_reinitialiseDateResolution() {
        IncidentService service = new IncidentService(repository, posteRepository);
        Incident resolu = new Incident(1L, "Écran noir", "HAUTE", "RESOLU", 1L, LocalDateTime.now().minusMinutes(20), "Julie");
        resolu.setDateResolution(LocalDateTime.now());
        when(repository.findById(1L)).thenReturn(Optional.of(resolu));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Incident resultat = service.changerStatut(1L, "EN_COURS");

        assertEquals("EN_COURS", resultat.getStatut());
        assertNull(resultat.getDateResolution());
    }

    @Test
    void creer_troisIncidentsHauteNonResolus_passeLePosteHorsService() {
        IncidentService service = new IncidentService(repository, posteRepository);
        Poste poste = new Poste(1L, "Poste 1", "FONCTIONNEL", 1L);
        when(posteRepository.findById(1L)).thenReturn(Optional.of(poste));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        LocalDateTime maintenant = LocalDateTime.now();
        when(repository.findAll()).thenReturn(java.util.List.of(
                new Incident(1L, "Panne 1", "HAUTE", "OUVERT", 1L, maintenant, null),
                new Incident(2L, "Panne 2", "HAUTE", "ASSIGNE", 1L, maintenant, "Julie"),
                new Incident(3L, "Panne 3", "HAUTE", "OUVERT", 1L, maintenant, null)
        ));

        service.creer("Panne 3", "HAUTE", 1L, null);

        assertEquals("HORS_SERVICE", poste.getEtat());
        verify(posteRepository).save(poste);
    }

    @Test
    void changerStatut_versFerme_enregistreDateResolution() {
        IncidentService service = new IncidentService(repository, posteRepository);
        Incident ouvert = new Incident(1L, "Écran noir", "HAUTE", "OUVERT", 1L, LocalDateTime.now().minusMinutes(20), "Julie");
        when(repository.findById(1L)).thenReturn(Optional.of(ouvert));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Incident resultat = service.changerStatut(1L, "FERME");

        assertEquals("FERME", resultat.getStatut());
        assertNotNull(resultat.getDateResolution());
    }

    @Test
    void modifier_atteintSeuilHauteNonResolus_passeLePosteHorsService() {
        IncidentService service = new IncidentService(repository, posteRepository);
        Incident existant = new Incident(1L, "Ancienne panne", "BASSE", "OUVERT", 1L, LocalDateTime.now(), null);
        Poste poste = new Poste(1L, "Poste 1", "FONCTIONNEL", 1L);

        when(repository.findById(1L)).thenReturn(Optional.of(existant));
        when(posteRepository.findById(1L)).thenReturn(Optional.of(poste));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        LocalDateTime maintenant = LocalDateTime.now();
        when(repository.findAll()).thenReturn(java.util.List.of(
                existant,
                new Incident(2L, "Panne 2", "HAUTE", "ASSIGNE", 1L, maintenant, "Julie"),
                new Incident(3L, "Panne 3", "HAUTE", "OUVERT", 1L, maintenant, null),
                new Incident(4L, "Panne ignorée", "BASSE", "OUVERT", 1L, maintenant, null),
                new Incident(5L, "Panne résolue", "HAUTE", "RESOLU", 1L, maintenant, "Julie")
        ));

        Incident resultat = service.modifier(1L, "Panne critique", "HAUTE", 1L, "Marc");

        assertEquals("Panne critique", resultat.getDescription());
        assertEquals("HORS_SERVICE", poste.getEtat());
        verify(posteRepository).save(poste);
    }

    @Test
    void creer_posteDejaHorsService_neSauvegardePasLePoste() {
        IncidentService service = new IncidentService(repository, posteRepository);
        Poste posteDejaHS = new Poste(1L, "Poste 1", "HORS_SERVICE", 1L);
        when(posteRepository.findById(1L)).thenReturn(Optional.of(posteDejaHS));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.creer("Nouvelle panne", "HAUTE", 1L, null);

        verify(posteRepository, never()).save(any());
    }

        @Test
    void calculerDelaiCibleHeures_prioriteMoyenne_estPlafonneA24Heures() {
        IncidentService service = new IncidentService(repository, posteRepository);
        assertEquals(10, service.calculerDelaiCibleHeures("MOYENNE", 10));
        assertEquals(24, service.calculerDelaiCibleHeures("MOYENNE", 100));
    }

    @Test
    void calculerDelaiCibleHeures_prioriteBasse_estPlafonneA72Heures() {
        IncidentService service = new IncidentService(repository, posteRepository);
        assertEquals(5, service.calculerDelaiCibleHeures("BASSE", 10));
        assertEquals(72, service.calculerDelaiCibleHeures("BASSE", 1000));
    }

    @Test
    void assignerTechnicien_nomVide_lanceIllegalArgumentException() {
        IncidentService service = new IncidentService(repository, posteRepository);
        Incident ouvert = new Incident(1L, "Souris", "BASSE", "OUVERT", 1L, LocalDateTime.now(), null);
        when(repository.findById(1L)).thenReturn(Optional.of(ouvert));

        assertThrows(IllegalArgumentException.class, () -> service.assignerTechnicien(1L, "  "));
        verify(repository, never()).save(any());
    }

    @Test
    void assignerTechnicien_incidentFerme_lanceIllegalStateException() {
        IncidentService service = new IncidentService(repository, posteRepository);
        Incident ferme = new Incident(1L, "Souris", "BASSE", "FERME", 1L, LocalDateTime.now(), null);
        when(repository.findById(1L)).thenReturn(Optional.of(ferme));

        assertThrows(IllegalStateException.class, () -> service.assignerTechnicien(1L, "julie"));
        verify(repository, never()).save(any());
    }

    @Test
    void assignerTechnicien_incidentOuvert_devientAssigne() {
        IncidentService service = new IncidentService(repository, posteRepository);
        Incident ouvert = new Incident(1L, "Souris", "BASSE", "OUVERT", 1L, LocalDateTime.now(), null);
        when(repository.findById(1L)).thenReturn(Optional.of(ouvert));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Incident resultat = service.assignerTechnicien(1L, "  jULIE ");

        assertEquals("ASSIGNE", resultat.getStatut());
        assertEquals("Julie", resultat.getTechnicienAssigne());
    }

        private java.util.List<Incident> troisIncidents() {
        LocalDateTime maintenant = LocalDateTime.now();
        return java.util.List.of(
                new Incident(1L, "Écran noir", "HAUTE", "OUVERT", 1L, maintenant, null),
                new Incident(2L, "Souris brisée", "BASSE", "OUVERT", 1L, maintenant, null),
                new Incident(3L, "Clavier", "HAUTE", "RESOLU", 1L, maintenant, "Julie"));
    }

    @Test
    void filtrer_parStatut_retourneSeulementCeStatut() {
        IncidentService service = new IncidentService(repository, posteRepository);
        when(repository.findAll()).thenReturn(troisIncidents());

        assertEquals(2, service.filtrer("OUVERT", null, null).size());
    }

    @Test
    void filtrer_parPriorite_retourneSeulementCettePriorite() {
        IncidentService service = new IncidentService(repository, posteRepository);
        when(repository.findAll()).thenReturn(troisIncidents());

        assertEquals(2, service.filtrer(null, "HAUTE", null).size());
    }

    @Test
    void filtrer_statutEtPriorite_retourneLIntersection() {
        IncidentService service = new IncidentService(repository, posteRepository);
        when(repository.findAll()).thenReturn(troisIncidents());

        java.util.List<Incident> resultat = service.filtrer("OUVERT", "HAUTE", null);

        assertEquals(1, resultat.size());
        assertEquals(1L, resultat.get(0).getId());
    }

    @Test
    void filtrer_parRecherche_ignoreLesMajuscules() {
        IncidentService service = new IncidentService(repository, posteRepository);
        when(repository.findAll()).thenReturn(troisIncidents());

        java.util.List<Incident> resultat = service.filtrer(null, null, "SOURIS");

        assertEquals(1, resultat.size());
        assertEquals(2L, resultat.get(0).getId());
    }

    @Test
    void exporterCsv_contientEnTeteEtUneLigneParIncident() {
        IncidentService service = new IncidentService(repository, posteRepository);
        when(repository.findAll()).thenReturn(troisIncidents());

        String[] lignes = service.exporterCsv().split("\n");

        assertEquals(4, lignes.length);
        assertEquals("id,description,priorite,statut,posteId,dateSignalement,technicienAssigne", lignes[0]);
        assertTrue(lignes[2].startsWith("\"2\",\"Souris brisée\",\"BASSE\",\"OUVERT\""));
        assertTrue(lignes[1].endsWith(","));
        assertTrue(lignes[3].endsWith("\"Julie\""));
    }

    @Test
    void exporterCsv_descriptionAvecGuillemets_estEchappee() {
        IncidentService service = new IncidentService(repository, posteRepository);
        Incident incident = new Incident(1L, "Écran \"bleu\", clignote", "HAUTE", "OUVERT", 1L, LocalDateTime.now(), null);
        when(repository.findAll()).thenReturn(java.util.List.of(incident));

        String csv = service.exporterCsv();

        assertTrue(csv.contains("\"Écran \"\"bleu\"\", clignote\""));
    }
}
