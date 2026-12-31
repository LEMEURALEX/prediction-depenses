package com.github.lemeuralex.prediction_depenses.mouvement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.lemeuralex.prediction_depenses.mouvement.Categorie;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementIntrouvableException;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementRequest;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementResponse;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementService;
import com.github.lemeuralex.prediction_depenses.mouvement.Recurrence;
import com.github.lemeuralex.prediction_depenses.mouvement.Sens;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.DataException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(MouvementController.class)
@AutoConfigureMockMvc(addFilters = false)
@ExtendWith(OutputCaptureExtension.class)
class MouvementControllerTest {

    private static final String CORPS_VALIDE = """
            {
              "libelle": "Loyer",
              "montant": 700.00,
              "sens": "DEPENSE",
              "recurrence": "FIXE",
              "categorie": "BESOIN",
              "dateMouvement": "2026-12-05"
            }
            """;

    private static final MouvementResponse LOYER = new MouvementResponse(
            1L,
            "Loyer",
            new BigDecimal("650.00"),
            Sens.DEPENSE,
            Recurrence.FIXE,
            Categorie.BESOIN,
            LocalDate.of(2026, 12, 5),
            null);

    private static final MouvementRequest REQUETE_AVEC_DATE_FIN = new MouvementRequest(
            "Loyer",
            new BigDecimal("650.00"),
            Sens.DEPENSE,
            Recurrence.FIXE,
            Categorie.BESOIN,
            LocalDate.of(2026, 12, 5),
            LocalDate.of(2027, 6, 30));

    private static final MouvementResponse REPONSE_AVEC_DATE_FIN = new MouvementResponse(
            1L,
            "Loyer",
            new BigDecimal("650.00"),
            Sens.DEPENSE,
            Recurrence.FIXE,
            Categorie.BESOIN,
            LocalDate.of(2026, 12, 5),
            LocalDate.of(2027, 6, 30));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MouvementService mouvementService;

    @Nested
    class Create {

        @Nested
        class Accepte {

            @Test
            void mouvement_valide_avec_location() throws Exception {
                MouvementRequest mouvementRequest = new MouvementRequest(
                        "Loyer",
                        new BigDecimal("650.00"),
                        Sens.DEPENSE,
                        Recurrence.FIXE,
                        Categorie.BESOIN,
                        LocalDate.of(2026, 12, 5),
                        null);

                given(mouvementService.createMouvement((mouvementRequest)))
                        .willReturn(new MouvementResponse(
                                1L,
                                "Loyer",
                                new BigDecimal("650.00"),
                                Sens.DEPENSE,
                                Recurrence.FIXE,
                                Categorie.BESOIN,
                                LocalDate.of(2026, 12, 5),
                                null));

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

            @Test
            void fixe_avec_date_fin() throws Exception {
                given(mouvementService.createMouvement(REQUETE_AVEC_DATE_FIN)).willReturn(REPONSE_AVEC_DATE_FIN);

                mockMvc.perform(post("/api/mouvements")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(corpsAvecDateFin("FIXE", "2027-06-30")))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.dateFin").value("2027-06-30"));
            }
        }

        @Nested
        class Refuse {

            @Test
            void montant_negatif() throws Exception {
                verifierRefus(post("/api/mouvements"), """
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
            void montant_negatif_avec_langue_anglaise() throws Exception {
                mockMvc.perform(post("/api/mouvements")
                                .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(CORPS_VALIDE.replace("700.00", "-700.00")))
                        .andExpect(status().isBadRequest())
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.erreurs.length()").value(1))
                        .andExpect(jsonPath("$.erreurs[0].champ").value("montant"))
                        .andExpect(jsonPath("$.erreurs[0].message").value("le montant doit être supérieur à 0"));

                verifyNoInteractions(mouvementService);
            }

            @Test
            void depense_sans_categorie() throws Exception {
                verifierRefus(post("/api/mouvements"), """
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
            void entree_avec_categorie() throws Exception {
                verifierRefus(post("/api/mouvements"), """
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
            void ponctuel_avec_date_fin() throws Exception {
                verifierRefus(post("/api/mouvements"), corpsAvecDateFin("PONCTUEL", "2027-06-30"), "dateFin");
            }

            @ParameterizedTest
            @ValueSource(strings = {"1999-12-31", "2101-01-01"})
            void date_mouvement_hors_plage(String date) throws Exception {
                verifierRefus(post("/api/mouvements"), CORPS_VALIDE.replace("2026-12-05", date), "dateMouvement");
            }

            @Test
            void date_fin_hors_plage() throws Exception {
                verifierRefus(post("/api/mouvements"), corpsAvecDateFin("FIXE", "2101-01-01"), "dateFin");
            }

            @Test
            void date_fin_veille_de_date_mouvement() throws Exception {
                verifierRefus(post("/api/mouvements"), corpsAvecDateFin("FIXE", "2026-12-04"), "dateFin");
            }

            @Test
            void json_illisible() throws Exception {
                mockMvc.perform(post("/api/mouvements")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{ \"libelle\": "))
                        .andExpect(status().isBadRequest())
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
            }

            @Test
            void contrainte_sql_violee(CapturedOutput logs) throws Exception {
                String message = "ERROR: new row violates check constraint\n"
                        + "  Detail: Failing row contains (1, Secret, 999.99, DEPENSE)";
                SQLException erreurSql = new SQLException(message, "23514");

                verifierConflit(new DataIntegrityViolationException(
                        message, new ConstraintViolationException(message, erreurSql, "mouvement_salaire_check")));

                assertThat(logs)
                        .contains("mouvement_salaire_check", "23514")
                        .doesNotContain("Failing row contains", "Secret", "999.99");
            }

            @Test
            void valeur_refusee_sans_contrainte_nommee(CapturedOutput logs) throws Exception {
                String message = "ERROR: value too long, Secret, 999.99";
                SQLException erreurSql = new SQLException(message, "22001");

                verifierConflit(new DataIntegrityViolationException(message, new DataException(message, erreurSql)));

                assertThat(logs).contains("inconnue", "22001").doesNotContain("Secret", "999.99");
            }

            @Test
            void donnee_refusee_sans_erreur_sql(CapturedOutput logs) throws Exception {
                verifierConflit(new DataIntegrityViolationException("Secret, 999.99"));

                assertThat(logs)
                        .contains("contrainte : inconnue, SQLState : inconnu")
                        .doesNotContain("Secret", "999.99");
            }
        }
    }

    @Nested
    class Read {

        @Nested
        class Accepte {

            @Test
            void id_connu() throws Exception {
                given(mouvementService.findMouvementById(1L)).willReturn(LOYER);

                mockMvc.perform(get("/api/mouvements/1"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.id").value(1))
                        .andExpect(jsonPath("$.libelle").value("Loyer"))
                        .andExpect(jsonPath("$.montant").value(650.00))
                        .andExpect(jsonPath("$.sens").value("DEPENSE"))
                        .andExpect(jsonPath("$.recurrence").value("FIXE"))
                        .andExpect(jsonPath("$.categorie").value("BESOIN"))
                        .andExpect(jsonPath("$.dateMouvement").value("2026-12-05"));
            }

            @Test
            void mois_valide() throws Exception {
                given(mouvementService.findMouvementsByMois(YearMonth.of(2026, 12)))
                        .willReturn(List.of(LOYER));

                mockMvc.perform(get("/api/mouvements?mois=2026-12"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.length()").value(1))
                        .andExpect(jsonPath("$[0].id").value(1));

                verify(mouvementService, never()).getAllMouvements();
            }

            @ParameterizedTest
            @ValueSource(strings = {"2000-01", "2100-12"})
            void mois_limite(String mois) throws Exception {
                mockMvc.perform(get("/api/mouvements").param("mois", mois)).andExpect(status().isOk());

                verify(mouvementService).findMouvementsByMois(YearMonth.parse(mois));
            }

            @Test
            void mois_non_precise() throws Exception {
                given(mouvementService.getAllMouvements()).willReturn(List.of(LOYER));

                mockMvc.perform(get("/api/mouvements"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.length()").value(1))
                        .andExpect(jsonPath("$[0].id").value(1));

                verify(mouvementService, never()).findMouvementsByMois(any());
            }
        }

        @Nested
        class Refuse {

            @ParameterizedTest
            @ValueSource(strings = {"1999-12", "2101-01", "+999999999-01"})
            void mois_hors_plage(String mois) throws Exception {
                mockMvc.perform(get("/api/mouvements").param("mois", mois))
                        .andExpect(status().isBadRequest())
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.erreurs.length()").value(1))
                        .andExpect(jsonPath("$.erreurs[0].champ").value("mois"))
                        .andExpect(jsonPath("$.erreurs[0].message").isNotEmpty());

                verifyNoInteractions(mouvementService);
            }

            @ParameterizedTest
            // " 999999999-01" : dans une query string, un + non encodé est décodé en espace
            @ValueSource(strings = {"2026-13", "abc", " 999999999-01"})
            void mois_invalide(String mois) throws Exception {
                mockMvc.perform(get("/api/mouvements").param("mois", mois))
                        .andExpect(status().isBadRequest())
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.erreurs.length()").value(1))
                        .andExpect(jsonPath("$.erreurs[0].champ").value("mois"))
                        .andExpect(jsonPath("$.erreurs[0].message").value("valeur illisible"));

                verifyNoInteractions(mouvementService);
            }

            @Test
            void id_inconnu() throws Exception {
                given(mouvementService.findMouvementById(42L)).willThrow(new MouvementIntrouvableException(42L));

                verifierIntrouvable(mockMvc.perform(get("/api/mouvements/42")));
            }

            @Test
            void id_non_numerique() throws Exception {
                mockMvc.perform(get("/api/mouvements/abc"))
                        .andExpect(status().isBadRequest())
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.erreurs.length()").value(1))
                        .andExpect(jsonPath("$.erreurs[0].champ").value("id"))
                        .andExpect(jsonPath("$.erreurs[0].message").value("valeur illisible"));
            }

            @Test
            void erreur_inattendue_sans_detail_technique(CapturedOutput logs) throws Exception {
                given(mouvementService.findMouvementById(1L))
                        .willThrow(new RuntimeException("secret interne", new IllegalStateException("secret interne")));

                mockMvc.perform(get("/api/mouvements/1"))
                        .andExpect(status().isInternalServerError())
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.title").value("Erreur interne"))
                        .andExpect(jsonPath("$.detail").doesNotExist())
                        .andExpect(content().string(not(containsString("secret interne"))));

                assertThat(logs)
                        .doesNotContain("secret interne")
                        .contains("Erreur interne", "java.lang.RuntimeException", "java.lang.IllegalStateException")
                        .contains("at " + MouvementControllerTest.class.getName());
            }
        }
    }

    @Nested
    class Update {

        @Nested
        class Accepte {

            @Test
            void mouvement_valide() throws Exception {
                MouvementRequest mouvementRequest = new MouvementRequest(
                        "Loyer",
                        new BigDecimal("700.00"),
                        Sens.DEPENSE,
                        Recurrence.FIXE,
                        Categorie.BESOIN,
                        LocalDate.of(2026, 12, 5),
                        null);

                given(mouvementService.updateMouvement(1L, mouvementRequest))
                        .willReturn(new MouvementResponse(
                                1L,
                                "Loyer",
                                new BigDecimal("700.00"),
                                Sens.DEPENSE,
                                Recurrence.FIXE,
                                Categorie.BESOIN,
                                LocalDate.of(2026, 12, 5),
                                null));

                mockMvc.perform(put("/api/mouvements/1")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(CORPS_VALIDE))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.id").value(1))
                        .andExpect(jsonPath("$.libelle").value("Loyer"))
                        .andExpect(jsonPath("$.montant").value(700.00))
                        .andExpect(jsonPath("$.sens").value("DEPENSE"))
                        .andExpect(jsonPath("$.recurrence").value("FIXE"))
                        .andExpect(jsonPath("$.categorie").value("BESOIN"))
                        .andExpect(jsonPath("$.dateMouvement").value("2026-12-05"));

                verify(mouvementService).updateMouvement(1L, mouvementRequest);
            }

            @Test
            void fixe_avec_date_fin() throws Exception {
                given(mouvementService.updateMouvement(1L, REQUETE_AVEC_DATE_FIN))
                        .willReturn(REPONSE_AVEC_DATE_FIN);

                mockMvc.perform(put("/api/mouvements/1")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(corpsAvecDateFin("FIXE", "2027-06-30")))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.dateFin").value("2027-06-30"));
            }
        }

        @Nested
        class Refuse {

            @Test
            void montant_negatif() throws Exception {
                verifierRefus(put("/api/mouvements/1"), """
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
            void entree_avec_categorie() throws Exception {
                verifierRefus(put("/api/mouvements/1"), """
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
            void ponctuel_avec_date_fin() throws Exception {
                verifierRefus(put("/api/mouvements/1"), corpsAvecDateFin("PONCTUEL", "2027-06-30"), "dateFin");
            }

            @ParameterizedTest
            @ValueSource(strings = {"1999-12-31", "2101-01-01"})
            void date_mouvement_hors_plage(String date) throws Exception {
                verifierRefus(put("/api/mouvements/1"), CORPS_VALIDE.replace("2026-12-05", date), "dateMouvement");
            }

            @Test
            void date_fin_hors_plage() throws Exception {
                verifierRefus(put("/api/mouvements/1"), corpsAvecDateFin("FIXE", "2101-01-01"), "dateFin");
            }

            @Test
            void date_fin_veille_de_date_mouvement() throws Exception {
                verifierRefus(put("/api/mouvements/1"), corpsAvecDateFin("FIXE", "2026-12-04"), "dateFin");
            }

            @Test
            void id_inconnu() throws Exception {
                given(mouvementService.updateMouvement(eq(42L), any()))
                        .willThrow(new MouvementIntrouvableException(42L));

                verifierIntrouvable(mockMvc.perform(put("/api/mouvements/42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPS_VALIDE)));
            }
        }
    }

    @Nested
    class Delete {

        @Nested
        class Accepte {

            @Test
            void id_connu() throws Exception {
                mockMvc.perform(delete("/api/mouvements/1"))
                        .andExpect(status().isNoContent())
                        .andExpect(content().string(""));

                verify(mouvementService).deleteMouvement(1L);
            }
        }

        @Nested
        class Refuse {

            @Test
            void id_inconnu() throws Exception {
                willThrow(new MouvementIntrouvableException(42L))
                        .given(mouvementService)
                        .deleteMouvement(42L);

                verifierIntrouvable(mockMvc.perform(delete("/api/mouvements/42")));
            }
        }
    }

    private static String corpsAvecDateFin(String recurrence, String dateFin) {
        return """
                {
                  "libelle": "Loyer",
                  "montant": 650.00,
                  "sens": "DEPENSE",
                  "recurrence": "%s",
                  "categorie": "BESOIN",
                  "dateMouvement": "2026-12-05",
                  "dateFin": "%s"
                }
                """.formatted(recurrence, dateFin);
    }

    private void verifierIntrouvable(ResultActions reponse) throws Exception {
        reponse.andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Mouvement introuvable"))
                .andExpect(jsonPath("$.detail").value("Aucun mouvement avec l'id 42"));
    }

    private void verifierConflit(DataIntegrityViolationException exception) throws Exception {
        given(mouvementService.createMouvement(any())).willThrow(exception);

        mockMvc.perform(post("/api/mouvements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPS_VALIDE))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Conflit avec les données existantes"))
                .andExpect(jsonPath("$.detail").doesNotExist())
                .andExpect(content().string(not(containsString("Secret"))))
                .andExpect(content().string(not(containsString("999.99"))));
    }

    private void verifierRefus(MockHttpServletRequestBuilder requete, String corps, String champ) throws Exception {
        mockMvc.perform(requete.contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.erreurs.length()").value(1))
                .andExpect(jsonPath("$.erreurs[0].champ").value(champ))
                .andExpect(jsonPath("$.erreurs[0].message").isNotEmpty());

        verifyNoInteractions(mouvementService);
    }
}
