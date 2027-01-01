package com.github.lemeuralex.prediction_depenses;

import static com.github.lemeuralex.prediction_depenses.JetonCsrf.jetonCsrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.springframework.test.web.servlet.MockMvc;

/** Configuration par défaut : la démonstration est inactive. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DemonstrationInactiveTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ApplicationContext contexte;

    @Nested
    class Refuse {

        @Test
        void lecture() throws Exception {
            mockMvc.perform(get("/api/connexion/demonstration")).andExpect(status().isNotFound());
        }

        @Test
        void connexion() throws Exception {
            mockMvc.perform(post("/api/connexion/demonstration").with(jetonCsrf(mockMvc)))
                    .andExpect(status().isNotFound())
                    .andExpect(cookie().doesNotExist("JETON"));
        }

        @Test
        void creation_compte_et_planification() {
            assertThat(jdbcTemplate.queryForObject(
                            "select count(*) from utilisateur where email = 'demonstration@prediction-depenses.invalid'",
                            Integer.class))
                    .isZero();
            assertThat(contexte.getBeansOfType(ScheduledTaskHolder.class)).isEmpty();
        }
    }
}
