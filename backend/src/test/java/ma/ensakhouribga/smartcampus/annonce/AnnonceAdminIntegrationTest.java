package ma.ensakhouribga.smartcampus.annonce;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import ma.ensakhouribga.smartcampus.user.Role;
import ma.ensakhouribga.smartcampus.user.User;
import ma.ensakhouribga.smartcampus.user.UserRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:smartcampus-annonce-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class AnnonceAdminIntegrationTest {

    private static final String PASSWORD = "motdepasse-test";
    private static final String ADMIN = "admin.annonce@ensakh.ma";
    private static final String ETUDIANT = "etudiant.annonce@usms.ac.ma";
    private static final String ENSEIGNANT = "enseignant.annonce@usms.ma";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private AnnonceRepository annonces;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void preparer() {
        annonces.deleteAll();
        String hash = passwordEncoder.encode(PASSWORD);
        users.findByEmail(ADMIN).orElseGet(() ->
                users.save(new User(ADMIN, hash, "Admin", "Annonce", Role.ADMINISTRATEUR, true)));
        users.findByEmail(ETUDIANT).orElseGet(() ->
                users.save(new User(ETUDIANT, hash, "Etudiant", "Annonce", Role.ETUDIANT, true)));
        users.findByEmail(ENSEIGNANT).orElseGet(() ->
                users.save(new User(ENSEIGNANT, hash, "Enseignant", "Annonce", Role.ENSEIGNANT, true)));
    }

    @Test
    void administrateurPublieEtRetrouveUneAnnoncePourToutLeCampus() throws Exception {
        String corps = """
                {"titre":"Information campus","contenu":"La bibliothèque ouvre à 8h.",
                 "publicType":"TOUS","publicValeur":null,"expireLe":"%s"}
                """.formatted(LocalDateTime.now().plusDays(2).withNano(0));

        mvc.perform(post("/api/admin/annonces").session(connecter(ADMIN))
                        .contentType("application/json").content(corps))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.auteurEmail").value(ADMIN))
                .andExpect(jsonPath("$.publicType").value("TOUS"))
                .andExpect(jsonPath("$.publicValeur").value(nullValue()))
                .andExpect(jsonPath("$.publieeLe").isNotEmpty())
                .andExpect(jsonPath("$.creeLe").isNotEmpty())
                .andExpect(jsonPath("$.retireeLe").value(nullValue()));

        mvc.perform(get("/api/admin/annonces").session(connecter(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].titre").value("Information campus"));
        org.junit.jupiter.api.Assertions.assertEquals(1, annonces.count());
    }

    @Test
    void administrateurPeutCiblerUnRolePrecis() throws Exception {
        String corps = """
                {"titre":"Information étudiants","contenu":"Message ciblé",
                 "publicType":"ROLE","publicValeur":"ETUDIANT","expireLe":"%s"}
                """.formatted(LocalDateTime.now().plusDays(1).withNano(0));

        mvc.perform(post("/api/admin/annonces").session(connecter(ADMIN))
                        .contentType("application/json").content(corps))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publicType").value("ROLE"))
                .andExpect(jsonPath("$.publicValeur").value("ETUDIANT"));
    }

    @Test
    void refuseLesChampsVidesLesDatesPasseesEtLePublicRoleSansValeur() throws Exception {
        MockHttpSession session = connecter(ADMIN);
        String url = "/api/admin/annonces";

        mvc.perform(post(url).session(session).contentType("application/json")
                        .content("""
                                {"titre":"   ","contenu":"Texte","publicType":"TOUS","expireLe":"%s"}
                                """.formatted(LocalDateTime.now().plusDays(1).withNano(0))))
                .andExpect(status().isBadRequest());
        mvc.perform(post(url).session(session).contentType("application/json")
                        .content("""
                                {"titre":"Titre","contenu":"  ","publicType":"TOUS","expireLe":"%s"}
                                """.formatted(LocalDateTime.now().plusDays(1).withNano(0))))
                .andExpect(status().isBadRequest());
        mvc.perform(post(url).session(session).contentType("application/json")
                        .content("""
                                {"titre":"Titre","contenu":"Texte","publicType":"TOUS","expireLe":"2000-01-01T00:00:00"}
                                """))
                .andExpect(status().isBadRequest());
        mvc.perform(post(url).session(session).contentType("application/json")
                        .content("""
                                {"titre":"Titre","contenu":"Texte","publicType":"ROLE","expireLe":"%s"}
                                """.formatted(LocalDateTime.now().plusDays(1).withNano(0))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void seulsLesAdministrateursPeuventPublier() throws Exception {
        String corps = """
                {"titre":"Information","contenu":"Texte","publicType":"TOUS","expireLe":"%s"}
                """.formatted(LocalDateTime.now().plusDays(1).withNano(0));

        mvc.perform(post("/api/admin/annonces").session(connecter(ETUDIANT))
                        .contentType("application/json").content(corps))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/annonces")
                        .contentType("application/json").content(corps))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void routeDePublicationDemandeeEstAccessibleSeulementAuxAdministrateurs() throws Exception {
        String corps = """
                {"titre":"Annonce via alias","contenu":"Texte","publicType":"TOUS",
                 "expireLe":"%s"}
                """.formatted(LocalDateTime.now().plusDays(1).withNano(0));

        mvc.perform(post("/api/annonces").session(connecter(ADMIN))
                        .contentType("application/json").content(corps))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titre").value("Annonce via alias"));
        mvc.perform(post("/api/annonces").session(connecter(ETUDIANT))
                        .contentType("application/json").content(corps))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/annonces")
                        .contentType("application/json").content(corps))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void administrateurModifieUneAnnonceSansChangerSonAuteurNiSesDatesDeCreation() throws Exception {
        MockHttpSession session = connecter(ADMIN);
        publier(session, "Ancien titre", "Ancien texte", "TOUS", null);
        Annonce avant = annonces.findAllByOrderByCreeLeDesc().get(0);
        LocalDateTime creeLe = avant.getCreeLe();
        LocalDateTime publieeLe = avant.getPublieeLe();
        String miseAJour = """
                {"titre":"Nouveau titre","contenu":"Nouveau texte",
                 "publicType":"ROLE","publicValeur":"ENSEIGNANT","expireLe":"%s"}
                """.formatted(LocalDateTime.now().plusDays(3).withNano(0));

        mvc.perform(put("/api/admin/annonces/" + avant.getId()).session(session)
                        .contentType("application/json").content(miseAJour))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titre").value("Nouveau titre"))
                .andExpect(jsonPath("$.contenu").value("Nouveau texte"))
                .andExpect(jsonPath("$.publicType").value("ROLE"))
                .andExpect(jsonPath("$.publicValeur").value("ENSEIGNANT"));

        Annonce apres = annonces.findById(avant.getId()).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(creeLe, apres.getCreeLe());
        org.junit.jupiter.api.Assertions.assertEquals(publieeLe, apres.getPublieeLe());
        org.junit.jupiter.api.Assertions.assertEquals(
                ADMIN, users.findById(apres.getAuteur().getId()).orElseThrow().getEmail());
    }

    @Test
    void retirerConserveAnnonceDansLaListeAdminMaisLaMasqueDeLAccueil() throws Exception {
        MockHttpSession adminSession = connecter(ADMIN);
        publier(adminSession, "Annonce à retirer", "Texte", "TOUS", null);
        Annonce annonce = annonces.findAllByOrderByCreeLeDesc().get(0);

        mvc.perform(post("/api/admin/annonces/" + annonce.getId() + "/retirer").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.etat").value("RETIREE"))
                .andExpect(jsonPath("$.retireeLe").isNotEmpty());
        org.junit.jupiter.api.Assertions.assertEquals(1, annonces.count());

        mvc.perform(get("/api/admin/annonces").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].etat").value("RETIREE"));
        mvc.perform(get("/api/annonces").session(connecter(ETUDIANT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void accueilNeRenvoieQueLesAnnoncesActivesDestineesAuRoleConnecte() throws Exception {
        User auteur = users.findByEmail(ADMIN).orElseThrow();
        LocalDateTime futur = LocalDateTime.now().plusDays(1);
        annonces.saveAllAndFlush(List.of(
                annoncePubliee(auteur, "Pour tous", "Tous", PublicTypeAnnonce.TOUS, null, futur),
                annoncePubliee(auteur, "Pour étudiants", "Etudiants", PublicTypeAnnonce.ROLE,
                        PublicValeurAnnonce.ETUDIANT, futur),
                annoncePubliee(auteur, "Pour enseignants", "Enseignants", PublicTypeAnnonce.ROLE,
                        PublicValeurAnnonce.ENSEIGNANT, futur),
                annoncePubliee(auteur, "Expirée", "Trop tard", PublicTypeAnnonce.TOUS, null,
                        LocalDateTime.now().minusDays(1))));

        mvc.perform(get("/api/annonces").session(connecter(ETUDIANT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].titre").value(org.hamcrest.Matchers.containsInAnyOrder(
                        "Pour tous", "Pour étudiants")));
        mvc.perform(get("/api/annonces").session(connecter(ENSEIGNANT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].titre").value(org.hamcrest.Matchers.containsInAnyOrder(
                        "Pour tous", "Pour enseignants")));
        mvc.perform(get("/api/admin/annonces").session(connecter(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[*].etat").value(org.hamcrest.Matchers.containsInAnyOrder(
                        "ACTIVE", "ACTIVE", "ACTIVE", "EXPIREE")));
    }

    @Test
    void annoncesPubliquesNecessitentUneSession() throws Exception {
        mvc.perform(get("/api/annonces")).andExpect(status().isUnauthorized());
    }

    @Test
    void annonceInexistanteRenvoie404EtUnEtudiantNePeutPasModifier() throws Exception {
        String corps = """
                {"titre":"Nouveau titre","contenu":"Texte","publicType":"TOUS",
                 "expireLe":"%s"}
                """.formatted(LocalDateTime.now().plusDays(1).withNano(0));
        mvc.perform(put("/api/admin/annonces/99999").session(connecter(ADMIN))
                        .contentType("application/json").content(corps))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/admin/annonces/99999").session(connecter(ETUDIANT))
                        .contentType("application/json").content(corps))
                .andExpect(status().isForbidden());
    }

    private void publier(MockHttpSession session, String titre, String contenu, String publicType,
                         String publicValeur) throws Exception {
        String publicJson = publicValeur == null ? "null" : "\"" + publicValeur + "\"";
        String corps = """
                {"titre":"%s","contenu":"%s","publicType":"%s","publicValeur":%s,"expireLe":"%s"}
                """.formatted(titre, contenu, publicType, publicJson, LocalDateTime.now().plusDays(2).withNano(0));
        mvc.perform(post("/api/admin/annonces").session(session)
                        .contentType("application/json").content(corps))
                .andExpect(status().isCreated());
    }

    private Annonce annoncePubliee(User auteur, String titre, String contenu, PublicTypeAnnonce publicType,
                                   PublicValeurAnnonce publicValeur, LocalDateTime expireLe) {
        Annonce annonce = new Annonce(auteur, titre, contenu, publicType, publicValeur, expireLe);
        annonce.publier();
        return annonce;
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
