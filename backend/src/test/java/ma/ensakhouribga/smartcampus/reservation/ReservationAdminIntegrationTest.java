package ma.ensakhouribga.smartcampus.reservation;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.DayOfWeek;
import ma.ensakhouribga.smartcampus.blocage.BlocageRepository;
import ma.ensakhouribga.smartcampus.espace.Espace;
import ma.ensakhouribga.smartcampus.espace.EspaceRepository;
import ma.ensakhouribga.smartcampus.espace.StatutEspace;
import ma.ensakhouribga.smartcampus.espace.TypeEspace;
import ma.ensakhouribga.smartcampus.notification.NotificationRepository;
import ma.ensakhouribga.smartcampus.notification.TypeObjet;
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
        "spring.datasource.url=jdbc:h2:mem:smartcampus-reservation-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class ReservationAdminIntegrationTest {

    private static final String PASSWORD = "motdepasse-test";
    private static final String ADMIN = "admin.reservation@ensakh.ma";
    private static final String ETUDIANT = "etudiant.reservation@usms.ac.ma";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private EspaceRepository espaces;

    @Autowired
    private BlocageRepository blocages;

    @Autowired
    private ReservationRepository reservations;

    @Autowired
    private NotificationRepository notifications;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Espace espace;
    private LocalDateTime debut;
    private LocalDateTime fin;

    @BeforeEach
    void preparer() {
        notifications.deleteAll();
        reservations.deleteAll();
        blocages.deleteAll();
        espaces.deleteAll();
        users.deleteAll();

        String hash = passwordEncoder.encode(PASSWORD);
        users.save(new User(ADMIN, hash, "Admin", "Reservation", Role.ADMINISTRATEUR, true));
        users.save(new User(ETUDIANT, hash, "Etudiant", "Reservation", Role.ETUDIANT, true));
        espace = espaces.saveAndFlush(new Espace("RESERVATION-TEST", "Salle reservation", TypeEspace.SALLE_COURS));
        LocalDate date = LocalDate.now().plusDays(4);
        while (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        debut = LocalDateTime.of(date, LocalTime.of(10, 0));
        fin = debut.plusHours(1);
    }

    @Test
    void blocageAnnuleEtNotifieLesReservationsConfirmeesEtResteVisibleDansLesDisponibilites() throws Exception {
        MockHttpSession etudiant = connecter(ETUDIANT);
        MockHttpSession admin = connecter(ADMIN);
        mvc.perform(post("/api/reservations").session(etudiant)
                        .contentType("application/json")
                        .content("""
                                {"espaceId":%d,"debut":"%s","fin":"%s","justification":"Cours"}
                                """.formatted(espace.getId(), debut, fin)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"));
        Reservation demande = reservations.findAll().get(0);

        mvc.perform(get("/api/admin/espaces/" + espace.getId() + "/demandes-reservation")
                        .session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(patch("/api/admin/reservations/" + demande.getId() + "/statut").session(admin)
                        .contentType("application/json")
                        .content("""
                                {"statut":"CONFIRMEE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("CONFIRMEE"));
        mvc.perform(get("/api/admin/espaces/" + espace.getId() + "/demandes-reservation")
                        .session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        String periode = "?debut=" + debut + "&fin=" + fin;
        mvc.perform(get("/api/admin/espaces/" + espace.getId() + "/reservations-confirmees" + periode)
                        .session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].demandeurEmail").value(ETUDIANT));

        mvc.perform(post("/api/admin/espaces/" + espace.getId() + "/blocages").session(admin)
                        .contentType("application/json")
                        .content("""
                                {"debut":"%s","fin":"%s","motif":"Travaux"}
                                """.formatted(debut, fin)))
                .andExpect(status().isCreated());

        Reservation annulee = reservations.findById(demande.getId()).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(StatutReservation.ANNULEE, annulee.getStatut());
        org.junit.jupiter.api.Assertions.assertEquals("salle bloquée", annulee.getRaisonAnnulation());
        org.junit.jupiter.api.Assertions.assertNotNull(annulee.getAnnuleeLe());
        // Admin : nouvelle demande ; étudiant : demande confirmée (SC-22 + SC-139), puis salle bloquée.
        org.junit.jupiter.api.Assertions.assertEquals(3, notifications.count());
        User utilisateur = users.findByEmail(ETUDIANT).orElseThrow();
        var notification = notifications.findByUtilisateurIdOrderByCreeLeDesc(utilisateur.getId()).get(0);
        org.junit.jupiter.api.Assertions.assertEquals(TypeObjet.RESERVATION, notification.getTypeObjet());
        org.junit.jupiter.api.Assertions.assertEquals(demande.getId(), notification.getObjetId());
        org.junit.jupiter.api.Assertions.assertTrue(notification.getMessage().contains("salle est bloquée"));

        mvc.perform(get("/api/espaces/" + espace.getId() + "/disponibilites" + periode).session(etudiant))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].type").value("BLOQUE"));

        mvc.perform(post("/api/reservations").session(etudiant)
                        .contentType("application/json")
                        .content("""
                                {"espaceId":%d,"debut":"%s","fin":"%s","justification":"Cours"}
                                """.formatted(espace.getId(), debut, fin)))
                .andExpect(status().isConflict());
    }

    @Test
    void uneSalleEnMaintenanceRefuseLesNouvellesDemandesEtLesRoutesAdminSontProtegees() throws Exception {
        Espace espaceEnMaintenance = espaces.findById(espace.getId()).orElseThrow();
        espaceEnMaintenance.changerStatut(StatutEspace.MAINTENANCE);
        espaces.saveAndFlush(espaceEnMaintenance);

        mvc.perform(post("/api/reservations").session(connecter(ETUDIANT))
                        .contentType("application/json")
                        .content("""
                                {"espaceId":%d,"debut":"%s","fin":"%s","justification":"Cours"}
                                """.formatted(espace.getId(), debut, fin)))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/espaces/" + espace.getId()
                        + "/disponibilites?debut=" + debut + "&fin=" + fin)
                        .session(connecter(ETUDIANT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("MAINTENANCE"));

        mvc.perform(post("/api/reservations").session(connecter(ADMIN))
                        .contentType("application/json")
                        .content("""
                                {"espaceId":%d,"debut":"%s","fin":"%s","justification":"Cours"}
                                """.formatted(espace.getId(), debut, fin)))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/admin/espaces/" + espace.getId()
                        + "/reservations-confirmees?debut=" + debut + "&fin=" + fin)
                        .session(connecter(ETUDIANT)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/espaces/" + espace.getId()
                        + "/reservations-confirmees?debut=" + debut + "&fin=" + fin))
                .andExpect(status().isUnauthorized());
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
