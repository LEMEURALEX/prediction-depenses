package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.lemeuralex.prediction_depenses.utilisateur.ConnexionRequest;
import com.github.lemeuralex.prediction_depenses.utilisateur.DemonstrationIndisponibleException;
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
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(ConnexionController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(CookieConnexion.class)
@ExtendWith(OutputCaptureExtension.class)
class ConnexionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UtilisateurService utilisateurService;

    @MockitoBean
    private JetonConnexion jetonConnexion;

    @Nested
    class Create {

        @Nested
        class Accepte {

            @Test
            void identifiants_valides() throws Exception {
                given(utilisateurService.authentifier(new ConnexionRequest("alice@exemple.fr", "correct cheval pile")))
                        .willReturn(7L);
                given(jetonConnexion.createJeton(7L)).willReturn("jeton-signe");

                connecter("  Alice@exemple.fr ", "correct cheval pile")
                        .andExpect(status().isNoContent())
                        .andExpect(cookie().value("JETON", "jeton-signe"))
                        .andExpect(content().string(""));
            }

            @Test
            void demonstration_active() throws Exception {
                given(utilisateurService.getIdCompteDemonstration()).willReturn(7L);
                given(jetonConnexion.createJeton(7L)).willReturn("jeton-signe");

                mockMvc.perform(post("/api/connexion/demonstration"))
                        .andExpect(status().isNoContent())
                        .andExpect(cookie().value("JETON", "jeton-signe"))
                        .andExpect(content().string(""));
            }
        }

        @Nested
        class Refuse {

            @Test
            void identifiants_invalides() throws Exception {
                given(utilisateurService.authentifier(new ConnexionRequest("alice@exemple.fr", "mauvais")))
                        .willThrow(new BadCredentialsException("Identifiants invalides"));

                connecter("alice@exemple.fr", "mauvais")
                        .andExpect(status().isUnauthorized())
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.detail")
                                .value("Identifiants invalides ou trop d'essais : réessayez plus tard"))
                        .andExpect(header().doesNotExist("Set-Cookie"));
            }

            @Test
            void demonstration_indisponible() throws Exception {
                given(utilisateurService.getIdCompteDemonstration())
                        .willThrow(new DemonstrationIndisponibleException());

                mockMvc.perform(post("/api/connexion/demonstration"))
                        .andExpect(status().isNotFound())
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.title").value("Démonstration indisponible"))
                        .andExpect(header().doesNotExist("Set-Cookie"));
            }

            @Test
            void email_mal_forme(CapturedOutput logs) throws Exception {
                connecter("alice.exemple.fr", "correct cheval pile")
                        .andExpect(status().isBadRequest())
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.erreurs.length()").value(1))
                        .andExpect(jsonPath("$.erreurs[0].champ").value("email"))
                        .andExpect(content().string(not(containsString("exemple.fr"))))
                        .andExpect(content().string(not(containsString("cheval pile"))));

                verifyNoInteractions(utilisateurService);
                assertThat(logs).doesNotContain("alice.exemple.fr", "correct cheval pile");
            }
        }
    }

    @Nested
    class Read {

        @Nested
        class Accepte {

            @Test
            void demonstration_active() throws Exception {
                mockMvc.perform(get("/api/connexion/demonstration"))
                        .andExpect(status().isNoContent())
                        .andExpect(header().doesNotExist("Set-Cookie"));
            }
        }

        @Nested
        class Refuse {

            @Test
            void demonstration_inactive() throws Exception {
                willThrow(new DemonstrationIndisponibleException())
                        .given(utilisateurService)
                        .verifierDemonstrationActive();

                mockMvc.perform(get("/api/connexion/demonstration")).andExpect(status().isNotFound());
            }
        }
    }

    @Nested
    class Delete {

        @Nested
        class Accepte {

            @Test
            void cookie_supprime() throws Exception {
                mockMvc.perform(post("/api/deconnexion"))
                        .andExpect(status().isNoContent())
                        .andExpect(cookie().value("JETON", ""))
                        .andExpect(cookie().maxAge("JETON", 0));
            }
        }
    }

    private ResultActions connecter(String email, String motDePasse) throws Exception {
        return mockMvc.perform(
                post("/api/connexion").contentType(MediaType.APPLICATION_JSON).content("""
                        { "email": "%s", "motDePasse": "%s" }
                        """.formatted(
                                email, motDePasse)));
    }
}
