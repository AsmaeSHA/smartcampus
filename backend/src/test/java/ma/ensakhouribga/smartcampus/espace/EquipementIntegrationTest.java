package ma.ensakhouribga.smartcampus.espace;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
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

/** SC-201 : équipements d'un espace (création avec l'espace, gestion depuis la fiche, lecture par tous). */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:smartcampus-equipement-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class EquipementIntegrationTest {

    private static final String PASSWORD = "motdepasse-test";
    private static final String ADMIN = "admin.equipement@ensakh.ma";
    private static final String ETUDIANT = "etudiant.equipement@usms.ac.ma";

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private EspaceRepository espaces;
    @Autowired private EquipementRepository equipements;
    @Autowired private PasswordEncoder passwordEncoder;

    @BeforeEach
    void preparer() {
        equipements.deleteAll();
        espaces.deleteAll();
        String hash = passwordEncoder.encode(PASSWORD);
        if (users.findByEmail(ADMIN).isEmpty()) {
            users.save(new User(ADMIN, hash, "Amal", "Admin", Role.ADMINISTRATEUR, true));
        }
        if (users.findByEmail(ETUDIANT).isEmpty()) {
            users.save(new User(ETUDIANT, hash, "Sara", "Etudiante", Role.ETUDIANT, true));
        }
    }

    @Test
    void lAdministrateurCreeUnEspaceAvecSesEquipementsEtTousLesVoient() throws Exception {
        Long espaceId = creerSalleTp(connecter(ADMIN));

        mvc.perform(get("/api/espaces/" + espaceId + "/equipements").session(connecter(ETUDIANT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].nom").value("PC"))
                .andExpect(jsonPath("$[0].quantite").value(30))
                .andExpect(jsonPath("$[1].nom").value("Vidéoprojecteur"));
    }

    @Test
    void unEquipementSaisiDeuxFoisALaCreationBloqueToutLaCreation() throws Exception {
        mvc.perform(post("/api/espaces").session(connecter(ADMIN))
                        .contentType("application/json")
                        .content("""
                                {"code":"TP-2","nom":"Salle TP 2","typeEspace":"SALLE_COURS",
                                 "equipements":[{"nom":"PC","quantite":20},{"nom":"pc","quantite":5}]}
                                """))
                .andExpect(status().isConflict());
        org.junit.jupiter.api.Assertions.assertFalse(espaces.existsByCode("TP-2"));
    }

    @Test
    void lAdministrateurAjouteModifieEtSupprimeUnEquipement() throws Exception {
        MockHttpSession admin = connecter(ADMIN);
        Long espaceId = creerSalleTp(admin);
        String url = "/api/espaces/" + espaceId + "/equipements";

        String reponse = mvc.perform(post(url).session(admin)
                        .contentType("application/json")
                        .content("{\"nom\":\" Tableau blanc \",\"quantite\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nom").value("Tableau blanc"))
                .andReturn().getResponse().getContentAsString();
        Long tableauId = ((Number) JsonPath.read(reponse, "$.id")).longValue();

        mvc.perform(post(url).session(admin)
                        .contentType("application/json")
                        .content("{\"nom\":\"pc\",\"quantite\":2}"))
                .andExpect(status().isConflict());

        mvc.perform(put(url + "/" + tableauId).session(admin)
                        .contentType("application/json")
                        .content("{\"nom\":\"Tableau blanc\",\"quantite\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantite").value(2));

        mvc.perform(delete(url + "/" + tableauId).session(admin))
                .andExpect(status().isNoContent());
        mvc.perform(get(url).session(admin))
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void lesDonneesInvalidesSontRefusees() throws Exception {
        MockHttpSession admin = connecter(ADMIN);
        String url = "/api/espaces/" + creerSalleTp(admin) + "/equipements";

        mvc.perform(post(url).session(admin).contentType("application/json")
                        .content("{\"nom\":\"PC\",\"quantite\":0}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(url).session(admin).contentType("application/json")
                        .content("{\"nom\":\"  \",\"quantite\":3}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/espaces/999999/equipements").session(admin).contentType("application/json")
                        .content("{\"nom\":\"PC\",\"quantite\":3}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void seulLAdministrateurModifieLesEquipements() throws Exception {
        String url = "/api/espaces/" + creerSalleTp(connecter(ADMIN)) + "/equipements";

        mvc.perform(post(url).session(connecter(ETUDIANT)).contentType("application/json")
                        .content("{\"nom\":\"Chaise\",\"quantite\":3}"))
                .andExpect(status().isForbidden());
        mvc.perform(get(url))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unEspaceArchiveNeChangePlusDEquipements() throws Exception {
        MockHttpSession admin = connecter(ADMIN);
        Long espaceId = creerSalleTp(admin);
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/espaces/" + espaceId + "/archiver").session(admin))
                .andExpect(status().isOk());

        mvc.perform(post("/api/espaces/" + espaceId + "/equipements").session(admin)
                        .contentType("application/json")
                        .content("{\"nom\":\"Chaise\",\"quantite\":3}"))
                .andExpect(status().isConflict());
    }

    private Long creerSalleTp(MockHttpSession admin) throws Exception {
        String reponse = mvc.perform(post("/api/espaces").session(admin)
                        .contentType("application/json")
                        .content("""
                                {"code":"TP-INFO-1","nom":"Salle TP informatique 1","typeEspace":"SALLE_COURS",
                                 "equipements":[{"nom":"Vidéoprojecteur","quantite":1},{"nom":"PC","quantite":30}]}
                                """))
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
