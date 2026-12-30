package com.github.lemeuralex.prediction_depenses.utilisateur;

import static com.github.lemeuralex.prediction_depenses.JetonCsrf.jetonCsrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.lemeuralex.prediction_depenses.TestcontainersConfiguration;
import com.github.lemeuralex.prediction_depenses.mouvement.internal.MouvementRepository;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.UtilisateurRepository;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Vraie chaîne de filtres : rien n'est simulé, jeton CSRF compris. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ProtectionApiTest {

    private static final String MOUVEMENT = """
            {
              "libelle": "Loyer",
              "montant": 700.00,
              "sens": "DEPENSE",
              "recurrence": "FIXE",
              "categorie": "BESOIN",
              "dateMouvement": "2026-12-05"
            }
            """;

    /** Aussi lointaine que nécessaire pour ne pas dépendre de la date du jour. */
    private static final Instant EXPIRATION_FUTURE = Instant.parse("2100-01-01T00:00:00Z");

    private static final Instant EXPIRATION_PASSEE = Instant.parse("2026-01-01T00:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private MouvementRepository mouvementRepository;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @AfterEach
    void nettoyer() {
        // Pas de rollback automatique sans transaction de test
        mouvementRepository.deleteAll();
        utilisateurRepository.deleteAll();
    }

    @Nested
    class Accepte {

        @Test
        void sante_sans_cookie() throws Exception {
            mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        }

        @Test
        void lecture_avec_jeton_valide_sans_session() throws Exception {
            var reponse = mockMvc.perform(get("/api/mouvements").cookie(jetonValide()))
                    .andExpect(status().isOk())
                    .andReturn();

            assertThat(reponse.getRequest().getSession(false)).isNull();
        }

        @Test
        void ecriture_avec_jeton_valide_et_jeton_csrf() throws Exception {
            mockMvc.perform(creationMouvement().cookie(jetonValide()).with(jetonCsrf(mockMvc)))
                    .andExpect(status().isCreated());

            assertThat(mouvementRepository.count()).isEqualTo(1);
        }

        @Test
        void lecture_avec_jeton_valide_sans_renouveler_jeton_csrf() throws Exception {
            // Un renouvellement ferait échouer les écritures lancées en parallèle d'une lecture
            mockMvc.perform(get("/api/mouvements").cookie(jetonValide()).with(jetonCsrf(mockMvc)))
                    .andExpect(status().isOk())
                    .andExpect(cookie().doesNotExist("XSRF-TOKEN"));
        }

        @Test
        void inscription_malgre_cookie_invalide() throws Exception {
            mockMvc.perform(post("/api/utilisateurs")
                            .cookie(cookieJeton("invalide"))
                            .with(jetonCsrf(mockMvc))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                            { "email": "alice@exemple.fr", "motDePasse": "correct cheval pile" }
                                            """))
                    .andExpect(status().isCreated());
        }
    }

    @Nested
    class Refuse {

        @Test
        void requete_sans_cookie() throws Exception {
            verifierNonAuthentifie(mockMvc.perform(get("/api/mouvements")));
        }

        @Test
        void route_inconnue_sans_cookie() throws Exception {
            verifierNonAuthentifie(mockMvc.perform(get("/api/inconnue")));
        }

        @Test
        void jeton_illisible() throws Exception {
            verifierNonAuthentifie(mockMvc.perform(get("/api/mouvements").cookie(cookieJeton("invalide"))));
        }

        @Test
        void jeton_vide() throws Exception {
            verifierNonAuthentifie(mockMvc.perform(get("/api/mouvements").cookie(cookieJeton(""))));
        }

        @Test
        void jeton_expire() throws Exception {
            verifierNonAuthentifie(
                    mockMvc.perform(get("/api/mouvements").cookie(cookieJeton(signer(jwtEncoder, EXPIRATION_PASSEE)))));
        }

        @Test
        void jeton_signe_avec_autre_cle() throws Exception {
            JwtEncoder autreCle = NimbusJwtEncoder.withSecretKey(
                            new SecretKeySpec("une-autre-cle-de-plus-de-32-octets".getBytes(), "HmacSHA256"))
                    .build();

            verifierNonAuthentifie(
                    mockMvc.perform(get("/api/mouvements").cookie(cookieJeton(signer(autreCle, EXPIRATION_FUTURE)))));
        }

        @Test
        void jeton_dans_en_tete_authorization() throws Exception {
            verifierNonAuthentifie(mockMvc.perform(
                    get("/api/mouvements").header("Authorization", "Bearer " + signer(jwtEncoder, EXPIRATION_FUTURE))));
        }

        @Test
        void inscription_sans_jeton_csrf() throws Exception {
            mockMvc.perform(post("/api/utilisateurs")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "email": "alice@exemple.fr", "motDePasse": "correct cheval pile" }
                                    """))
                    .andExpect(status().isForbidden())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

            assertThat(utilisateurRepository.count()).isZero();
        }

        @Test
        void ecriture_sans_jeton_csrf() throws Exception {
            mockMvc.perform(creationMouvement().cookie(jetonValide()))
                    .andExpect(status().isForbidden())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(403))
                    .andExpect(jsonPath("$.title").value("Accès refusé"));

            assertThat(mouvementRepository.count()).isZero();
        }
    }

    private static MockHttpServletRequestBuilder creationMouvement() {
        return post("/api/mouvements").contentType(MediaType.APPLICATION_JSON).content(MOUVEMENT);
    }

    private Cookie jetonValide() {
        return cookieJeton(signer(jwtEncoder, EXPIRATION_FUTURE));
    }

    private static Cookie cookieJeton(String valeur) {
        return new Cookie("JETON", valeur);
    }

    private static String signer(JwtEncoder encodeur, Instant expiration) {
        JwtClaimsSet contenu = JwtClaimsSet.builder()
                .subject("1")
                .issuedAt(expiration.minus(Duration.ofHours(1)))
                .expiresAt(expiration)
                .build();
        return encodeur.encode(JwtEncoderParameters.from(contenu)).getTokenValue();
    }

    private static void verifierNonAuthentifie(ResultActions reponse) throws Exception {
        reponse.andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.title").value("Authentification refusée"));
    }
}
