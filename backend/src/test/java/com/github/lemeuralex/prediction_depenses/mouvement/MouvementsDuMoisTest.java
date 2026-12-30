package com.github.lemeuralex.prediction_depenses.mouvement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.github.lemeuralex.prediction_depenses.TestcontainersConfiguration;
import com.github.lemeuralex.prediction_depenses.mouvement.internal.Mouvement;
import com.github.lemeuralex.prediction_depenses.mouvement.internal.MouvementRepository;
import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurService;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.Utilisateur;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.UtilisateurRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Passe par le service, qui calcule le premier et le dernier jour du mois, pour tester la règle complète. */
@DataJpaTest
@Import({TestcontainersConfiguration.class, MouvementService.class})
class MouvementsDuMoisTest {

    @Autowired
    private MouvementRepository mouvementRepository;

    @Autowired
    private MouvementService mouvementService;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @MockitoBean
    private UtilisateurService utilisateurService;

    private Long idUtilisateur;

    @BeforeEach
    void seConnecter() {
        idUtilisateur = utilisateurRepository
                .save(new Utilisateur("alice@exemple.fr", "empreinte"))
                .getId();
        given(utilisateurService.getIdUtilisateurConnecte()).willReturn(idUtilisateur);
    }

    @Nested
    class Accepte {

        @Test
        void limites_de_decembre_2026_triees_par_date() {
            // Enregistrés dans le désordre pour vérifier le tri
            enregistrer("fixe 31/12", Recurrence.FIXE, LocalDate.of(2026, 12, 31));
            enregistrer("ponctuel 01/01/2027", Recurrence.PONCTUEL, LocalDate.of(2027, 1, 1));
            enregistrer("ponctuel 31/12", Recurrence.PONCTUEL, LocalDate.of(2026, 12, 31));
            enregistrer("ponctuel 01/12", Recurrence.PONCTUEL, LocalDate.of(2026, 12, 1));
            enregistrer("fixe 01/01/2027", Recurrence.FIXE, LocalDate.of(2027, 1, 1));
            enregistrer("ponctuel 30/11", Recurrence.PONCTUEL, LocalDate.of(2026, 11, 30));
            enregistrer("fixe 15/03", Recurrence.FIXE, LocalDate.of(2026, 3, 15));

            assertThat(libellesDuMois(YearMonth.of(2026, 12)))
                    .containsExactly("fixe 15/03", "ponctuel 01/12", "fixe 31/12", "ponctuel 31/12");
        }

        @Test
        void ponctuel_29_fevrier_annee_bissextile() {
            enregistrer("ponctuel 29/02", Recurrence.PONCTUEL, LocalDate.of(2028, 2, 29));
            enregistrer("ponctuel 01/03", Recurrence.PONCTUEL, LocalDate.of(2028, 3, 1));

            assertThat(libellesDuMois(YearMonth.of(2028, 2))).containsExactly("ponctuel 29/02");
        }

        @Test
        void fixe_jusqu_a_sa_date_fin_incluse() {
            enregistrerFixe("terminé 30/11", LocalDate.of(2026, 11, 30));
            enregistrerFixe("terminé 01/12", LocalDate.of(2026, 12, 1));
            enregistrerFixe("terminé 31/12", LocalDate.of(2026, 12, 31));
            enregistrerFixe("sans date de fin", null);

            assertThat(libellesDuMois(YearMonth.of(2026, 12)))
                    .containsExactly("terminé 01/12", "terminé 31/12", "sans date de fin");
        }
    }

    private void enregistrer(String libelle, Recurrence recurrence, LocalDate date) {
        enregistrer(libelle, recurrence, date, null);
    }

    private void enregistrerFixe(String libelle, LocalDate dateFin) {
        enregistrer(libelle, Recurrence.FIXE, LocalDate.of(2026, 3, 15), dateFin);
    }

    private void enregistrer(String libelle, Recurrence recurrence, LocalDate date, LocalDate dateFin) {
        mouvementRepository.saveAndFlush(new Mouvement(
                idUtilisateur,
                libelle,
                new BigDecimal("100.50"),
                Sens.DEPENSE,
                recurrence,
                Categorie.BESOIN,
                date,
                dateFin));
        entityManager.clear();
    }

    private List<String> libellesDuMois(YearMonth mois) {
        return mouvementService.findMouvementsByMois(mois).stream()
                .map(MouvementResponse::libelle)
                .toList();
    }
}
