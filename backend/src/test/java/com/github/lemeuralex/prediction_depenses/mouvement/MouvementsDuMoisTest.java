package com.github.lemeuralex.prediction_depenses.mouvement;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import com.github.lemeuralex.prediction_depenses.TestcontainersConfiguration;

import jakarta.persistence.EntityManager;

/** Passe par le service, qui calcule le premier et le dernier jour du mois, pour tester la règle complète. */
@DataJpaTest
@Import({ TestcontainersConfiguration.class, MouvementService.class })
class MouvementsDuMoisTest {

    @Autowired
    private MouvementRepository mouvementRepository;

    @Autowired
    private MouvementService mouvementService;

    @Autowired
    private EntityManager entityManager;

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
    }

    private void enregistrer(String libelle, Recurrence recurrence, LocalDate date) {
        mouvementRepository.saveAndFlush(new Mouvement(libelle, new BigDecimal("100.50"), Sens.DEPENSE,
                recurrence, Categorie.BESOIN, date, null));
        entityManager.clear();
    }

    private List<String> libellesDuMois(YearMonth mois) {
        return mouvementService.findMouvementsByMois(mois).stream()
                .map(MouvementResponse::libelle)
                .toList();
    }
}
