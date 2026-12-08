package ma.ensakhouribga.smartcampus.admin;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import ma.ensakhouribga.smartcampus.espace.Espace;
import ma.ensakhouribga.smartcampus.espace.EspaceRepository;
import ma.ensakhouribga.smartcampus.espace.StatutEspace;
import ma.ensakhouribga.smartcampus.espace.TypeEspace;
import ma.ensakhouribga.smartcampus.notification.NotificationRepository;
import ma.ensakhouribga.smartcampus.reservation.Reservation;
import ma.ensakhouribga.smartcampus.reservation.ReservationRepository;
import ma.ensakhouribga.smartcampus.signalement.CategorieSignalement;
import ma.ensakhouribga.smartcampus.signalement.Signalement;
import ma.ensakhouribga.smartcampus.signalement.SignalementRepository;
import ma.ensakhouribga.smartcampus.signalement.StatutSignalement;
import ma.ensakhouribga.smartcampus.user.Role;
import ma.ensakhouribga.smartcampus.user.User;
import ma.ensakhouribga.smartcampus.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:smartcampus-dashboard-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class TableauDeBordAdminIntegrationTest {

    private static final String PASSWORD = "motdepasse-test";
    private static final String ADMIN = "admin.dashboard@ensakh.ma";
    private static final String ETUDIANT = "etudiant.dashboard@usms.ac.ma";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private EspaceRepository espaces;

    @Autowired
    private ReservationRepository reservations;

    @Autowired
    private SignalementRepository signalements;

    @Autowired
    private NotificationRepository notifications;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User administrateur;
    private User etudiant;
    private Espace espaceActif;
    private Espace espaceDemande;
    private Espace espaceMaintenance;

    @BeforeEach
    void preparer() {
        notifications.deleteAll();
        signalements.deleteAll();
        reservations.deleteAll();
        espaces.deleteAll();
        users.deleteAll();

        String hash = passwordEncoder.encode(PASSWORD);
        administrateur = users.saveAndFlush(
                new User(ADMIN, hash, "Admin", "Dashboard", Role.ADMINISTRATEUR, true));
        etudiant = users.saveAndFlush(
                new User(ETUDIANT, hash, "Etudiant", "Dashboard", Role.ETUDIANT, true));
        espaceActif = espaces.saveAndFlush(
                new Espace("DASH-1", "Salle tableau", TypeEspace.SALLE_COURS));
        espaceDemande = espaces.saveAndFlush(
                new Espace("DASH-2", "Salle demande", TypeEspace.SALLE_COURS));
        espaceMaintenance = new Espace("DASH-3", "Salle maintenance", TypeEspace.SALLE_COURS);
        espaceMaintenance.changerStatut(StatutEspace.MAINTENANCE);
        espaces.saveAndFlush(espaceMaintenance);
    }

    @Test
    void lesCompteursReflètentLesDemandesSignalementsEtReservationsDuCampus() throws Exception {
        LocalDateTime debutDansLaSemaine = prochainJourOuvre().atTime(10, 0);
        Reservation confirmee = new Reservation(
                espaceActif, etudiant, debutDansLaSemaine, debutDansLaSemaine.plusHours(1), "Cours");
        confirmee.confirmer();
        reservations.saveAndFlush(confirmee);

        LocalDateTime debutHorsPeriode = LocalDate.now().plusDays(8).atTime(10, 0);
        Reservation horsPeriode = new Reservation(
                espaceActif, etudiant, debutHorsPeriode, debutHorsPeriode.plusHours(1), "Cours futur");
        horsPeriode.confirmer();
        reservations.saveAndFlush(horsPeriode);

        signalements.saveAndFlush(nouveauSignalement("Ouvert"));
        Signalement enCours = nouveauSignalement("En cours");
        enCours.changerStatut(StatutSignalement.EN_COURS, administrateur);
        signalements.saveAndFlush(enCours);
        Signalement resolu = nouveauSignalement("Résolu");
        resolu.changerStatut(StatutSignalement.EN_COURS, administrateur);
        resolu.changerStatut(StatutSignalement.RESOLU, administrateur);
        signalements.saveAndFlush(resolu);

        MockHttpSession sessionAdmin = connecter(ADMIN);
        mvc.perform(get("/api/admin/tableau-de-bord").session(sessionAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.demandesEnAttente", is(0)))
                .andExpect(jsonPath("$.reservationsConfirmeesProchains7Jours", is(1)))
                .andExpect(jsonPath("$.signalementsOuverts", is(2)))
                .andExpect(jsonPath("$.espacesEnMaintenance", is(1)));

        mvc.perform(post("/api/reservations").session(connecter(ETUDIANT))
                        .contentType("application/json")
                        .content("""
                                {"espaceId":%d,"debut":"%s","fin":"%s","justification":"Cours"}
                                """.formatted(
                                espaceDemande.getId(),
                                debutDansLaSemaine,
                                debutDansLaSemaine.plusHours(1))))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/admin/tableau-de-bord").session(sessionAdmin))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.demandesEnAttente", is(1)))
                                .andExpect(jsonPath("$.reservationsConfirmeesProchains7Jours", is(1)))
                                .andExpect(jsonPath("$.signalementsOuverts", is(2)))
                                .andExpect(jsonPath("$.espacesEnMaintenance", is(1)));

        mvc.perform(post("/api/signalements").session(connecter(ETUDIANT))
                        .contentType("application/json")
                        .content("""
                                {"espaceId":%d,"categorie":"MATERIEL","titre":"Projecteur",
                                 "description":"Le projecteur ne fonctionne plus"}
                                """.formatted(espaceActif.getId())))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/admin/tableau-de-bord").session(sessionAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.demandesEnAttente", is(1)))
                .andExpect(jsonPath("$.reservationsConfirmeesProchains7Jours", is(1)))
                .andExpect(jsonPath("$.signalementsOuverts", is(3)))
                .andExpect(jsonPath("$.espacesEnMaintenance", is(1)));
    }

    @Test
    void endpointReserveAuxAdministrateurs() throws Exception {
        mvc.perform(get("/api/admin/tableau-de-bord"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/tableau-de-bord").session(connecter(ETUDIANT)))
                .andExpect(status().isForbidden());
    }

    private Signalement nouveauSignalement(String titre) {
        return new Signalement(espaceActif, etudiant, CategorieSignalement.MATERIEL, titre, "Description");
    }

    private LocalDate prochainJourOuvre() {
        LocalDate date = LocalDate.now().plusDays(2);
        while (date.getDayOfWeek().getValue() == 7) {
            date = date.plusDays(1);
        }
        return date;
    }

    private MockHttpSession connecter(String email) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getRequest()
                .getSession(false);
    }
}
