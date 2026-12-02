package ma.ensakhouribga.smartcampus.espace;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import ma.ensakhouribga.smartcampus.blocage.Blocage;
import ma.ensakhouribga.smartcampus.blocage.BlocageRepository;
import ma.ensakhouribga.smartcampus.reservation.Reservation;
import ma.ensakhouribga.smartcampus.reservation.ReservationRepository;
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

/** SC-202 : recherche des espaces par type, équipement, quantité et créneau libre. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:smartcampus-recherche-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class RechercheEspaceIntegrationTest {

    private static final String PASSWORD = "motdepasse-test";
    private static final String ADMIN = "admin.recherche@ensakh.ma";
    private static final String ETUDIANT = "etudiant.recherche@usms.ac.ma";
    /** Un lundi, pour respecter les horaires d'ouverture. */
    private static final LocalDateTime DEBUT = LocalDateTime.of(2030, 1, 7, 10, 0);
    private static final LocalDateTime FIN = LocalDateTime.of(2030, 1, 7, 12, 0);

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private EspaceRepository espaces;
    @Autowired private EquipementRepository equipements;
    @Autowired private ReservationRepository reservations;
    @Autowired private BlocageRepository blocages;
    @Autowired private PasswordEncoder passwordEncoder;

    private User admin;
    private User etudiant;

    @BeforeEach
    void preparer() {
        reservations.deleteAll();
        blocages.deleteAll();
        equipements.deleteAll();
        espaces.deleteAll();
        String hash = passwordEncoder.encode(PASSWORD);
        admin = users.findByEmail(ADMIN).orElseGet(() ->
                users.save(new User(ADMIN, hash, "Amal", "Admin", Role.ADMINISTRATEUR, true)));
        etudiant = users.findByEmail(ETUDIANT).orElseGet(() ->
                users.save(new User(ETUDIANT, hash, "Sara", "Etudiante", Role.ETUDIANT, true)));

        // AMPHI-1 : amphithéâtre avec vidéoprojecteur, bloqué sur le créneau.
        Espace amphi = espace("AMPHI-1", "Amphi 1", TypeEspace.AMPHITHEATRE);
        equipement(amphi, "Vidéoprojecteur", 1);
        blocages.save(new Blocage(amphi, admin, DEBUT, FIN, "Examen"));

        // TP-1 : salle de cours avec 30 PC et un vidéoprojecteur, réservée sur le créneau.
        Espace tp1 = espace("TP-1", "Salle TP 1", TypeEspace.SALLE_COURS);
        equipement(tp1, "PC", 30);
        equipement(tp1, "Vidéoprojecteur", 1);
        Reservation confirmee = new Reservation(tp1, etudiant, DEBUT, FIN, "Projet");
        confirmee.confirmer();
        reservations.save(confirmee);

        // TP-2 : salle de cours avec 10 PC, libre.
        Espace tp2 = espace("TP-2", "Salle TP 2", TypeEspace.SALLE_COURS);
        equipement(tp2, "PC", 10);

        // TP-3 : salle de cours avec 40 PC, mais en maintenance.
        Espace tp3 = espace("TP-3", "Salle TP 3", TypeEspace.SALLE_COURS);
        equipement(tp3, "PC", 40);
        tp3.changerStatut(StatutEspace.MAINTENANCE);
        espaces.save(tp3);
    }

    @Test
    void sansCritereLesEspacesActifsSontProposes() throws Exception {
        mvc.perform(get("/api/espaces/recherche").session(connecter(ETUDIANT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", contains("AMPHI-1", "TP-1", "TP-2")));
    }

    @Test
    void rechercheParType() throws Exception {
        mvc.perform(get("/api/espaces/recherche").session(connecter(ETUDIANT))
                        .param("type", "SALLE_COURS"))
                .andExpect(jsonPath("$[*].code", contains("TP-1", "TP-2")));
    }

    @Test
    void rechercheParEquipementEtQuantiteSansTenirCompteDesMajuscules() throws Exception {
        mvc.perform(get("/api/espaces/recherche").session(connecter(ETUDIANT))
                        .param("equipement", "pc")
                        .param("quantiteMin", "20"))
                .andExpect(jsonPath("$[*].code", contains("TP-1")));
    }

    @Test
    void unEspaceReserveOuBloqueSurLeCreneauEstExclu() throws Exception {
        mvc.perform(get("/api/espaces/recherche").session(connecter(ETUDIANT))
                        .param("debut", "2030-01-07T11:00")
                        .param("fin", "2030-01-07T13:00"))
                .andExpect(jsonPath("$[*].code", contains("TP-2")));
    }

    @Test
    void unCreneauQuiNeChevauchePasLaisseLEspaceDisponible() throws Exception {
        mvc.perform(get("/api/espaces/recherche").session(connecter(ETUDIANT))
                        .param("debut", "2030-01-07T12:00")
                        .param("fin", "2030-01-07T14:00"))
                .andExpect(jsonPath("$[*].code", contains("AMPHI-1", "TP-1", "TP-2")));
    }

    @Test
    void lesCriteresSeCombinent() throws Exception {
        mvc.perform(get("/api/espaces/recherche").session(connecter(ETUDIANT))
                        .param("type", "SALLE_COURS")
                        .param("equipement", "Vidéoprojecteur"))
                .andExpect(jsonPath("$[*].code", contains("TP-1")));

        mvc.perform(get("/api/espaces/recherche").session(connecter(ETUDIANT))
                        .param("type", "SALLE_COURS")
                        .param("equipement", "Vidéoprojecteur")
                        .param("debut", "2030-01-07T10:00")
                        .param("fin", "2030-01-07T12:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", empty()));
    }

    @Test
    void desCriteresIncoherentsSontRefuses() throws Exception {
        MockHttpSession session = connecter(ETUDIANT);
        mvc.perform(get("/api/espaces/recherche").session(session).param("debut", "2030-01-07T10:00"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/espaces/recherche").session(session)
                        .param("debut", "2030-01-07T12:00")
                        .param("fin", "2030-01-07T10:00"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/espaces/recherche").session(session).param("quantiteMin", "5"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/espaces/recherche").session(session).param("type", "PISCINE"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unUtilisateurNonConnecteEstRefuse() throws Exception {
        mvc.perform(get("/api/espaces/recherche")).andExpect(status().isUnauthorized());
    }

    private Espace espace(String code, String nom, TypeEspace type) {
        return espaces.save(new Espace(code, nom, type));
    }

    private void equipement(Espace espace, String nom, int quantite) {
        equipements.save(new EquipementEspace(espace, nom, quantite));
    }

    private MockHttpSession connecter(String email) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andReturn().getRequest().getSession(false);
    }
}