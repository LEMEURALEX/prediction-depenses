package com.github.lemeuralex.prediction_depenses.demonstration.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;

import com.github.lemeuralex.prediction_depenses.demonstration.DemonstrationService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;

@ExtendWith(OutputCaptureExtension.class)
class PlanificationDemonstrationTest {

    private final DemonstrationService service = mock(DemonstrationService.class);
    private final PlanificationDemonstration planification = new PlanificationDemonstration(service);

    @Nested
    class Accepte {

        @Test
        void quatre_heures_a_paris() throws Exception {
            Scheduled tache = PlanificationDemonstration.class
                    .getDeclaredMethod("remplacerExemples")
                    .getAnnotation(Scheduled.class);

            assertThat(tache.cron()).isEqualTo("0 0 4 * * *");
            assertThat(tache.zone()).isEqualTo("Europe/Paris");
        }

        @Test
        void echec_sans_arret_ni_message_dans_les_logs(CapturedOutput logs) {
            willThrow(new DataIntegrityViolationException("message SQL confidentiel"))
                    .given(service)
                    .remplacerExemples();

            assertThatCode(planification::remplacerExemples).doesNotThrowAnyException();

            assertThat(logs)
                    .contains("Remise à zéro de la démonstration impossible", "DataIntegrityViolationException")
                    .doesNotContain("message SQL confidentiel");
        }
    }
}
