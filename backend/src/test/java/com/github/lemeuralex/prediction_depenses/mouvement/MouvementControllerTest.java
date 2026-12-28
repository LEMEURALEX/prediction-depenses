package com.github.lemeuralex.prediction_depenses.mouvement;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import org.springframework.test.web.servlet.ResultActions;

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
                            """, "montant");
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
                            """, "categorie");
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
                            """, "categorie");
        }

        @Test
        void la_lecture_d_un_id_inconnu() throws Exception {
            given(mouvementService.findMouvementById(42L)).willThrow(new MouvementIntrouvableException(42L));

            verifierIntrouvable(mockMvc.perform(get("/api/mouvements/42")));
        }

        @Test
        void la_suppression_d_un_id_inconnu() throws Exception {
            willThrow(new MouvementIntrouvableException(42L)).given(mouvementService).deleteMouvement(42L);

            verifierIntrouvable(mockMvc.perform(delete("/api/mouvements/42")));
        }

        @Test
        void un_json_illisible() throws Exception {
            mockMvc.perform(post("/api/mouvements")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{ \"libelle\": "))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        }

        @Test
        void un_id_non_numerique() throws Exception {
            mockMvc.perform(get("/api/mouvements/abc"))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        }

        @Test
        void une_erreur_inattendue_sans_detail_technique() throws Exception {
            given(mouvementService.findMouvementById(1L)).willThrow(new RuntimeException("secret interne"));

            mockMvc.perform(get("/api/mouvements/1"))
                    .andExpect(status().isInternalServerError())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.title").value("Erreur interne"))
                    .andExpect(jsonPath("$.detail").doesNotExist())
                    .andExpect(content().string(not(containsString("secret interne"))));
        }
    }

    private void verifierIntrouvable
(ResultActions reponse) throws Exception {
        reponse.andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Mouvement introuvable"))
                .andExpect(jsonPath("$.detail").value("Aucun mouvement avec l'id 42"));
    }

    private void verifierRefus(String corps, String champ) throws Exception {
        mockMvc.perform(post("/api/mouvements")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corps))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.erreurs.length()").value(1))
                .andExpect(jsonPath("$.erreurs[0].champ").value(champ))
                .andExpect(jsonPath("$.erreurs[0].message").isNotEmpty());

        verify(mouvementService, never()).createMouvement(any());
    }
}
