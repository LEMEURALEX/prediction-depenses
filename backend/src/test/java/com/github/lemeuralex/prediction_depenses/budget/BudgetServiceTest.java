package com.github.lemeuralex.prediction_depenses.budget;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.github.lemeuralex.prediction_depenses.mouvement.MouvementResponse;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementService;
import com.github.lemeuralex.prediction_depenses.mouvement.Recurrence;
import com.github.lemeuralex.prediction_depenses.mouvement.Sens;

/** Le calcul lui-même est testé dans {@link CalculBudgetTest}. */
class BudgetServiceTest {

    private final MouvementService mouvementService = mock(MouvementService.class);
    private final BudgetService service = new BudgetService(mouvementService);

    @Nested
    class GetBudgetMensuel {

        @Nested
        class Accepte {

            @Test
            void mouvements_du_mois_demande() {
                YearMonth mois = YearMonth.of(2026, 12);
                given(mouvementService.findMouvementsByMois(mois)).willReturn(List.of(salaire()));

                BudgetMensuel budget = service.getBudgetMensuel(mois);

                assertThat(budget.mois()).isEqualTo(mois);
                assertThat(budget.revenus()).isEqualTo(new BigDecimal("2000.00"));
            }
        }
    }

    @Nested
    class CalculateBudgetMensuel {

        @Nested
        class Accepte {

            @Test
            void mouvements_fournis() {
                YearMonth mois = YearMonth.of(2027, 1);

                BudgetMensuel budget = service.calculateBudgetMensuel(mois, List.of(salaire()));

                assertThat(budget.mois()).isEqualTo(mois);
                assertThat(budget.revenus()).isEqualTo(new BigDecimal("2000.00"));
                verifyNoInteractions(mouvementService);
            }
        }
    }

    private static MouvementResponse salaire() {
        return new MouvementResponse(1L, "Salaire", new BigDecimal("2000.00"), Sens.ENTREE, Recurrence.FIXE,
                null, LocalDate.of(2026, 1, 1), null);
    }
}
