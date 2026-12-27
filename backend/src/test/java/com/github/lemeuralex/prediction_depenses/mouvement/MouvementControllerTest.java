package com.github.lemeuralex.prediction_depenses.mouvement;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MouvementController.class)
class MouvementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MouvementService mouvementService;

    @Nested
    class Accepte {

        @Test
        void un_mouvement_valide_avec_location() throws Exception {
            MouvementRequest mouvementRequest = new MouvementRequest(
                    "Loyer",
                    new BigDecimal("650.00"),
                    Sens.DEPENSE,
                    Recurrence.FIXE,
                    Categorie.BESOIN,
                    LocalDate.of(2026, 12, 5));

            given(mouvementService.createMouvement((mouvementRequest)))
                    .willReturn(new MouvementResponse(
                            1L,
                            "Loyer",
                            new BigDecimal("650.00"),
                            Sens.DEPENSE,
                            Recurrence.FIXE,
                            Categorie.BESOIN,
                            LocalDate.of(2026, 12, 5)));

            mockMvc.perform(post("/api/mouvements")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                              "libelle": "Loyer",
                              "montant": 650.00,
                              "sens": "DEPENSE",
                              "recurrence": "FIXE",
                              "categorie": "BESOIN",
                              "dateMouvement": "2026-12-05"
                            }
                            """))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", endsWith("/api/mouvements/1")))
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.libelle").value("Loyer"))
                    .andExpect(jsonPath("$.montant").value(650.00))
                    .andExpect(jsonPath("$.sens").value("DEPENSE"))
                    .andExpect(jsonPath("$.recurrence").value("FIXE"))
                    .andExpect(jsonPath("$.categorie").value("BESOIN"));

            verify(mouvementService).createMouvement(mouvementRequest);
        }
    }

    @Nested
    class Refuse {

        @Test
        void un_montant_negatif() throws Exception {
            verifierRefus("""
                            {
                              "libelle": "Loyer",
                              "montant": -650.00,
                              "sens": "DEPENSE",
                              "recurrence": "FIXE",
                              "categorie": "BESOIN",
                              "dateMouvement": "2026-12-05"
                            }
                            """);
        }

        @Test
        void une_depense_sans_categorie() throws Exception {
            verifierRefus("""
                            {
                              "libelle": "Loyer",
                              "montant": 650.00,
                              "sens": "DEPENSE",
                              "recurrence": "FIXE",
                              "dateMouvement": "2026-12-05"
                            }
                            """);
        }

        @Test
        void une_entree_avec_categorie() throws Exception {
            verifierRefus("""
                            {
                              "libelle": "Loyer",
                              "montant": 650.00,
                              "sens": "ENTREE",
                              "recurrence": "FIXE",
                              "categorie": "BESOIN",
                              "dateMouvement": "2026-12-05"
                            }
                            """);
        }
    }

    private void verifierRefus(String corps) throws Exception {
        mockMvc.perform(post("/api/mouvements")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corps))
                .andExpect(status().isBadRequest());

        verify(mouvementService, never()).createMouvement(any());
    }
}
