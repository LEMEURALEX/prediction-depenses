package com.github.lemeuralex.prediction_depenses.demonstration;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.github.lemeuralex.prediction_depenses.demonstration.internal.CalculExemples;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementService;
import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class DemonstrationServiceTest {

    /** Encore le 31 décembre en UTC, déjà le 1er janvier à Paris. */
    private static final Instant REVEILLON = Instant.parse("2026-12-31T23:30:00Z");

    private final UtilisateurService utilisateurService = mock(UtilisateurService.class);
    private final MouvementService mouvementService = mock(MouvementService.class);
    private final DemonstrationService service =
            new DemonstrationService(utilisateurService, mouvementService, Clock.fixed(REVEILLON, ZoneOffset.UTC));

    @Nested
    class Accepte {

        @Test
        void exemples_a_la_date_de_paris() {
            given(utilisateurService.preparerCompteDemonstration()).willReturn(7L);

            service.remplacerExemples();

            verify(mouvementService).remplacerMouvements(7L, CalculExemples.createExemples(LocalDate.of(2027, 1, 1)));
        }
    }
}
