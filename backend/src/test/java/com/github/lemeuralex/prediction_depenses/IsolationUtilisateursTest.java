package com.github.lemeuralex.prediction_depenses;

import static com.github.lemeuralex.prediction_depenses.JetonCsrf.jetonCsrf;
import static com.github.lemeuralex.prediction_depenses.JetonUtilisateur.cookieJetonValide;
import static com.github.lemeuralex.prediction_depenses.UtilisateurEnBase.createUtilisateur;
import static com.github.lemeuralex.prediction_depenses.UtilisateurEnBase.deleteUtilisateur;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.lemeuralex.prediction_depenses.mouvement.Categorie;
import com.github.lemeuralex.prediction_depenses.mouvement.Recurrence;
import com.github.lemeuralex.prediction_depenses.mouvement.Sens;
import com.github.lemeuralex.prediction_depenses.mouvement.internal.Mouvement;
import com.github.lemeuralex.prediction_depenses.mouvement.internal.MouvementRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Alice et Bob ont chacun un salaire fixe et un restaurant ponctuel, aux mêmes dates mais de montants différents.
 * De la requête HTTP à la base, avec la vraie chaîne de filtres.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class IsolationUtilisateursTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private MouvementRepository mouvementRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long idAlice;
    private Long idBob;
    private Long idRestaurantAlice;

    @BeforeEach
    void preparer() {
        idAlice = createUtilisateur(jdbcTemplate, "alice@exemple.fr");
        idBob = createUtilisateur(jdbcTemplate, "bob@exemple.fr");
        enregistrerSalaire(idAlice, "salaire Alice", "2000.00");
        idRestaurantAlice = enregistrerRestaurant(idAlice, "restaurant Alice", "30.00");
        enregistrerSalaire(idBob, "salaire Bob", "1000.00");
        enregistrerRestaurant(idBob, "restaurant Bob", "60.00");
    }

    @AfterEach
    void nettoyer() {
        // Pas de rollback automatique sans transaction de test ; les mouvements sont supprimés en cascade
        deleteUtilisateur(jdbcTemplate, idAlice);
        deleteUtilisateur(jdbcTemplate, idBob);
    }

    @Nested
    class Create {

        @Nested
        class Accepte {

            @Test
            void proprietaire_json_ignore() throws Exception {
                mouvementRepository.deleteAll();

                envoyer(idAlice, avecCorps(post("/api/mouvements"), idBob))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.utilisateurId").doesNotExist());

                assertThat(mouvementRepository.findAll())
                        .extracting(Mouvement::getUtilisateurId)
                        .containsExactly(idAlice);
            }
        }
    }

    @Nested
    class Read {

        @Nested
        class Accepte {

            @Test
            void mouvement_par_id() throws Exception {
                envoyer(idAlice, get("/api/mouvements/{id}", idRestaurantAlice))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.libelle").value("restaurant Alice"));
            }

            @Test
            void liste_complete() throws Exception {
                envoyer(idAlice, get("/api/mouvements"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$[*].libelle", containsInAnyOrder("salaire Alice", "restaurant Alice")));
                envoyer(idBob, get("/api/mouvements"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$[*].libelle", containsInAnyOrder("salaire Bob", "restaurant Bob")));
            }

            @Test
            void liste_par_mois() throws Exception {
                envoyer(idAlice, get("/api/mouvements?mois=2026-12"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$[*].libelle", contains("salaire Alice", "restaurant Alice")));
                envoyer(idBob, get("/api/mouvements?mois=2026-12"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$[*].libelle", contains("salaire Bob", "restaurant Bob")));
            }

            @Test
            void budget() throws Exception {
                envoyer(idAlice, get("/api/budget/2026-12"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.revenus").value(2000.0))
                        .andExpect(jsonPath("$.reel.envie").value(30.0));
                envoyer(idBob, get("/api/budget/2026-12"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.revenus").value(1000.0))
                        .andExpect(jsonPath("$.reel.envie").value(60.0));
            }

            @Test
            void historique() throws Exception {
                envoyer(idAlice, get("/api/budget/historique?jusqua=2026-12&nombreMois=2"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$[*].revenus", contains(2000.0, 2000.0)))
                        .andExpect(jsonPath("$[*].reel.envie", contains(0.0, 30.0)));
                envoyer(idBob, get("/api/budget/historique?jusqua=2026-12&nombreMois=2"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$[*].revenus", contains(1000.0, 1000.0)))
                        .andExpect(jsonPath("$[*].reel.envie", contains(0.0, 60.0)));
            }

            @Test
            void prediction() throws Exception {
                // Envie prévue : moyenne des trois derniers mois, dont deux sans restaurant
                envoyer(idAlice, get("/api/prediction/2027-01"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.budget.revenus").value(2000.0))
                        .andExpect(jsonPath("$.budget.reel.envie").value(10.0));
                envoyer(idBob, get("/api/prediction/2027-01"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.budget.revenus").value(1000.0))
                        .andExpect(jsonPath("$.budget.reel.envie").value(20.0));
            }
        }

        @Nested
        class Refuse {

            @Test
            void mouvement_autre_utilisateur() throws Exception {
                verifierRefusIdentiqueAIdInconnu(get("/api/mouvements/{id}", idRestaurantAlice));
            }
        }
    }

    @Nested
    class Update {

        @Nested
        class Accepte {

            @Test
            void proprietaire_json_ignore() throws Exception {
                envoyer(idAlice, avecCorps(put("/api/mouvements/{id}", idRestaurantAlice), idBob))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.libelle").value("Loyer"))
                        .andExpect(jsonPath("$.utilisateurId").doesNotExist());

                Mouvement relu = mouvementRepository.findById(idRestaurantAlice).orElseThrow();
                assertThat(relu.getLibelle()).isEqualTo("Loyer");
                assertThat(relu.getUtilisateurId()).isEqualTo(idAlice);
            }
        }

        @Nested
        class Refuse {

            @Test
            void mouvement_autre_utilisateur() throws Exception {
                verifierRefusIdentiqueAIdInconnu(avecCorps(put("/api/mouvements/{id}", idRestaurantAlice), idBob));
            }
        }
    }

    @Nested
    class Delete {

        @Nested
        class Accepte {

            @Test
            void mouvement_par_id() throws Exception {
                envoyer(idAlice, delete("/api/mouvements/{id}", idRestaurantAlice))
                        .andExpect(status().isNoContent());

                assertThat(mouvementRepository.findAll())
                        .extracting(Mouvement::getLibelle)
                        .containsExactlyInAnyOrder("salaire Alice", "salaire Bob", "restaurant Bob");
            }
        }

        @Nested
        class Refuse {

            @Test
            void mouvement_autre_utilisateur() throws Exception {
                verifierRefusIdentiqueAIdInconnu(delete("/api/mouvements/{id}", idRestaurantAlice));
            }
        }
    }

    /** Bob envoie deux fois la même requête : sur le mouvement d'Alice, puis sur le même id une fois supprimé. */
    private void verifierRefusIdentiqueAIdInconnu(MockHttpServletRequestBuilder requete) throws Exception {
        requete.cookie(cookieJetonValide(jwtEncoder, idBob)).with(jetonCsrf(mockMvc));
        Mouvement avant = mouvementRepository.findById(idRestaurantAlice).orElseThrow();

        String autreUtilisateur = refuser(requete);
        assertThat(mouvementRepository.findById(idRestaurantAlice))
                .get()
                .usingRecursiveComparison()
                .isEqualTo(avant);

        mouvementRepository.deleteById(idRestaurantAlice);
        assertThat(autreUtilisateur).isNotEmpty().isEqualTo(refuser(requete));
    }

    private String refuser(MockHttpServletRequestBuilder requete) throws Exception {
        return mockMvc.perform(requete)
                .andExpect(status().isNotFound())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private ResultActions envoyer(Long idUtilisateur, MockHttpServletRequestBuilder requete) throws Exception {
        return mockMvc.perform(
                requete.cookie(cookieJetonValide(jwtEncoder, idUtilisateur)).with(jetonCsrf(mockMvc)));
    }

    /** Corps valide qui tente aussi d'imposer un propriétaire. */
    private static MockHttpServletRequestBuilder avecCorps(MockHttpServletRequestBuilder requete, Long idUtilisateur) {
        return requete.contentType(MediaType.APPLICATION_JSON).content("""
                {
                  "utilisateurId": %d,
                  "libelle": "Loyer",
                  "montant": 700.00,
                  "sens": "DEPENSE",
                  "recurrence": "FIXE",
                  "categorie": "BESOIN",
                  "dateMouvement": "2026-12-05"
                }
                """.formatted(idUtilisateur));
    }

    private void enregistrerSalaire(Long idUtilisateur, String libelle, String montant) {
        mouvementRepository.save(new Mouvement(
                idUtilisateur,
                libelle,
                new BigDecimal(montant),
                Sens.ENTREE,
                Recurrence.FIXE,
                null,
                LocalDate.of(2026, 1, 1),
                null));
    }

    private Long enregistrerRestaurant(Long idUtilisateur, String libelle, String montant) {
        return mouvementRepository
                .save(new Mouvement(
                        idUtilisateur,
                        libelle,
                        new BigDecimal(montant),
                        Sens.DEPENSE,
                        Recurrence.PONCTUEL,
                        Categorie.ENVIE,
                        LocalDate.of(2026, 12, 10),
                        null))
                .getId();
    }
}
