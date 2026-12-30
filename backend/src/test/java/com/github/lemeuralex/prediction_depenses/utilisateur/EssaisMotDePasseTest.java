package com.github.lemeuralex.prediction_depenses.utilisateur;

import static com.github.lemeuralex.prediction_depenses.JetonCsrf.jetonCsrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.lemeuralex.prediction_depenses.TestcontainersConfiguration;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.Utilisateur;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.UtilisateurRepository;
import jakarta.servlet.http.Cookie;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Blocage après cinq échecs, commun à la connexion et à la suppression du compte, avec la vraie chaîne de filtres. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class EssaisMotDePasseTest {

    private static final String ALICE = "alice@exemple.fr";
    private static final String MOT_DE_PASSE = "correct cheval pile";
    private static final String MAUVAIS_MOT_DE_PASSE = "mauvais cheval pile";
    private static final Instant DEBUT = Instant.parse("2026-12-30T10:00:00Z");
    private static final Instant FIN_BLOCAGE = Instant.parse("2026-12-30T10:15:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UtilisateurService utilisateurService;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @MockitoBean
    private Clock horloge;

    @BeforeEach
    void preparer() {
        reglerHeure(DEBUT);
        utilisateurService.createUtilisateur(new UtilisateurRequest(ALICE, MOT_DE_PASSE));
    }

    @AfterEach
    void nettoyer() {
        // Pas de rollback automatique sans transaction de test
        utilisateurRepository.findByEmail(ALICE).ifPresent(utilisateurRepository::delete);
    }

    @Nested
    class Accepte {

        @Test
        void cinquieme_essai_correct_remet_compteur_a_zero() throws Exception {
            echouerConnexions(ALICE, 4);
            connecter(ALICE, MOT_DE_PASSE).andExpect(status().isNoContent());
            verifierEtat(null, 0);

            echouerConnexions(ALICE, 4);
            connecter(ALICE, MOT_DE_PASSE).andExpect(status().isNoContent());
        }

        @Test
        void mot_de_passe_correct_a_quinze_minutes_pile() throws Exception {
            echouerConnexions(ALICE, 5);

            reglerHeure(FIN_BLOCAGE);

            connecter(ALICE, MOT_DE_PASSE).andExpect(status().isNoContent());
            verifierEtat(null, 0);
        }

        @Test
        void quatre_nouveaux_echecs_apres_expiration() throws Exception {
            echouerConnexions(ALICE, 5);
            reglerHeure(FIN_BLOCAGE);

            echouerConnexions(ALICE, 4);

            connecter(ALICE, MOT_DE_PASSE).andExpect(status().isNoContent());
        }

        @Test
        void suppression_apres_expiration() throws Exception {
            Cookie jeton = seConnecter();
            echouerConnexions(ALICE, 5);
            reglerHeure(FIN_BLOCAGE);

            deleteCompte(jeton, MOT_DE_PASSE).andExpect(status().isNoContent());

            assertThat(utilisateurRepository.findByEmail(ALICE)).isEmpty();
        }

        @Test
        void jeton_cree_avant_blocage() throws Exception {
            Cookie jeton = seConnecter();
            echouerConnexions(ALICE, 5);

            mockMvc.perform(get("/api/utilisateurs/moi").cookie(jeton)).andExpect(status().isOk());
        }
    }

    @Nested
    class Refuse {

        @Test
        void compte_bloque_avec_meme_reponse_que_mauvais_mot_de_passe_et_email_inconnu() throws Exception {
            String mauvaisMotDePasse = verifierConnexionRefusee(connecter(ALICE, MAUVAIS_MOT_DE_PASSE));
            echouerConnexions(ALICE, 4);

            String compteBloque = verifierConnexionRefusee(connecter(ALICE, MOT_DE_PASSE));
            String emailInconnu = verifierConnexionRefusee(connecter("inconnu@exemple.fr", MOT_DE_PASSE));

            assertThat(compteBloque).isNotEmpty().isEqualTo(mauvaisMotDePasse).isEqualTo(emailInconnu);
            verifierEtat(FIN_BLOCAGE, 0);
        }

        @Test
        void mot_de_passe_correct_juste_avant_quinze_minutes() throws Exception {
            echouerConnexions(ALICE, 5);

            reglerHeure(FIN_BLOCAGE.minusMillis(1));

            connecter(ALICE, MOT_DE_PASSE).andExpect(status().isUnauthorized());
            verifierEtat(FIN_BLOCAGE, 0);
        }

        @Test
        void echecs_pendant_blocage_sans_prolongation() throws Exception {
            Cookie jeton = seConnecter();
            echouerConnexions(ALICE, 5);

            reglerHeure(DEBUT.plus(Duration.ofMinutes(10)));
            echouerConnexions(ALICE, 5);
            deleteCompte(jeton, MAUVAIS_MOT_DE_PASSE).andExpect(status().isForbidden());

            verifierEtat(FIN_BLOCAGE, 0);
        }

        @Test
        void cinq_nouveaux_echecs_apres_expiration() throws Exception {
            echouerConnexions(ALICE, 5);
            reglerHeure(FIN_BLOCAGE);

            echouerConnexions(ALICE, 5);

            connecter(ALICE, MOT_DE_PASSE).andExpect(status().isUnauthorized());
            verifierEtat(FIN_BLOCAGE.plus(Duration.ofMinutes(15)), 0);
        }

        @Test
        void compte_bloque_par_cinq_echecs_simultanes() {
            ConnexionRequest mauvaise = new ConnexionRequest(ALICE, MAUVAIS_MOT_DE_PASSE);

            try (ExecutorService executeur = Executors.newFixedThreadPool(5)) {
                for (int i = 0; i < 5; i++) {
                    executeur.submit(() -> utilisateurService.authentifier(mauvaise));
                }
            }

            verifierEtat(FIN_BLOCAGE, 0);
        }

        @Test
        void suppression_apres_essais_sur_deux_endpoints() throws Exception {
            Cookie jeton = seConnecter();
            echouerConnexions(ALICE, 3);
            deleteCompte(jeton, MAUVAIS_MOT_DE_PASSE).andExpect(status().isForbidden());
            deleteCompte(jeton, MAUVAIS_MOT_DE_PASSE).andExpect(status().isForbidden());

            deleteCompte(jeton, MOT_DE_PASSE).andExpect(status().isForbidden());

            verifierEtat(FIN_BLOCAGE, 0);
        }
    }

    private void reglerHeure(Instant instant) {
        given(horloge.instant()).willReturn(instant);
    }

    private void verifierEtat(@Nullable Instant bloqueJusqua, int essaisRates) {
        Utilisateur alice = utilisateurRepository.findByEmail(ALICE).orElseThrow();
        assertThat(alice.getBloqueJusqua()).isEqualTo(bloqueJusqua);
        assertThat(alice.getEssaisRates()).isEqualTo(essaisRates);
    }

    private void echouerConnexions(String email, int nombre) throws Exception {
        for (int i = 0; i < nombre; i++) {
            connecter(email, MAUVAIS_MOT_DE_PASSE).andExpect(status().isUnauthorized());
        }
    }

    private String verifierConnexionRefusee(ResultActions reponse) throws Exception {
        return reponse.andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Authentification refusée"))
                .andExpect(jsonPath("$.detail").value(containsString("contactez un administrateur")))
                .andExpect(cookie().doesNotExist("JETON"))
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private Cookie seConnecter() throws Exception {
        Cookie jeton = connecter(ALICE, MOT_DE_PASSE).andReturn().getResponse().getCookie("JETON");
        assertThat(jeton).isNotNull();
        return jeton;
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
