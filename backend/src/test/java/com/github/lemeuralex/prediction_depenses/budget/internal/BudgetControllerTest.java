package com.github.lemeuralex.prediction_depenses.budget.internal;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.lemeuralex.prediction_depenses.budget.BudgetMensuel;
import com.github.lemeuralex.prediction_depenses.budget.BudgetService;
import com.github.lemeuralex.prediction_depenses.budget.Repartition;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BudgetController.class)
class BudgetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BudgetService budgetService;

    @Nested
    class Accepte {

        @Test
        void mois_valide() throws Exception {
            YearMonth mois = YearMonth.of(2026, 12);
            given(budgetService.getBudgetMensuel(mois))
                    .willReturn(new BudgetMensuel(
                            mois,
                            new BigDecimal("2000.00"),
                            repartition("1000.00", "600.00", "400.00"),
                            repartition("650.00", "45.00", "200.00"),
                            repartition("350.00", "555.00", "200.00"),
                            new BigDecimal("1105.00")));

            // Comparaison stricte : aucun champ en plus ni en moins
            mockMvc.perform(get("/api/budget/2026-12"))
                    .andExpect(status().isOk())
                    .andExpect(content().json("""
                            {
                              "mois": "2026-12",
                              "revenus": 2000.00,
                              "cible": { "besoin": 1000.00, "envie": 600.00, "epargne": 400.00 },
                              "reel": { "besoin": 650.00, "envie": 45.00, "epargne": 200.00 },
                              "ecart": { "besoin": 350.00, "envie": 555.00, "epargne": 200.00 },
                              "reste": 1105.00
                            }
                            """, JsonCompareMode.STRICT));
        }

        @ParameterizedTest
        @ValueSource(strings = {"2000-01", "2100-12"})
        void mois_limite(String mois) throws Exception {
            mockMvc.perform(get("/api/budget/{mois}", mois)).andExpect(status().isOk());

            verify(budgetService).getBudgetMensuel(YearMonth.parse(mois));
        }

        @Test
        void historique_valide() throws Exception {
            given(budgetService.getHistorique(YearMonth.of(2026, 12), 2))
                    .willReturn(List.of(budget(YearMonth.of(2026, 11)), budget(YearMonth.of(2026, 12))));

            // Comparaison stricte : ordre des mois compris
            mockMvc.perform(get("/api/budget/historique")
                            .param("jusqua", "2026-12")
                            .param("nombreMois", "2"))
                    .andExpect(status().isOk())
                    .andExpect(content().json("""
                            [
                              {
                                "mois": "2026-11",
                                "revenus": 1000.00,
                                "cible": { "besoin": 500.00, "envie": 300.00, "epargne": 200.00 },
                                "reel": { "besoin": 400.00, "envie": 100.00, "epargne": 50.00 },
                                "ecart": { "besoin": 100.00, "envie": 200.00, "epargne": 150.00 },
                                "reste": 450.00
                              },
                              {
                                "mois": "2026-12",
                                "revenus": 1000.00,
                                "cible": { "besoin": 500.00, "envie": 300.00, "epargne": 200.00 },
                                "reel": { "besoin": 400.00, "envie": 100.00, "epargne": 50.00 },
                                "ecart": { "besoin": 100.00, "envie": 200.00, "epargne": 150.00 },
                                "reste": 450.00
                              }
                            ]
                            """, JsonCompareMode.STRICT));
        }

        @Test
        void historique_sans_nombre_mois() throws Exception {
            mockMvc.perform(get("/api/budget/historique").param("jusqua", "2026-12"))
                    .andExpect(status().isOk());

            verify(budgetService).getHistorique(YearMonth.of(2026, 12), 6);
        }

        @ParameterizedTest
        @ValueSource(ints = {1, 24})
        void historique_nombre_mois_limite(int nombreMois) throws Exception {
            mockMvc.perform(get("/api/budget/historique")
                            .param("jusqua", "2026-12")
                            .param("nombreMois", String.valueOf(nombreMois)))
                    .andExpect(status().isOk());

            verify(budgetService).getHistorique(YearMonth.of(2026, 12), nombreMois);
        }

        @ParameterizedTest
        @ValueSource(strings = {"2000-01", "2100-12"})
        void historique_jusqua_limite(String jusqua) throws Exception {
            mockMvc.perform(get("/api/budget/historique").param("jusqua", jusqua))
                    .andExpect(status().isOk());

            verify(budgetService).getHistorique(YearMonth.parse(jusqua), 6);
        }
    }

    @Nested
    class Refuse {

        @ParameterizedTest
        @ValueSource(strings = {"1999-12", "2101-01", "+999999999-01"})
        void mois_hors_plage(String mois) throws Exception {
            mockMvc.perform(get("/api/budget/{mois}", mois))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.erreurs.length()").value(1))
                    .andExpect(jsonPath("$.erreurs[0].champ").value("mois"))
                    .andExpect(jsonPath("$.erreurs[0].message").isNotEmpty());

            verifyNoInteractions(budgetService);
        }

        @ParameterizedTest
        @ValueSource(strings = {"2026-13", "abc"})
        void mois_invalide(String mois) throws Exception {
            mockMvc.perform(get("/api/budget/{mois}", mois))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.erreurs.length()").value(1))
                    .andExpect(jsonPath("$.erreurs[0].champ").value("mois"))
                    .andExpect(jsonPath("$.erreurs[0].message").value("valeur illisible"));

            verifyNoInteractions(budgetService);
        }

        @ParameterizedTest
        @CsvSource({
            "0, le nombre de mois doit être supérieur ou égal à 1",
            "25, le nombre de mois doit être inférieur ou égal à 24"
        })
        void historique_nombre_mois_hors_plage(String nombreMois, String message) throws Exception {
            mockMvc.perform(get("/api/budget/historique")
                            .param("jusqua", "2026-12")
                            .param("nombreMois", nombreMois))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.erreurs.length()").value(1))
                    .andExpect(jsonPath("$.erreurs[0].champ").value("nombreMois"))
                    .andExpect(jsonPath("$.erreurs[0].message").value(message));

            verifyNoInteractions(budgetService);
        }

        @ParameterizedTest
        @CsvSource({
            "0, le nombre de mois doit être supérieur ou égal à 1",
            "25, le nombre de mois doit être inférieur ou égal à 24"
        })
        void historique_nombre_mois_hors_plage_avec_langue_anglaise(String nombreMois, String message)
                throws Exception {
            mockMvc.perform(get("/api/budget/historique")
                            .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
                            .param("jusqua", "2026-12")
                            .param("nombreMois", nombreMois))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.erreurs.length()").value(1))
                    .andExpect(jsonPath("$.erreurs[0].champ").value("nombreMois"))
                    .andExpect(jsonPath("$.erreurs[0].message").value(message));

            verifyNoInteractions(budgetService);
        }

        @ParameterizedTest
        @ValueSource(strings = {"abc"})
        void historique_nombre_mois_invalide(String nombreMois) throws Exception {
            mockMvc.perform(get("/api/budget/historique")
                            .param("jusqua", "2026-12")
                            .param("nombreMois", nombreMois))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.erreurs.length()").value(1))
                    .andExpect(jsonPath("$.erreurs[0].champ").value("nombreMois"))
                    .andExpect(jsonPath("$.erreurs[0].message").value("valeur illisible"));

            verifyNoInteractions(budgetService);
        }

        @Test
        void historique_jusqua_absent() throws Exception {
            mockMvc.perform(get("/api/budget/historique"))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.erreurs.length()").value(1))
                    .andExpect(jsonPath("$.erreurs[0].champ").value("jusqua"))
                    .andExpect(jsonPath("$.erreurs[0].message").value("paramètre obligatoire"));

            verifyNoInteractions(budgetService);
        }

        @ParameterizedTest
        @ValueSource(strings = {"1999-12", "2101-01"})
        void historique_jusqua_hors_plage(String jusqua) throws Exception {
            mockMvc.perform(get("/api/budget/historique").param("jusqua", jusqua))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.erreurs.length()").value(1))
                    .andExpect(jsonPath("$.erreurs[0].champ").value("jusqua"))
                    .andExpect(jsonPath("$.erreurs[0].message").isNotEmpty());

            verifyNoInteractions(budgetService);
        }

        @ParameterizedTest
        @ValueSource(strings = {"2026-13", "abc"})
        void historique_jusqua_invalide(String jusqua) throws Exception {
            mockMvc.perform(get("/api/budget/historique").param("jusqua", jusqua))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.erreurs.length()").value(1))
                    .andExpect(jsonPath("$.erreurs[0].champ").value("jusqua"))
                    .andExpect(jsonPath("$.erreurs[0].message").value("valeur illisible"));

            verifyNoInteractions(budgetService);
        }
    }

    private static BudgetMensuel budget(YearMonth mois) {
        return new BudgetMensuel(
                mois,
                new BigDecimal("1000.00"),
                repartition("500.00", "300.00", "200.00"),
                repartition("400.00", "100.00", "50.00"),
                repartition("100.00", "200.00", "150.00"),
                new BigDecimal("450.00"));
    }

    private static Repartition repartition(String besoin, String envie, String epargne) {
        return new Repartition(new BigDecimal(besoin), new BigDecimal(envie), new BigDecimal(epargne));
    }
}
