package com.github.lemeuralex.prediction_depenses.budget;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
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
        void revenu_valide() throws Exception {
            given(budgetService.getRepartition(new BigDecimal("2000")))
                    .willReturn(new Repartition(
                            new BigDecimal("1000.00"),
                            new BigDecimal("600.00"),
                            new BigDecimal("400.00")));

            mockMvc.perform(get("/api/budget/repartition?revenu=2000"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.besoin").value(1000.00))
                    .andExpect(jsonPath("$.envie").value(600.00))
                    .andExpect(jsonPath("$.epargne").value(400.00));
        }
    }

    @Nested
    class Refuse {

        @Test
        void revenu_non_numerique() throws Exception {
            mockMvc.perform(get("/api/budget/repartition?revenu=abc"))
                    .andExpect(status().isBadRequest());

            verify(budgetService, never()).getRepartition(any());
        }
    }
}
