package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.lemeuralex.prediction_depenses.utilisateur.SuppressionCompteRequest;
import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurRequest;
import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurResponse;
import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(UtilisateurController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(CookieConnexion.class)
@ExtendWith(OutputCaptureExtension.class)
class UtilisateurControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UtilisateurService utilisateurService;

    @Nested
    class Create {

        @Nested
        class Accepte {

            @Test
            void utilisateur_valide_sans_location() throws Exception {
                given(utilisateurService.createUtilisateur(
                                new UtilisateurRequest("alice@exemple.fr", "correct cheval pile")))
                        .willReturn(new UtilisateurResponse("alice@exemple.fr"));

                inscrire("  Alice@exemple.fr ", "correct cheval pile")
                        .andExpect(status().isCreated())
                        .andExpect(header().doesNotExist("Location"))
                        // Strict : aucun autre champ que l'email
                        .andExpect(content().json("{ \"email\": \"alice@exemple.fr\" }", JsonCompareMode.STRICT));
            }
        }

        @Nested
        class Refuse {

            @Test
            void email_mal_forme(CapturedOutput logs) throws Exception {
                verifierRefus(inscrire("alice.exemple.fr", "correct cheval pile"), "email");

                assertThat(logs).doesNotContain("alice.exemple.fr", "correct cheval pile");
            }

            @Test
            void mot_de_passe_trop_court(CapturedOutput logs) throws Exception {
                verifierRefus(inscrire("alice@exemple.fr", "cheval pile"), "motDePasse");

                assertThat(logs).doesNotContain("alice@exemple.fr", "cheval pile");
            }
        }
    }

    @Nested
    class Read {

        @Nested
        class Accepte {

            @Test
            void utilisateur_connecte() throws Exception {
                given(utilisateurService.getUtilisateurConnecte())
                        .willReturn(new UtilisateurResponse("alice@exemple.fr"));

                mockMvc.perform(get("/api/utilisateurs/moi"))
                        .andExpect(status().isOk())
                        .andExpect(content().json("{ \"email\": \"alice@exemple.fr\" }", JsonCompareMode.STRICT));
            }
        }
    }

    @Nested
    class Delete {

        @Nested
        class Accepte {

            @Test
            void mot_de_passe_correct_avec_cookie_supprime() throws Exception {
                deleteCompte("{ \"motDePasse\": \"correct cheval pile\" }")
                        .andExpect(status().isNoContent())
                        .andExpect(cookie().value("JETON", ""))
                        .andExpect(cookie().maxAge("JETON", 0))
                        .andExpect(content().string(""));

                verify(utilisateurService)
                        .deleteUtilisateurConnecte(new SuppressionCompteRequest("correct cheval pile"));
            }
        }

        @Nested
        class Refuse {

            @Test
            void mauvais_mot_de_passe_sans_cause_revelee() throws Exception {
                willThrow(new AccessDeniedException("Mot de passe incorrect"))
                        .given(utilisateurService)
                        .deleteUtilisateurConnecte(new SuppressionCompteRequest("mauvais cheval pile"));

                deleteCompte("{ \"motDePasse\": \"mauvais cheval pile\" }")
                        .andExpect(status().isForbidden())
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.title").value("Accès refusé"))
                        .andExpect(jsonPath("$.detail").doesNotExist())
                        .andExpect(header().doesNotExist("Set-Cookie"));
            }

            @Test
            void mot_de_passe_absent() throws Exception {
                verifierRefus(deleteCompte("{}"), "motDePasse");
            }

            @Test
            void mot_de_passe_de_73_octets() throws Exception {
                verifierRefus(deleteCompte("{ \"motDePasse\": \"" + "a".repeat(73) + "\" }"), "motDePasse");
            }
        }

        private ResultActions deleteCompte(String corps) throws Exception {
            return mockMvc.perform(post("/api/utilisateurs/moi/suppression")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(corps));
        }
    }

    private ResultActions inscrire(String email, String motDePasse) throws Exception {
        return mockMvc.perform(post("/api/utilisateurs")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "email": "%s", "motDePasse": "%s" }
                        """.formatted(email, motDePasse)));
    }

    private void verifierRefus(ResultActions reponse, String champ) throws Exception {
        reponse.andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.erreurs.length()").value(1))
                .andExpect(jsonPath("$.erreurs[0].champ").value(champ))
                .andExpect(jsonPath("$.erreurs[0].message").isNotEmpty())
                .andExpect(content().string(not(containsString("exemple.fr"))))
                .andExpect(content().string(not(containsString("cheval pile"))));

        verifyNoInteractions(utilisateurService);
    }
}
