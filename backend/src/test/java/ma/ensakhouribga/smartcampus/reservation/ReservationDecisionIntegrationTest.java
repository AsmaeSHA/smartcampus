package ma.ensakhouribga.smartcampus.reservation;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import ma.ensakhouribga.smartcampus.blocage.BlocageRepository;
import ma.ensakhouribga.smartcampus.espace.Espace;
import ma.ensakhouribga.smartcampus.espace.EspaceRepository;
import ma.ensakhouribga.smartcampus.espace.TypeEspace;
import ma.ensakhouribga.smartcampus.evenement.ReservationAnnuleeEvent;
import ma.ensakhouribga.smartcampus.evenement.ReservationDecideeEvent;
import ma.ensakhouribga.smartcampus.notification.NotificationRepository;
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
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;

/** SC-22 : validation d'une demande par l'administrateur (R8, R9, événement de décision). */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:smartcampus-decision-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@RecordApplicationEvents
class ReservationDecisionIntegrationTest {

    private static final String PASSWORD = "motdepasse-test";
    private static final String ADMIN = "admin.decision@ensakh.ma";
    private static final String ETUDIANT = "etudiant.decision@usms.ac.ma";
    private static final String ENSEIGNANT = "enseignant.decision@usms.ma";

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private EspaceRepository espaces;
    @Autowired private BlocageRepository blocages;
    @Autowired private ReservationRepository reservations;
    @Autowired private NotificationRepository notifications;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ApplicationEvents evenements;

    private Espace espace;
    private LocalDateTime debut;

    @BeforeEach
    void preparer() {
        notifications.deleteAll();
        reservations.deleteAll();
        blocages.deleteAll();
        espaces.deleteAll();
        users.deleteAll();

        String hash = passwordEncoder.encode(PASSWORD);
        users.save(new User(ADMIN, hash, "Amal", "Admin", Role.ADMINISTRATEUR, true));
        users.save(new User(ETUDIANT, hash, "Sara", "Etudiante", Role.ETUDIANT, true));
        users.save(new User(ENSEIGNANT, hash, "Omar", "Enseignant", Role.ENSEIGNANT, true));
        espace = espaces.saveAndFlush(new Espace("DECISION-TEST", "Salle décision", TypeEspace.SALLE_COURS));
        LocalDate date = LocalDate.now().plusDays(4);
        while (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        debut = LocalDateTime.of(date, LocalTime.of(10, 0));
    }

    @Test
    void validerUneDemandeRefuseLesDemandesConcurrentesEtPublieLesDecisions() throws Exception {
        MockHttpSession admin = connecter(ADMIN);
        Long premiere = demander(ETUDIANT, debut, debut.plusHours(2));
        Long concurrente = demander(ENSEIGNANT, debut.plusHours(1), debut.plusHours(3));
        Long autreCreneau = demander(ENSEIGNANT, debut.plusHours(4), debut.plusHours(5));

        mvc.perform(get("/api/admin/reservations?statut=EN_ATTENTE").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        mvc.perform(patch("/api/admin/reservations/" + premiere + "/statut").session(admin)
                        .contentType("application/json")
                        .content("{\"statut\":\"CONFIRMEE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("CONFIRMEE"))
                .andExpect(jsonPath("$.decidePar").value("Amal Admin"))
                .andExpect(jsonPath("$.decideLe").exists());

        Reservation refusee = reservations.findById(concurrente).orElseThrow();
        assertEquals(StatutReservation.REFUSEE, refusee.getStatut());
        assertEquals(ReservationService.MOTIF_CRENEAU_CONFIRME, refusee.getMotifDecision());
        assertNotNull(refusee.getDecidePar());
        assertEquals(StatutReservation.EN_ATTENTE, reservations.findById(autreCreneau).orElseThrow().getStatut());

        List<ReservationDecideeEvent> decisions = evenements.stream(ReservationDecideeEvent.class).toList();
        assertEquals(2, decisions.size());
        assertEquals("CONFIRMEE", decisions.get(0).statut());
        assertEquals(premiere, decisions.get(0).reservationId());
        assertEquals("REFUSEE", decisions.get(1).statut());
        assertEquals(concurrente, decisions.get(1).reservationId());

        mvc.perform(get("/api/admin/reservations?statut=EN_ATTENTE").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(autreCreneau));
        mvc.perform(get("/api/admin/reservations").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        mvc.perform(patch("/api/admin/reservations/" + premiere + "/statut").session(admin)
                        .contentType("application/json")
                        .content("{\"statut\":\"CONFIRMEE\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void refuserUneDemandeExigeUnMotifEtPrevientLeDemandeur() throws Exception {
        MockHttpSession admin = connecter(ADMIN);
        Long demande = demander(ETUDIANT, debut, debut.plusHours(2));
        String url = "/api/admin/reservations/" + demande + "/statut";

        mvc.perform(patch(url).session(admin).contentType("application/json")
                        .content("{\"statut\":\"REFUSEE\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch(url).session(admin).contentType("application/json")
                        .content("{\"statut\":\"REFUSEE\",\"motif\":\"   \"}"))
                .andExpect(status().isBadRequest());
        assertEquals(StatutReservation.EN_ATTENTE, reservations.findById(demande).orElseThrow().getStatut());
        assertEquals(0, evenements.stream(ReservationDecideeEvent.class).count());

        mvc.perform(patch(url).session(admin).contentType("application/json")
                        .content("{\"statut\":\"REFUSEE\",\"motif\":\" Salle réservée pour un examen \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("REFUSEE"))
                .andExpect(jsonPath("$.motifDecision").value("Salle réservée pour un examen"))
                .andExpect(jsonPath("$.decidePar").value("Amal Admin"));

        List<ReservationDecideeEvent> decisions = evenements.stream(ReservationDecideeEvent.class).toList();
        assertEquals(1, decisions.size());
        assertEquals("REFUSEE", decisions.get(0).statut());

        mvc.perform(patch(url).session(admin).contentType("application/json")
                        .content("{\"statut\":\"REFUSEE\",\"motif\":\"Encore\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void lAdministrateurAnnuleUneReservationConfirmeeAvecUnMotif() throws Exception {
        MockHttpSession admin = connecter(ADMIN);
        Long reservation = demander(ETUDIANT, debut, debut.plusHours(2));
        String annuler = "/api/admin/reservations/" + reservation + "/annuler";

        // Une demande encore en attente se refuse, elle ne s'annule pas.
        mvc.perform(post(annuler).session(admin).contentType("application/json")
                        .content("{\"raison\":\"Examen\"}"))
                .andExpect(status().isConflict());

        mvc.perform(patch("/api/admin/reservations/" + reservation + "/statut").session(admin)
                        .contentType("application/json")
                        .content("{\"statut\":\"CONFIRMEE\"}"))
                .andExpect(status().isOk());

        mvc.perform(post(annuler).session(admin).contentType("application/json")
                        .content("{\"raison\":\"   \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(annuler).session(connecter(ETUDIANT)).contentType("application/json")
                        .content("{\"raison\":\"Examen\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(post(annuler).session(admin).contentType("application/json")
                        .content("{\"raison\":\" Salle nécessaire pour un examen \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ANNULEE"))
                .andExpect(jsonPath("$.raisonAnnulation").value("Salle nécessaire pour un examen"))
                .andExpect(jsonPath("$.annuleeLe").exists());

        Reservation annulee = reservations.findById(reservation).orElseThrow();
        assertEquals(StatutReservation.ANNULEE, annulee.getStatut());
        assertNotNull(annulee.getAnnulePar());
        List<ReservationAnnuleeEvent> annulations = evenements.stream(ReservationAnnuleeEvent.class).toList();
        assertEquals(1, annulations.size());
        assertEquals(reservation, annulations.get(0).reservationId());
        org.junit.jupiter.api.Assertions.assertTrue(annulations.get(0).parAdministrateur());

        // Le créneau est libre à nouveau : une nouvelle demande est acceptée.
        demander(ENSEIGNANT, debut, debut.plusHours(2));
        mvc.perform(post(annuler).session(admin).contentType("application/json")
                        .content("{\"raison\":\"Encore\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void unAdministrateurNeRefusePasSaPropreDemande() throws Exception {
        User administrateur = users.findByEmail(ADMIN).orElseThrow();
        Reservation sienne = reservations.saveAndFlush(
                new Reservation(espace, administrateur, debut, debut.plusHours(1), "Réunion"));

        mvc.perform(patch("/api/admin/reservations/" + sienne.getId() + "/statut").session(connecter(ADMIN))
                        .contentType("application/json")
                        .content("{\"statut\":\"REFUSEE\",\"motif\":\"Test\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unAdministrateurNeValidePasSaPropreDemande() throws Exception {
        User administrateur = users.findByEmail(ADMIN).orElseThrow();
        Reservation sienne = reservations.saveAndFlush(
                new Reservation(espace, administrateur, debut, debut.plusHours(1), "Réunion"));

        mvc.perform(patch("/api/admin/reservations/" + sienne.getId() + "/statut").session(connecter(ADMIN))
                        .contentType("application/json")
                        .content("{\"statut\":\"CONFIRMEE\"}"))
                .andExpect(status().isForbidden());
        assertEquals(StatutReservation.EN_ATTENTE, reservations.findById(sienne.getId()).orElseThrow().getStatut());
    }

    @Test
    void laListeAdminEstReserveeAuxAdministrateurs() throws Exception {
        mvc.perform(get("/api/admin/reservations").session(connecter(ETUDIANT)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/reservations"))
                .andExpect(status().isUnauthorized());
    }

    private Long demander(String email, LocalDateTime debutDemande, LocalDateTime finDemande) throws Exception {
        String reponse = mvc.perform(post("/api/reservations").session(connecter(email))
                        .contentType("application/json")
                        .content("""
                                {"espaceId":%d,"debut":"%s","fin":"%s","justification":"Cours"}
                                """.formatted(espace.getId(), debutDemande, finDemande)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(reponse, "$.id")).longValue();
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
