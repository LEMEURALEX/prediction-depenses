package com.github.lemeuralex.prediction_depenses.utilisateur;

import static com.github.lemeuralex.prediction_depenses.JetonCsrf.jetonCsrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.lemeuralex.prediction_depenses.TestcontainersConfiguration;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.Utilisateur;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.UtilisateurRepository;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * De la requête HTTP à la base : l'erreur SQL et les logs sont ceux de l'application, rien n'est simulé.
 *
 * <p>Logs de Spring et d'Hibernate en DEBUG : le niveau où ils écrivent requêtes, réponses, valeurs refusées et entités.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class InscriptionTest {

    private static final List<String> LOGS_SURVEILLES = List.of("org.springframework", "org.hibernate");
    private static final String MOT_DE_PASSE = "correct cheval pile";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private LoggingSystem loggingSystem;

    @BeforeEach
    void activerLogsDebug() {
        LOGS_SURVEILLES.forEach(logger -> loggingSystem.setLogLevel(logger, LogLevel.DEBUG));
    }

    @AfterEach
    void nettoyer() {
        LOGS_SURVEILLES.forEach(logger -> loggingSystem.setLogLevel(logger, null));
        // Pas de rollback automatique sans transaction de test
        utilisateurRepository.deleteAll();
    }

    @Nested
    class Accepte {

        @Test
        void utilisateur_valide_avec_empreinte_en_base(CapturedOutput logs) throws Exception {
            inscrire("Alice@exemple.fr", MOT_DE_PASSE).andExpect(status().isCreated());

            Utilisateur relu =
                    utilisateurRepository.findByEmail("alice@exemple.fr").orElseThrow();
            assertThat(relu.getMotDePasse()).startsWith("$2a$").doesNotContain(MOT_DE_PASSE);
            assertThat(passwordEncoder.matches(MOT_DE_PASSE, relu.getMotDePasse()))
                    .isTrue();
            verifierAucuneFuite(logs);
        }

        @Test
        void cookie_invalide_deja_present() throws Exception {
            mockMvc.perform(inscription("alice@exemple.fr", MOT_DE_PASSE)
                            .cookie(new Cookie("JETON", "invalide"))
                            .with(jetonCsrf(mockMvc)))
                    .andExpect(status().isCreated());
        }
    }

    @Nested
    class Refuse {

        @Test
        void inscription_sans_jeton_csrf() throws Exception {
            mockMvc.perform(inscription("alice@exemple.fr", MOT_DE_PASSE))
                    .andExpect(status().isForbidden())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

            assertThat(utilisateurRepository.findByEmail("alice@exemple.fr")).isEmpty();
        }

        @Test
        void mot_de_passe_trop_court(CapturedOutput logs) throws Exception {
            inscrire("alice@exemple.fr", "cheval pile").andExpect(status().isBadRequest());

            assertThat(utilisateurRepository.findByEmail("alice@exemple.fr")).isEmpty();
            verifierAucuneFuite(logs);
        }

        @Test
        void email_deja_utilise_avec_autre_casse(CapturedOutput logs) throws Exception {
            inscrire("Alice@exemple.fr", MOT_DE_PASSE).andExpect(status().isCreated());

            inscrire("ALICE@exemple.fr", MOT_DE_PASSE)
                    .andExpect(status().isConflict())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(content().string(not(containsStringIgnoringCase("alice@exemple.fr"))))
                    .andExpect(content().string(not(containsStringIgnoringCase(MOT_DE_PASSE))));

            assertThat(utilisateurRepository.findByEmail("alice@exemple.fr")).isPresent();
            assertThat(logs).contains("unique_utilisateur_email");
            verifierAucuneFuite(logs);
        }
    }

    private ResultActions inscrire(String email, String motDePasse) throws Exception {
        return mockMvc.perform(inscription(email, motDePasse).with(jetonCsrf(mockMvc)));
    }

    private static MockHttpServletRequestBuilder inscription(String email, String motDePasse) {
        return post("/api/utilisateurs").contentType(MediaType.APPLICATION_JSON).content("""
                        { "email": "%s", "motDePasse": "%s" }
                        """.formatted(
                        email, motDePasse));
    }

    private void verifierAucuneFuite(CapturedOutput logs) {
        assertThat(logs.getAll())
                // Preuve que les logs DEBUG sont bien actifs
                .contains("POST \"/api/utilisateurs\"")
                .doesNotContainIgnoringCase("alice@exemple.fr")
                .doesNotContain("cheval pile")
                // Début d'une empreinte BCrypt
                .doesNotContain("$2a$");
    }
}
