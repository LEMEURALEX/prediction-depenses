package com.github.lemeuralex.prediction_depenses.demonstration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.BDDMockito.willThrow;

import com.github.lemeuralex.prediction_depenses.TestcontainersConfiguration;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementService;
import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Sans transaction de test : le compte et les mouvements doivent être annulés ensemble par le service. */
@DataJpaTest
@Import({TestcontainersConfiguration.class, DemonstrationService.class, UtilisateurService.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class DemonstrationAnnulationTest {

    private static final String EMAIL = "demonstration@prediction-depenses.invalid";

    @Autowired
    private DemonstrationService demonstrationService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private MouvementService mouvementService;

    @TestBean
    private Clock horloge;

    @TestBean
    private PasswordEncoder passwordEncoder;

    static Clock horloge() {
        return Clock.fixed(Instant.parse("2026-12-31T10:00:00Z"), ZoneOffset.UTC);
    }

    static PasswordEncoder passwordEncoder() {
        // Coût minimal, pour ne pas ralentir le test
        return new BCryptPasswordEncoder(4);
    }

    @AfterEach
    void nettoyer() {
        // Pas de rollback automatique sans transaction de test
        jdbcTemplate.update("delete from utilisateur where email = ?", EMAIL);
    }

    @Nested
    class Refuse {

        @Test
        void creation_compte_si_remplacement_echoue() {
            verifierEchec();

            assertThat(lireEmpreintes()).isEmpty();
        }

        @Test
        void nouveau_mot_de_passe_si_remplacement_echoue() {
            willDoNothing().given(mouvementService).remplacerMouvements(any(), any());
            demonstrationService.remplacerExemples();
            List<String> empreintes = lireEmpreintes();
            assertThat(empreintes).hasSize(1);

            verifierEchec();

            assertThat(lireEmpreintes()).isEqualTo(empreintes);
        }
    }

    private void verifierEchec() {
        willThrow(new DataAccessResourceFailureException("panne"))
                .given(mouvementService)
                .remplacerMouvements(any(), any());

        assertThatThrownBy(demonstrationService::remplacerExemples)
                .isInstanceOf(DataAccessResourceFailureException.class);
    }

    private List<String> lireEmpreintes() {
        return jdbcTemplate.queryForList("select mot_de_passe from utilisateur where email = ?", String.class, EMAIL);
    }
}
