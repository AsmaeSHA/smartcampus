package ma.ensakhouribga.smartcampus.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import ma.ensakhouribga.smartcampus.espace.Espace;
import ma.ensakhouribga.smartcampus.espace.EspaceRepository;
import ma.ensakhouribga.smartcampus.espace.TypeEspace;
import ma.ensakhouribga.smartcampus.notification.NotificationRepository;
import ma.ensakhouribga.smartcampus.reservation.Reservation;
import ma.ensakhouribga.smartcampus.reservation.ReservationRepository;
import ma.ensakhouribga.smartcampus.reservation.StatutReservation;
import ma.ensakhouribga.smartcampus.user.Role;
import ma.ensakhouribga.smartcampus.user.User;
import ma.ensakhouribga.smartcampus.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:smartcampus-statistiques-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class StatistiquesReservationsAdminIntegrationTest {

    private static final String PASSWORD = "motdepasse-test";
    private static final String ADMIN = "admin.statistiques@ensakh.ma";
    private static final String ETUDIANT = "demandeur.statistiques@usms.ac.ma";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private EspaceRepository espaces;

    @Autowired
    private ReservationRepository reservations;

    @Autowired
    private NotificationRepository notifications;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User administrateur;
    private User demandeur;
    private List<Espace> salles;

    @BeforeEach
    void preparer() {
        notifications.deleteAll();
        reservations.deleteAll();
        espaces.deleteAll();
        users.deleteAll();

        String hash = passwordEncoder.encode(PASSWORD);
        administrateur = users.saveAndFlush(
                new User(ADMIN, hash, "Admin", "Statistiques", Role.ADMINISTRATEUR, true));
        demandeur = users.saveAndFlush(
                new User(ETUDIANT, hash, "Demandeur", "Statistiques", Role.ETUDIANT, true));
        salles = new ArrayList<>();
        for (int index = 1; index <= 6; index++) {
            salles.add(espaces.saveAndFlush(new Espace(
                    "STAT-" + index, "Salle " + (char) ('A' + index - 1), TypeEspace.SALLE_COURS)));
        }
    }

    @Test
    void calculeLesStatistiquesSurLaPeriodeSansExposerLesDemandeurs() throws Exception {
        LocalDateTime mars = LocalDateTime.of(2026, 3, 5, 10, 0);
        LocalDateTime avril = LocalDateTime.of(2026, 4, 5, 10, 0);
        ajouterReservation(salles.get(0), mars, StatutReservation.CONFIRMEE);
        ajouterReservation(salles.get(0), mars.plusDays(1), StatutReservation.REFUSEE);
        ajouterReservation(salles.get(0), mars.plusDays(2), StatutReservation.TERMINEE);
        ajouterReservation(salles.get(0), mars.plusDays(3), StatutReservation.EN_ATTENTE);
        ajouterReservation(salles.get(1), avril, StatutReservation.CONFIRMEE);
        ajouterReservation(salles.get(1), avril.plusDays(1), StatutReservation.REFUSEE);
        ajouterReservation(salles.get(1), avril.plusDays(2), StatutReservation.ANNULEE);
        ajouterReservation(salles.get(2), mars.plusDays(4), StatutReservation.TERMINEE);
        ajouterReservation(salles.get(2), avril.plusDays(3), StatutReservation.ANNULEE);
        ajouterReservation(salles.get(3), avril.plusDays(4), StatutReservation.ANNULEE);
        ajouterReservation(salles.get(4), mars.plusDays(5), StatutReservation.EN_ATTENTE);
        ajouterReservation(salles.get(5), avril.plusDays(5), StatutReservation.CONFIRMEE);
        ajouterReservation(
                salles.get(0), LocalDateTime.of(2026, 2, 28, 10, 0), StatutReservation.CONFIRMEE);

        MockHttpSession session = connecter(ADMIN);
        MvcResult resultat = mvc.perform(get("/api/admin/statistiques")
                        .queryParam("debut", "2026-03-01")
                        .queryParam("fin", "2026-04-30")
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parMois", hasSize(2)))
                .andExpect(jsonPath("$.parMois[0].annee", is(2026)))
                .andExpect(jsonPath("$.parMois[0].mois", is(3)))
                .andExpect(jsonPath("$.parMois[0].nombreReservations", is(6)))
                .andExpect(jsonPath("$.parMois[1].mois", is(4)))
                .andExpect(jsonPath("$.parMois[1].nombreReservations", is(6)))
                .andExpect(jsonPath("$.parEspace[0].nomEspace", is("Salle A")))
                .andExpect(jsonPath("$.parEspace[0].nombreReservations", is(4)))
                .andExpect(jsonPath("$.parStatut[3].statut", is("REFUSEE")))
                .andExpect(jsonPath("$.parStatut[3].nombreReservations", is(2)))
                .andExpect(jsonPath("$.top5Espaces", hasSize(5)))
                .andExpect(jsonPath("$.top5Espaces[0].nomEspace", is("Salle A")))
                .andExpect(jsonPath("$.top5Espaces[1].nomEspace", is("Salle B")))
                .andExpect(jsonPath("$.tauxRefus", closeTo(2.0 / 7.0, 0.0001)))
                .andReturn();

        String corps = resultat.getResponse().getContentAsString();
        assertThat(corps).doesNotContain(ETUDIANT);
        assertThat(corps).doesNotContain("demandeur");

        MvcResult export = mvc.perform(get("/api/admin/statistiques/export")
                        .queryParam("debut", "2026-03-01")
                        .queryParam("fin", "2026-04-30")
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, containsString("text/csv")))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString(".csv")))
                .andReturn();
        String contenuCsv = export.getResponse().getContentAsString();
        assertThat(contenuCsv.charAt(0)).isEqualTo('\uFEFF');
        String csvSansBom = contenuCsv.substring(1);
        assertThat(csvSansBom).startsWith(
                "Catégorie;Période;Espace;Statut;Nombre de réservations;Taux de refus\r\n");
        assertThat(csvSansBom).contains("Par mois;2026-03;;;6;\r\n");
        assertThat(csvSansBom).contains("Taux de refus;;;;;28,57%\r\n");
        assertThat(csvSansBom).doesNotContain(ETUDIANT);
    }

    @Test
    void statistiquesSontReserveesAuxAdministrateursEtLaPeriodeEstValidee() throws Exception {
        mvc.perform(get("/api/admin/statistiques")
                        .queryParam("debut", "2026-03-01")
                        .queryParam("fin", "2026-03-31"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/statistiques")
                        .queryParam("debut", "2026-03-01")
                        .queryParam("fin", "2026-03-31")
                        .session(connecter(ETUDIANT)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/statistiques")
                        .queryParam("debut", "2026-04-01")
                        .queryParam("fin", "2026-03-31")
                        .session(connecter(ADMIN)))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/admin/statistiques/export")
                        .queryParam("debut", "2026-04-01")
                        .queryParam("fin", "2026-03-31")
                        .session(connecter(ADMIN)))
                .andExpect(status().isBadRequest());
    }

    private void ajouterReservation(Espace espace, LocalDateTime debut, StatutReservation statut) {
        Reservation reservation = new Reservation(
                espace, demandeur, debut, debut.plusHours(1), "Réservation de test");
        switch (statut) {
            case CONFIRMEE -> reservation.confirmer();
            case REFUSEE -> reservation.refuser(administrateur, "Motif de test");
            case TERMINEE -> {
                reservation.confirmer();
                reservation.terminer();
            }
            case ANNULEE -> reservation.annuler("Annulation de test");
            case EN_ATTENTE -> {
            }
        }
        reservations.saveAndFlush(reservation);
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
