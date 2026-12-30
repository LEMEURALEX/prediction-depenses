package com.github.lemeuralex.prediction_depenses.utilisateur;

import static com.github.lemeuralex.prediction_depenses.JetonCsrf.jetonCsrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.lemeuralex.prediction_depenses.TestcontainersConfiguration;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.UtilisateurRepository;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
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
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** De la requête HTTP à la base, avec la vraie chaîne de filtres et les logs de Spring et d'Hibernate en DEBUG. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class ConnexionTest {

    private static final List<String> LOGS_SURVEILLES = List.of("org.springframework", "org.hibernate");
    private static final String EMAIL = "alice@exemple.fr";
    private static final String MOT_DE_PASSE = "correct cheval pile";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private UtilisateurService utilisateurService;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private LoggingSystem loggingSystem;

    @BeforeEach
    void preparer() {
        utilisateurService.createUtilisateur(new UtilisateurRequest(EMAIL, MOT_DE_PASSE));
        LOGS_SURVEILLES.forEach(logger -> loggingSystem.setLogLevel(logger, LogLevel.DEBUG));
    }

    @AfterEach
    void nettoyer() {
        LOGS_SURVEILLES.forEach(logger -> loggingSystem.setLogLevel(logger, null));
        // Pas de rollback automatique sans transaction de test
        utilisateurRepository.deleteAll();
    }

    @Nested
    class Connexion {

        @Nested
        class Accepte {

            @Test
            void identifiants_valides_puis_acces_a_l_api(CapturedOutput logs) throws Exception {
                Cookie jeton = seConnecter();

                mockMvc.perform(get("/api/mouvements").cookie(jeton)).andExpect(status().isOk());
                verifierAucuneFuite(logs, jeton);
            }

            @Test
            void cookie_protege_de_meme_duree_que_jeton() throws Exception {
                Cookie cookie = seConnecter();

                assertThat(cookie.isHttpOnly()).isTrue();
                assertThat(cookie.getSecure()).isTrue();
                assertThat(cookie.getAttribute("SameSite")).isEqualTo("Strict");
                assertThat(cookie.getPath()).isEqualTo("/api");
                assertThat(cookie.getMaxAge()).isEqualTo(3600);

                Jwt jeton = jwtDecoder.decode(cookie.getValue());
                assertThat(Duration.between(jeton.getIssuedAt(), jeton.getExpiresAt()))
                        .isEqualTo(Duration.ofHours(1));
                assertThat(jeton.getHeaders()).containsEntry("alg", "HS256");
            }

            @Test
            void jeton_avec_id_utilisateur_sans_autre_donnee() throws Exception {
                Long id = utilisateurRepository.findByEmail(EMAIL).orElseThrow().getId();

                Jwt jeton = jwtDecoder.decode(seConnecter().getValue());

                assertThat(jeton.getSubject()).isEqualTo(id.toString());
                assertThat(jeton.getClaims()).containsOnlyKeys("sub", "iat", "exp");
            }

            @Test
            void cookie_invalide_deja_present() throws Exception {
                mockMvc.perform(connexion(EMAIL, MOT_DE_PASSE).cookie(new Cookie("JETON", "invalide")))
                        .andExpect(status().isNoContent());
            }
        }

        @Nested
        class Refuse {

            @Test
            void email_inconnu_et_mauvais_mot_de_passe_avec_meme_reponse(CapturedOutput logs) throws Exception {
                MockHttpServletResponse emailInconnu = refuser(connexion("bob@exemple.fr", MOT_DE_PASSE));
                MockHttpServletResponse mauvaisMotDePasse = refuser(connexion(EMAIL, "mauvais cheval pile"));

                assertThat(emailInconnu.getContentAsString()).isEqualTo(mauvaisMotDePasse.getContentAsString());
                assertThat(emailInconnu.getHeaderNames())
                        .containsExactlyInAnyOrderElementsOf(mauvaisMotDePasse.getHeaderNames());
                assertThat(logs.getAll())
                        .doesNotContain("bob@exemple.fr", EMAIL)
                        .doesNotContain("cheval pile");
            }

            @Test
            void connexion_sans_jeton_csrf() throws Exception {
                mockMvc.perform(post("/api/connexion")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(corps(EMAIL, MOT_DE_PASSE)))
                        .andExpect(status().isForbidden());
            }
        }
    }

    @Nested
    class Deconnexion {

        @Nested
        class Accepte {

            @Test
            void cookie_supprime_avec_memes_attributs() throws Exception {
                Cookie supprime = mockMvc.perform(
                                post("/api/deconnexion").cookie(seConnecter()).with(jetonCsrf(mockMvc)))
                        .andExpect(status().isNoContent())
                        .andReturn()
                        .getResponse()
                        .getCookie("JETON");

                assertThat(supprime).isNotNull();
                assertThat(supprime.getValue()).isEmpty();
                assertThat(supprime.getMaxAge()).isZero();
                assertThat(supprime.isHttpOnly()).isTrue();
                assertThat(supprime.getSecure()).isTrue();
                assertThat(supprime.getAttribute("SameSite")).isEqualTo("Strict");
                assertThat(supprime.getPath()).isEqualTo("/api");
            }
        }

        @Nested
        class Refuse {

            @Test
            void deconnexion_sans_cookie() throws Exception {
                refuser(post("/api/deconnexion").with(jetonCsrf(mockMvc)));
            }

            @Test
            void deconnexion_sans_jeton_csrf() throws Exception {
                mockMvc.perform(post("/api/deconnexion").cookie(seConnecter())).andExpect(status().isForbidden());
            }
        }
    }

    @Nested
    class Read {

        @Nested
        class Accepte {

            @Test
            void utilisateur_connecte() throws Exception {
                mockMvc.perform(get("/api/utilisateurs/moi").cookie(seConnecter()))
                        .andExpect(status().isOk())
                        .andExpect(content().json("{ \"email\": \"alice@exemple.fr\" }", JsonCompareMode.STRICT));
            }
        }

        @Nested
        class Refuse {

            @Test
            void requete_sans_cookie() throws Exception {
                refuser(get("/api/utilisateurs/moi"));
            }

            @Test
            void utilisateur_absent_de_la_base() throws Exception {
                Cookie jeton = seConnecter();
                utilisateurRepository.deleteAll();

                refuser(get("/api/utilisateurs/moi").cookie(jeton));
            }
        }
    }

    private Cookie seConnecter() throws Exception {
        Cookie jeton = mockMvc.perform(connexion(EMAIL, MOT_DE_PASSE))
                .andExpect(status().isNoContent())
                .andReturn()
                .getResponse()
                .getCookie("JETON");
        assertThat(jeton).isNotNull();
        return jeton;
    }

    private MockHttpServletRequestBuilder connexion(String email, String motDePasse) throws Exception {
        return post("/api/connexion")
                .with(jetonCsrf(mockMvc))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corps(email, motDePasse));
    }

    private static String corps(String email, String motDePasse) {
        return """
                { "email": "%s", "motDePasse": "%s" }
                """.formatted(email, motDePasse);
    }

    private MockHttpServletResponse refuser(MockHttpServletRequestBuilder requete) throws Exception {
        ResultActions reponse = mockMvc.perform(requete)
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        assertThat(reponse.andReturn().getResponse().getCookie("JETON")).isNull();
        return reponse.andReturn().getResponse();
    }

    private static void verifierAucuneFuite(CapturedOutput logs, Cookie jeton) {
        assertThat(logs.getAll())
                // Preuve que les logs DEBUG sont bien actifs
                .contains("POST \"/api/connexion\"")
                .doesNotContainIgnoringCase(EMAIL)
                .doesNotContain("cheval pile")
                // Début d'une empreinte BCrypt
                .doesNotContain("$2a$")
                .doesNotContain(jeton.getValue());
    }
}
