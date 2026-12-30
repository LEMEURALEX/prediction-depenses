package com.github.lemeuralex.prediction_depenses.utilisateur;

import static com.github.lemeuralex.prediction_depenses.JetonCsrf.jetonCsrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.lemeuralex.prediction_depenses.TestcontainersConfiguration;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.LimiteEssais;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.UtilisateurRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Limite commune à la connexion et à la suppression du compte, avec la vraie chaîne de filtres. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class EssaisMotDePasseTest {

    private static final String ALICE = "alice@exemple.fr";
    private static final String INCONNU = "inconnu@exemple.fr";
    private static final String MOT_DE_PASSE = "correct cheval pile";
    private static final String MAUVAIS_MOT_DE_PASSE = "mauvais cheval pile";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UtilisateurService utilisateurService;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private LimiteEssais limiteEssais;

    @BeforeEach
    void preparer() {
        // Compteurs partagés avec les autres classes de test, qui peuvent y laisser des essais
        limiteEssais.reinitialiser(ALICE);
        limiteEssais.reinitialiser(INCONNU);
        utilisateurService.createUtilisateur(new UtilisateurRequest(ALICE, MOT_DE_PASSE));
    }

    @AfterEach
    void nettoyer() {
        limiteEssais.reinitialiser(ALICE);
        limiteEssais.reinitialiser(INCONNU);
        utilisateurRepository.findByEmail(ALICE).ifPresent(utilisateurRepository::delete);
    }

    @Nested
    class Accepte {

        @Test
        void cinquieme_essai_correct_remet_compteur_a_zero() throws Exception {
            echouerConnexions(ALICE, 4);
            connecter(ALICE, MOT_DE_PASSE).andExpect(status().isNoContent());

            echouerConnexions(ALICE, 4);
            connecter(ALICE, MOT_DE_PASSE).andExpect(status().isNoContent());
        }
    }

    @Nested
    class Refuse {

        @Test
        void sixieme_connexion_meme_avec_mot_de_passe_correct() throws Exception {
            echouerConnexions(ALICE, 5);

            verifierTropDeTentatives(connecter(ALICE, MOT_DE_PASSE));
        }

        @Test
        void email_inconnu_avec_meme_reponse() throws Exception {
            echouerConnexions(ALICE, 5);
            echouerConnexions(INCONNU, 5);

            assertThat(verifierTropDeTentatives(connecter(INCONNU, MOT_DE_PASSE)))
                    .isNotEmpty()
                    .isEqualTo(verifierTropDeTentatives(connecter(ALICE, MOT_DE_PASSE)));
        }

        @Test
        void suppression_apres_essais_sur_deux_endpoints() throws Exception {
            Cookie jeton =
                    connecter(ALICE, MOT_DE_PASSE).andReturn().getResponse().getCookie("JETON");
            echouerConnexions(ALICE, 3);
            deleteCompte(jeton, MAUVAIS_MOT_DE_PASSE).andExpect(status().isForbidden());
            deleteCompte(jeton, MAUVAIS_MOT_DE_PASSE).andExpect(status().isForbidden());

            verifierTropDeTentatives(deleteCompte(jeton, MOT_DE_PASSE));

            assertThat(utilisateurRepository.findByEmail(ALICE)).isPresent();
        }
    }

    private void echouerConnexions(String email, int nombre) throws Exception {
        for (int i = 0; i < nombre; i++) {
            connecter(email, MAUVAIS_MOT_DE_PASSE).andExpect(status().isUnauthorized());
        }
    }

    private String verifierTropDeTentatives(ResultActions reponse) throws Exception {
        var resultat = reponse.andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.title").value("Trop de tentatives"))
                .andExpect(jsonPath("$.detail").value("Réessayez plus tard ou contactez un administrateur"))
                .andExpect(cookie().doesNotExist("JETON"))
                .andReturn()
                .getResponse();
        assertThat(Integer.parseInt(resultat.getHeader("Retry-After"))).isBetween(1, 900);
        return resultat.getContentAsString();
    }

    private ResultActions connecter(String email, String motDePasse) throws Exception {
        return envoyer(post("/api/connexion"), """
                { "email": "%s", "motDePasse": "%s" }
                """.formatted(email, motDePasse));
    }

    private ResultActions deleteCompte(Cookie jeton, String motDePasse) throws Exception {
        return envoyer(post("/api/utilisateurs/moi/suppression").cookie(jeton), """
                { "motDePasse": "%s" }
                """.formatted(motDePasse));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String corps) throws Exception {
        return mockMvc.perform(requete.with(jetonCsrf(mockMvc))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corps));
    }
}
