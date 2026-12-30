package com.github.lemeuralex.prediction_depenses.prediction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.github.lemeuralex.prediction_depenses.budget.BudgetMensuel;
import com.github.lemeuralex.prediction_depenses.budget.BudgetService;
import com.github.lemeuralex.prediction_depenses.budget.Repartition;
import com.github.lemeuralex.prediction_depenses.mouvement.Categorie;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementResponse;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementService;
import com.github.lemeuralex.prediction_depenses.mouvement.Recurrence;
import com.github.lemeuralex.prediction_depenses.mouvement.Sens;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Le calcul des mouvements prévus est testé dans {@code CalculPredictionTest}. Le vrai BudgetService est utilisé
 * pour vérifier que le budget porte bien sur ces mouvements.
 */
class PredictionServiceTest {

    private final MouvementService mouvementService = mock(MouvementService.class);
    private final PredictionService service =
            new PredictionService(mouvementService, new BudgetService(mouvementService));

    @Nested
    class Accepte {

        @Test
        void mois_predit_et_six_precedents() {
            // Premier et dernier mois d'historique, puis mois prédit ; les autres mois sont vides
            given(mouvementService.findMouvementsByMois(YearMonth.of(2026, 7)))
                    .willReturn(List.of(restaurant("30.00", LocalDate.of(2026, 7, 10))));
            given(mouvementService.findMouvementsByMois(YearMonth.of(2026, 12)))
                    .willReturn(List.of(restaurant("60.00", LocalDate.of(2026, 12, 10))));
            given(mouvementService.findMouvementsByMois(YearMonth.of(2027, 1)))
                    .willReturn(List.of(new MouvementResponse(
                            1L,
                            "Salaire",
                            new BigDecimal("2000.00"),
                            Sens.ENTREE,
                            Recurrence.FIXE,
                            null,
                            LocalDate.of(2026, 1, 1),
                            null)));

            Prediction prediction = service.getPrediction(YearMonth.of(2027, 1));

            assertThat(prediction.budget())
                    .isEqualTo(new BudgetMensuel(
                            YearMonth.of(2027, 1),
                            new BigDecimal("2000.00"),
                            repartition("1000.00", "600.00", "400.00"),
                            repartition("0.00", "20.00", "0.00"),
                            repartition("1000.00", "580.00", "400.00"),
                            new BigDecimal("1980.00")));
            assertThat(prediction.tendance().get(1))
                    .isEqualTo(new Tendance(
                            Sens.DEPENSE,
                            Categorie.ENVIE,
                            List.of(
                                    new MoyenneGlissante(YearMonth.of(2026, 9), new BigDecimal("10.00")),
                                    new MoyenneGlissante(YearMonth.of(2026, 10), new BigDecimal("0.00")),
                                    new MoyenneGlissante(YearMonth.of(2026, 11), new BigDecimal("0.00")),
                                    new MoyenneGlissante(YearMonth.of(2026, 12), new BigDecimal("20.00")))));
        }
    }

    private static MouvementResponse restaurant(String montant, LocalDate date) {
        return new MouvementResponse(
                2L,
                "Restaurant",
                new BigDecimal(montant),
                Sens.DEPENSE,
                Recurrence.PONCTUEL,
                Categorie.ENVIE,
                date,
                null);
    }

    private static Repartition repartition(String besoin, String envie, String epargne) {
        return new Repartition(new BigDecimal(besoin), new BigDecimal(envie), new BigDecimal(epargne));
    }
}
