package com.github.lemeuralex.prediction_depenses;

import static com.github.lemeuralex.prediction_depenses.JetonCsrf.jetonCsrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.lemeuralex.prediction_depenses.demonstration.DemonstrationService;
import jakarta.servlet.http.Cookie;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Démonstration active, préparée par le démarrage du contexte, avec la vraie chaîne de filtres. */
@SpringBootTest(properties = "demonstration.active=true")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DemonstrationTest {

    private static final String ROUTE = "/api/connexion/demonstration";
    private static final String EMAIL = "demonstration@prediction-depenses.invalid";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DemonstrationService demonstrationService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ScheduledTaskHolder planification;

    /** Fixe dès le démarrage du contexte, où les exemples sont créés. */
    @TestBean
    private Clock horloge;

    /** Simulé : la tâche de 4 h ne se lance jamais, quelle que soit l'heure réelle du test. */
    @MockitoBean
    private TaskScheduler planificateur;

    static Clock horloge() {
        return Clock.fixed(Instant.parse("2026-12-31T10:00:00Z"), ZoneOffset.UTC);
    }

    @AfterEach
    void debloquerCompte() {
        jdbcTemplate.update("update utilisateur set bloque_jusqua = null, essais_rates = 0 where email = ?", EMAIL);
    }

    @Nested
    class Accepte {

        @Test
        void lecture() throws Exception {
            mockMvc.perform(get(ROUTE)).andExpect(status().isNoContent());
        }

        @Test
        void tache_planifiee() {
            assertThat(planification.getScheduledTasks()).hasSize(1);
        }

        @Test
        void donnees_dans_budget_historique_et_prediction() throws Exception {
            Cookie jeton = seConnecter();

            mockMvc.perform(get("/api/budget/2026-12").cookie(jeton))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.revenus").value(2300.00))
                    .andExpect(jsonPath("$.reel.besoin").value(995.00))
                    .andExpect(jsonPath("$.reel.envie").value(245.00))
                    .andExpect(jsonPath("$.reel.epargne").value(200.00));
            mockMvc.perform(get("/api/budget/historique?jusqua=2026-12").cookie(jeton))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(6))
                    .andExpect(jsonPath("$[0].reel.besoin").value(1125.00))
                    .andExpect(jsonPath("$[3].revenus").value(2700.00));
            mockMvc.perform(get("/api/prediction/2027-01").cookie(jeton))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.budget.reel.besoin").value(1090.00))
                    .andExpect(jsonPath("$.budget.reel.envie").value(428.33))
                    .andExpect(jsonPath("$.budget.reel.epargne").value(300.00));
        }

        @Test
        void second_demarrage_sans_doublon_et_session_conservee() throws Exception {
            Cookie jeton = seConnecter();
            Map<String, Object> compte = lireCompte();

            demonstrationService.remplacerExemples();

            // queryForMap échoue s'il y a plusieurs comptes
            assertThat(lireCompte().get("id")).isEqualTo(compte.get("id"));
            assertThat(lireCompte().get("mot_de_passe")).isNotEqualTo(compte.get("mot_de_passe"));
            mockMvc.perform(get("/api/mouvements").cookie(jeton))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(26));
        }

        @Test
        void compte_bloque_par_cinq_echecs() throws Exception {
            for (int i = 0; i < 5; i++) {
                mockMvc.perform(post("/api/connexion")
                                .with(jetonCsrf(mockMvc))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        { "email": "%s", "motDePasse": "mauvais cheval pile" }
                                        """.formatted(EMAIL)))
                        .andExpect(status().isUnauthorized());
            }
            assertThat(lireCompte().get("bloque_jusqua")).isNotNull();

            seConnecter();
        }
    }

    @Nested
    class Refuse {

        @Test
        void connexion_sans_jeton_csrf() throws Exception {
            mockMvc.perform(post(ROUTE)).andExpect(status().isForbidden()).andExpect(cookie().doesNotExist("JETON"));
        }
    }

    private Cookie seConnecter() throws Exception {
        Cookie jeton = mockMvc.perform(post(ROUTE).with(jetonCsrf(mockMvc)))
                .andExpect(status().isNoContent())
                .andExpect(cookie().httpOnly("JETON", true))
                .andReturn()
                .getResponse()
                .getCookie("JETON");
        assertThat(jeton).isNotNull();
        return jeton;
    }

    private Map<String, Object> lireCompte() {
        return jdbcTemplate.queryForMap("select * from utilisateur where email = ?", EMAIL);
    }
}
