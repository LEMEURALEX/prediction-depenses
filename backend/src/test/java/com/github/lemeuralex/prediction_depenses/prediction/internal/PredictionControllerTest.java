package com.github.lemeuralex.prediction_depenses.prediction.internal;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.lemeuralex.prediction_depenses.budget.BudgetMensuel;
import com.github.lemeuralex.prediction_depenses.budget.Repartition;
import com.github.lemeuralex.prediction_depenses.mouvement.Categorie;
import com.github.lemeuralex.prediction_depenses.mouvement.Sens;
import com.github.lemeuralex.prediction_depenses.prediction.MoyenneGlissante;
import com.github.lemeuralex.prediction_depenses.prediction.Prediction;
import com.github.lemeuralex.prediction_depenses.prediction.PredictionService;
import com.github.lemeuralex.prediction_depenses.prediction.Tendance;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PredictionController.class)
class PredictionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PredictionService predictionService;

    @Nested
    class Accepte {

        @Test
        void mois_valide() throws Exception {
            YearMonth mois = YearMonth.of(2027, 1);
            given(predictionService.getPrediction(mois))
                    .willReturn(new Prediction(
                            new BudgetMensuel(
                                    mois,
                                    new BigDecimal("2000.00"),
                                    repartition("1000.00", "600.00", "400.00"),
                                    repartition("650.00", "60.00", "200.00"),
                                    repartition("350.00", "540.00", "200.00"),
                                    new BigDecimal("1090.00")),
                            List.of(new Tendance(
                                    Sens.DEPENSE,
                                    Categorie.ENVIE,
                                    List.of(
                                            new MoyenneGlissante(YearMonth.of(2026, 11), new BigDecimal("70.00")),
                                            new MoyenneGlissante(YearMonth.of(2026, 12), new BigDecimal("60.00")))))));

            // Comparaison stricte : aucun champ en plus ni en moins
            mockMvc.perform(get("/api/prediction/2027-01"))
                    .andExpect(status().isOk())
                    .andExpect(content().json("""
                            {
                              "budget": {
                                "mois": "2027-01",
                                "revenus": 2000.00,
                                "cible": { "besoin": 1000.00, "envie": 600.00, "epargne": 400.00 },
                                "reel": { "besoin": 650.00, "envie": 60.00, "epargne": 200.00 },
                                "ecart": { "besoin": 350.00, "envie": 540.00, "epargne": 200.00 },
                                "reste": 1090.00
                              },
                              "tendance": [
                                {
                                  "sens": "DEPENSE",
                                  "categorie": "ENVIE",
                                  "moyennes": [
                                    { "dernierMois": "2026-11", "montant": 70.00 },
                                    { "dernierMois": "2026-12", "montant": 60.00 }
                                  ]
                                }
                              ]
                            }
                            """, JsonCompareMode.STRICT));
        }

        @ParameterizedTest
        @ValueSource(strings = {"2000-01", "2100-12"})
        void mois_limite(String mois) throws Exception {
            mockMvc.perform(get("/api/prediction/{mois}", mois)).andExpect(status().isOk());

            verify(predictionService).getPrediction(YearMonth.parse(mois));
        }
    }

    @Nested
    class Refuse {

        @ParameterizedTest
        @ValueSource(strings = {"1999-12", "2101-01", "+999999999-01"})
        void mois_hors_plage(String mois) throws Exception {
            mockMvc.perform(get("/api/prediction/{mois}", mois))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.erreurs.length()").value(1))
                    .andExpect(jsonPath("$.erreurs[0].champ").value("mois"))
                    .andExpect(jsonPath("$.erreurs[0].message").isNotEmpty());

            verifyNoInteractions(predictionService);
        }

        @ParameterizedTest
        @ValueSource(strings = {"2027-13", "abc"})
        void mois_invalide(String mois) throws Exception {
            mockMvc.perform(get("/api/prediction/{mois}", mois))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.erreurs.length()").value(1))
                    .andExpect(jsonPath("$.erreurs[0].champ").value("mois"))
                    .andExpect(jsonPath("$.erreurs[0].message").value("valeur illisible"));

            verifyNoInteractions(predictionService);
        }
    }

    private static Repartition repartition(String besoin, String envie, String epargne) {
        return new Repartition(new BigDecimal(besoin), new BigDecimal(envie), new BigDecimal(epargne));
    }
}
