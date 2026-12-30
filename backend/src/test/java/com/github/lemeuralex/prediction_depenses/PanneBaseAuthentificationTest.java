package com.github.lemeuralex.prediction_depenses;

import static com.github.lemeuralex.prediction_depenses.JetonUtilisateur.cookieJetonValide;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurService;
import jakarta.servlet.http.Cookie;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.CannotCreateTransactionException;

/** Base en panne pendant la vérification du jeton, donc dans un filtre et avant tout controller. Logs en DEBUG. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class PanneBaseAuthentificationTest {

    private static final String MESSAGE_SQL = "message SQL confidentiel";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private LoggingSystem loggingSystem;

    @MockitoBean
    private UtilisateurService utilisateurService;

    @BeforeEach
    void activerLogsDebug() {
        loggingSystem.setLogLevel("org.springframework", LogLevel.DEBUG);
    }

    @AfterEach
    void retablirLogs() {
        loggingSystem.setLogLevel("org.springframework", null);
    }

    @Nested
    class Refuse {

        static Stream<RuntimeException> pannes() {
            return Stream.of(
                    new DataAccessResourceFailureException(MESSAGE_SQL),
                    new CannotCreateTransactionException(MESSAGE_SQL));
        }

        @ParameterizedTest
        @MethodSource("pannes")
        void erreur_interne_sans_message_sql(RuntimeException panne, CapturedOutput logs) throws Exception {
            willThrow(panne).given(utilisateurService).verifierCompteExistant(1L);

            Cookie jeton = cookieJetonValide(jwtEncoder, 1L);

            String corps = mockMvc.perform(get("/api/mouvements").cookie(jeton))
                    .andExpect(status().isInternalServerError())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.title").value("Erreur interne"))
                    .andReturn()
                    .getResponse()
                    .getContentAsString();

            assertThat(corps).doesNotContain(MESSAGE_SQL);
            assertThat(logs.getAll())
                    // Preuve que les logs DEBUG sont bien actifs
                    .contains("Securing GET /api/mouvements")
                    .contains("Erreur interne", panne.getClass().getSimpleName())
                    .doesNotContain(MESSAGE_SQL)
                    .doesNotContain(jeton.getValue());
        }
    }
}
