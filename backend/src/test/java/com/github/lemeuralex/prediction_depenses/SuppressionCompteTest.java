package com.github.lemeuralex.prediction_depenses;

import static com.github.lemeuralex.prediction_depenses.JetonCsrf.jetonCsrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Alice et Bob sont inscrits, connectés et ont chacun un mouvement, le tout par l'API et sa vraie chaîne de filtres. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class SuppressionCompteTest {

    private static final List<String> LOGS_SURVEILLES = List.of("org.springframework", "org.hibernate");
    private static final String SUPPRESSION = "/api/utilisateurs/moi/suppression";
    private static final String ALICE = "alice@exemple.fr";
    private static final String BOB = "bob@exemple.fr";
    private static final String MOT_DE_PASSE = "correct cheval pile";
    private static final String CORPS_VALIDE = """
            { "motDePasse": "correct cheval pile" }
            """;
    private static final String CORPS_MAUVAIS_MOT_DE_PASSE = """
            { "motDePasse": "mauvais cheval pile" }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private LoggingSystem loggingSystem;

    private Cookie jetonAlice;
    private Cookie jetonBob;
    private Long idAlice;
    private Long idBob;

    @BeforeEach
    void preparer() throws Exception {
        inscrire(ALICE);
        inscrire(BOB);
        idAlice = findId(ALICE);
        idBob = findId(BOB);
        jetonAlice = seConnecter(ALICE);
        jetonBob = seConnecter(BOB);
        createMouvement(jetonAlice, "loyer Alice");
        createMouvement(jetonBob, "loyer Bob");
    }

    @AfterEach
    void nettoyer() {
        LOGS_SURVEILLES.forEach(logger -> loggingSystem.setLogLevel(logger, null));
        // Pas de rollback automatique sans transaction de test ; les mouvements sont supprimés en cascade
        jdbcTemplate.update("delete from utilisateur where email in (?, ?)", ALICE, BOB);
    }

    @Nested
    class Accepte {

        @Test
        void compte_et_mouvements_supprimes_sauf_ceux_autre_utilisateur() throws Exception {
            deleteCompte(jetonAlice, CORPS_VALIDE)
                    .andExpect(status().isNoContent())
                    .andExpect(content().string(""));

            verifierSeulBobEnBase();
            mockMvc.perform(get("/api/utilisateurs/moi").cookie(jetonBob))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.email").value(BOB));
            mockMvc.perform(get("/api/mouvements").cookie(jetonBob))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].libelle", contains("loyer Bob")));
        }

        @Test
        void cookie_supprime_avec_memes_attributs() throws Exception {
            deleteCompte(jetonAlice, CORPS_VALIDE)
                    .andExpect(cookie().value("JETON", ""))
                    .andExpect(cookie().maxAge("JETON", 0))
                    .andExpect(cookie().path("JETON", "/api"))
                    .andExpect(cookie().httpOnly("JETON", true))
                    .andExpect(cookie().secure("JETON", true))
                    .andExpect(cookie().sameSite("JETON", "Strict"));
        }

        @Test
        void autre_utilisateur_dans_json_ignore() throws Exception {
            deleteCompte(jetonAlice, """
                    { "motDePasse": "correct cheval pile", "id": %d, "email": "bob@exemple.fr" }
                    """.formatted(idBob)).andExpect(status().isNoContent());

            verifierSeulBobEnBase();
        }

        @Test
        void reinscription_sans_anciens_mouvements() throws Exception {
            deleteCompte(jetonAlice, CORPS_VALIDE).andExpect(status().isNoContent());

            inscrire(ALICE);

            mockMvc.perform(get("/api/mouvements").cookie(seConnecter(ALICE)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isEmpty());
            // L'ancien jeton ne donne pas accès au nouveau compte
            mockMvc.perform(get("/api/utilisateurs/moi").cookie(jetonAlice)).andExpect(status().isUnauthorized());
        }

        @Test
        void aucune_donnee_personnelle_dans_logs(CapturedOutput logs) throws Exception {
            LOGS_SURVEILLES.forEach(logger -> loggingSystem.setLogLevel(logger, LogLevel.DEBUG));

            deleteCompte(jetonAlice, CORPS_MAUVAIS_MOT_DE_PASSE).andExpect(status().isForbidden());
            deleteCompte(jetonAlice, CORPS_VALIDE).andExpect(status().isNoContent());

            assertThat(logs.getAll())
                    // Preuve que les logs DEBUG sont bien actifs
                    .contains("POST \"" + SUPPRESSION + "\"")
                    .doesNotContainIgnoringCase(ALICE)
                    .doesNotContain("cheval pile")
                    // Début d'une empreinte BCrypt
                    .doesNotContain("$2a$")
                    .doesNotContain(jetonAlice.getValue());
        }
    }

    @Nested
    class Refuse {

        @Test
        void mauvais_mot_de_passe_avec_meme_reponse_que_jeton_csrf_absent() throws Exception {
            String mauvaisMotDePasse = verifierAccesRefuse(deleteCompte(jetonAlice, CORPS_MAUVAIS_MOT_DE_PASSE));
            String sansJetonCsrf = verifierAccesRefuse(
                    mockMvc.perform(suppression(CORPS_VALIDE).cookie(jetonAlice)));

            assertThat(mauvaisMotDePasse).isNotEmpty().isEqualTo(sansJetonCsrf);
        }

        @Test
        void compte_bloque_avec_meme_reponse_que_mauvais_mot_de_passe() throws Exception {
            String mauvaisMotDePasse = verifierAccesRefuse(deleteCompte(jetonAlice, CORPS_MAUVAIS_MOT_DE_PASSE));
            for (int i = 0; i < 4; i++) {
                deleteCompte(jetonAlice, CORPS_MAUVAIS_MOT_DE_PASSE).andExpect(status().isForbidden());
            }

            String compteBloque = verifierAccesRefuse(deleteCompte(jetonAlice, CORPS_VALIDE));

            assertThat(compteBloque).isNotEmpty().isEqualTo(mauvaisMotDePasse);
        }

        @Test
        void mot_de_passe_absent() throws Exception {
            deleteCompte(jetonAlice, "{}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.erreurs.length()").value(1))
                    .andExpect(jsonPath("$.erreurs[0].champ").value("motDePasse"))
                    .andExpect(cookie().doesNotExist("JETON"));

            verifierRienSupprime();
        }

        @Test
        void requete_sans_cookie() throws Exception {
            mockMvc.perform(suppression(CORPS_VALIDE).with(jetonCsrf(mockMvc))).andExpect(status().isUnauthorized());

            verifierRienSupprime();
        }

        @Test
        void ancien_jeton_sur_toute_api() throws Exception {
            deleteCompte(jetonAlice, CORPS_VALIDE).andExpect(status().isNoContent());

            for (String url : List.of(
                    "/api/utilisateurs/moi", "/api/mouvements", "/api/budget/2026-12", "/api/prediction/2027-01")) {
                mockMvc.perform(get(url).cookie(jetonAlice)).andExpect(status().isUnauthorized());
            }
            envoyerMouvement(jetonAlice, "loyer Alice").andExpect(status().isUnauthorized());
            deleteCompte(jetonAlice, CORPS_VALIDE).andExpect(status().isUnauthorized());
        }
    }

    private String verifierAccesRefuse(ResultActions reponse) throws Exception {
        String corps = reponse.andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(cookie().doesNotExist("JETON"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        verifierRienSupprime();
        return corps;
    }

    private void verifierRienSupprime() {
        assertThat(emails()).containsExactlyInAnyOrder(ALICE, BOB);
        assertThat(libelles()).containsExactlyInAnyOrder("loyer Alice", "loyer Bob");
    }

    private void verifierSeulBobEnBase() {
        assertThat(emails()).containsExactly(BOB);
        assertThat(libelles()).containsExactly("loyer Bob");
    }

    private Long findId(String email) {
        return jdbcTemplate.queryForObject("select id from utilisateur where email = ?", Long.class, email);
    }

    private List<String> emails() {
        return jdbcTemplate.queryForList(
                "select email from utilisateur where id in (?, ?)", String.class, idAlice, idBob);
    }

    /** Par id relevé avant la suppression : un mouvement resté sans son propriétaire serait détecté. */
    private List<String> libelles() {
        return jdbcTemplate.queryForList(
                "select libelle from mouvement where utilisateur_id in (?, ?)", String.class, idAlice, idBob);
    }

    private ResultActions deleteCompte(Cookie jeton, String corps) throws Exception {
        return mockMvc.perform(suppression(corps).cookie(jeton).with(jetonCsrf(mockMvc)));
    }

    private static MockHttpServletRequestBuilder suppression(String corps) {
        return post(SUPPRESSION).contentType(MediaType.APPLICATION_JSON).content(corps);
    }

    private void inscrire(String email) throws Exception {
        envoyerIdentifiants("/api/utilisateurs", email).andExpect(status().isCreated());
    }

    private Cookie seConnecter(String email) throws Exception {
        Cookie jeton = envoyerIdentifiants("/api/connexion", email)
                .andExpect(status().isNoContent())
                .andReturn()
                .getResponse()
                .getCookie("JETON");
        assertThat(jeton).isNotNull();
        return jeton;
    }

    private ResultActions envoyerIdentifiants(String url, String email) throws Exception {
        return mockMvc.perform(post(url)
                .with(jetonCsrf(mockMvc))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "email": "%s", "motDePasse": "%s" }
                        """.formatted(email, MOT_DE_PASSE)));
    }

    private void createMouvement(Cookie jeton, String libelle) throws Exception {
        envoyerMouvement(jeton, libelle).andExpect(status().isCreated());
    }

    private ResultActions envoyerMouvement(Cookie jeton, String libelle) throws Exception {
        return mockMvc.perform(post("/api/mouvements")
                .cookie(jeton)
                .with(jetonCsrf(mockMvc))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                                {
                                  "libelle": "%s",
                                  "montant": 700.00,
                                  "sens": "DEPENSE",
                                  "recurrence": "FIXE",
                                  "categorie": "BESOIN",
                                  "dateMouvement": "2026-12-05"
                                }
                                """.formatted(libelle)));
    }
}
