package ma.ensakhouribga.smartcampus.blocage;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.nullValue;

import ma.ensakhouribga.smartcampus.espace.Espace;
import ma.ensakhouribga.smartcampus.espace.EspaceRepository;
import ma.ensakhouribga.smartcampus.espace.TypeEspace;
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
        "spring.datasource.url=jdbc:h2:mem:smartcampus-blocage-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class BlocageAdminIntegrationTest {

    private static final String PASSWORD = "motdepasse-test";
    private static final String ADMIN = "admin.blocage@ensakh.ma";
    private static final String ETUDIANT = "etudiant.blocage@usms.ac.ma";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private EspaceRepository espaces;

    @Autowired
    private BlocageRepository blocages;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Espace espace;

    @BeforeEach
    void preparer() {
        blocages.deleteAll();
        espaces.deleteAll();
        users.deleteAll();

        String hash = passwordEncoder.encode(PASSWORD);
        users.save(new User(ADMIN, hash, "Admin", "Blocage", Role.ADMINISTRATEUR, true));
        users.save(new User(ETUDIANT, hash, "Etudiant", "Blocage", Role.ETUDIANT, true));
        espace = espaces.saveAndFlush(new Espace("BLOCAGE-TEST", "Salle blocage", TypeEspace.SALLE_COURS));
    }

    @Test
    void bloqueUnePeriodeEnChevauchementMaisAccepteLesPeriodesAdjacentes() throws Exception {
        String chemin = "/api/admin/espaces/" + espace.getId() + "/blocages";
        MockHttpSession session = connecter(ADMIN);

        mvc.perform(post(chemin).session(session)
                        .contentType("application/json")
                        .content("""
                                {"debut":"2026-11-27T10:00:00","fin":"2026-11-27T11:00:00","motif":"Travaux"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.motif").value("Travaux"))
                .andExpect(jsonPath("$.creeParEmail").value(ADMIN))
                .andExpect(jsonPath("$.leveLe").value(nullValue()));

        mvc.perform(post(chemin).session(session)
                        .contentType("application/json")
                        .content("""
                                {"debut":"2026-11-27T10:30:00","fin":"2026-11-27T11:30:00","motif":"Autres travaux"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("chevauche")));

        mvc.perform(post(chemin).session(session)
                        .contentType("application/json")
                        .content("""
                                {"debut":"2026-11-27T11:00:00","fin":"2026-11-27T12:00:00","motif":"Entretien"}
                                """))
                .andExpect(status().isCreated());

        mvc.perform(get(chemin).session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void unBlocagePeutEtreLeveUneSeuleFoisEtNeBloquePlusSaPeriode() throws Exception {
        String chemin = "/api/admin/espaces/" + espace.getId() + "/blocages";
        MockHttpSession session = connecter(ADMIN);
        mvc.perform(post(chemin).session(session)
                        .contentType("application/json")
                        .content("""
                                {"debut":"2026-11-27T10:00:00","fin":"2026-11-27T11:00:00","motif":"Travaux"}
                                """))
                .andExpect(status().isCreated());

        Blocage blocage = blocages.findByEspaceIdOrderByDebutAsc(espace.getId()).get(0);
        String lever = "/api/admin/blocages/" + blocage.getId() + "/lever";
        mvc.perform(post(lever).session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leveLe").isNotEmpty());
        org.junit.jupiter.api.Assertions.assertNotNull(blocages.findById(blocage.getId()).orElseThrow().getLeveLe());
        mvc.perform(get(chemin).session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].leveLe").isNotEmpty());

        mvc.perform(post(lever).session(session)).andExpect(status().isConflict());
        mvc.perform(post(chemin).session(session)
                        .contentType("application/json")
                        .content("""
                                {"debut":"2026-11-27T10:30:00","fin":"2026-11-27T10:45:00","motif":"Intervention"}
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void datesEtMotifSontValidesEtEspaceAbsentRenvoie404() throws Exception {
        String chemin = "/api/admin/espaces/" + espace.getId() + "/blocages";
        MockHttpSession session = connecter(ADMIN);

        mvc.perform(post(chemin).session(session)
                        .contentType("application/json")
                        .content("""
                                {"debut":"2026-11-27T11:00:00","fin":"2026-11-27T10:00:00","motif":"Travaux"}
                                """))
                .andExpect(status().isBadRequest());
        mvc.perform(post(chemin).session(session)
                        .contentType("application/json")
                        .content("""
                                {"debut":"2026-11-27T10:00:00","fin":"2026-11-27T11:00:00","motif":"   "}
                                """))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/admin/espaces/99999/blocages").session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void seulesLesSessionsAdminPeuventGererLesBlocages() throws Exception {
        String chemin = "/api/admin/espaces/" + espace.getId() + "/blocages";
        String corps = """
                {"debut":"2026-11-27T10:00:00","fin":"2026-11-27T11:00:00","motif":"Travaux"}
                """;

        mvc.perform(post(chemin).session(connecter(ETUDIANT))
                        .contentType("application/json").content(corps))
                .andExpect(status().isForbidden());
        mvc.perform(post(chemin).contentType("application/json").content(corps))
                .andExpect(status().isUnauthorized());
    }

    private MockHttpSession connecter(String email) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andReturn().getRequest().getSession(false);
    }
}
