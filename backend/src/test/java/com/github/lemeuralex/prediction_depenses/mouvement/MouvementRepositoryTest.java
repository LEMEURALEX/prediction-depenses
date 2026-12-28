package com.github.lemeuralex.prediction_depenses.mouvement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import com.github.lemeuralex.prediction_depenses.TestcontainersConfiguration;

import jakarta.persistence.EntityManager;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class MouvementRepositoryTest {

    private static final LocalDate DATE = LocalDate.of(2026, 1, 15);

    @Autowired
    private MouvementRepository mouvementRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void enregistre_et_relit_un_mouvement() {
        // Given
        Mouvement mouvement = creerMouvement("100.50", Sens.DEPENSE, Recurrence.PONCTUEL, Categorie.BESOIN);

        // When
        Mouvement relu = enregistrerEtRelire(mouvement);

        // Then
        assertThat(relu.getId()).isNotNull();
        assertThat(relu.getLibelle()).isEqualTo("Courses");
        assertThat(relu.getMontant()).isEqualByComparingTo("100.50");
        assertThat(relu.getSens()).isEqualTo(Sens.DEPENSE);
        assertThat(relu.getRecurrence()).isEqualTo(Recurrence.PONCTUEL);
        assertThat(relu.getCategorie()).isEqualTo(Categorie.BESOIN);
        assertThat(relu.getDateMouvement()).isEqualTo(DATE);
    }

    @Nested
    class CheckEnums {

        @Nested
        class Refuse_DataIntegrityViolationException {

            @Test
            void sens() {
                Mouvement mouvement = creerMouvement("100.50", null, Recurrence.FIXE, Categorie.BESOIN);

                assertThatThrownBy(() -> mouvementRepository.saveAndFlush(mouvement))
                        .isInstanceOf(DataIntegrityViolationException.class);
            }

            @Test
            void recurrence() {
                Mouvement mouvement = creerMouvement("100.50", Sens.DEPENSE, null, Categorie.BESOIN);

                assertThatThrownBy(() -> mouvementRepository.saveAndFlush(mouvement))
                        .isInstanceOf(DataIntegrityViolationException.class);
            }

            @Test
            void sens_DEPENSE_categorie() {
                Mouvement mouvement = creerMouvement("100.50", Sens.DEPENSE, Recurrence.FIXE, null);

                assertThatThrownBy(() -> mouvementRepository.saveAndFlush(mouvement))
                        .isInstanceOf(DataIntegrityViolationException.class);
            }

            @Test
            void sens_ENTREE_categorie() {
                // Une entrée ne doit pas avoir de catégorie
                Mouvement mouvement = creerMouvement("100.50", Sens.ENTREE, Recurrence.FIXE, Categorie.BESOIN);

                assertThatThrownBy(() -> mouvementRepository.saveAndFlush(mouvement))
                        .isInstanceOf(DataIntegrityViolationException.class);
            }
        }

        @Nested
        class Accepte {  

            @ParameterizedTest
            @EnumSource(Recurrence.class)
            void recurrences(Recurrence recurrence) {
                Mouvement mouvement = creerMouvement("100.50", Sens.DEPENSE, recurrence, Categorie.BESOIN);

                assertThat(enregistrerEtRelire(mouvement).getRecurrence()).isEqualTo(recurrence);
            }

            @ParameterizedTest
            @EnumSource(Sens.class)
            void sens(Sens sens) {
                // Catégorie obligatoire pour une dépense, interdite pour une entrée
                Categorie categorie = sens == Sens.DEPENSE ? Categorie.BESOIN : null;
                Mouvement mouvement = creerMouvement("100.50", sens, Recurrence.FIXE, categorie);

                assertThat(enregistrerEtRelire(mouvement).getSens()).isEqualTo(sens);
            }

            @ParameterizedTest
            @EnumSource(Categorie.class)
            void categories(Categorie categorie) {
                Mouvement mouvement = creerMouvement("100.50", Sens.DEPENSE, Recurrence.FIXE, categorie);

                assertThat(enregistrerEtRelire(mouvement).getCategorie()).isEqualTo(categorie);
            }
        }
    }

    @Test
    void refuse_un_montant_negatif() {
        Mouvement mouvement = creerMouvement("-10", Sens.DEPENSE, Recurrence.PONCTUEL, Categorie.BESOIN);

        assertThatThrownBy(() -> mouvementRepository.saveAndFlush(mouvement))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private Mouvement creerMouvement(String montant, Sens sens, Recurrence recurrence, Categorie categorie) {
        return new Mouvement("Courses", new BigDecimal(montant), sens, recurrence, categorie, DATE);
    }

    private Mouvement enregistrerEtRelire(Mouvement mouvement) {
        Long id = mouvementRepository.saveAndFlush(mouvement).getId();
        // Vide le cache d'Hibernate : sans ça, findById renvoie l'objet en mémoire sans lire la base
        entityManager.clear();
        return mouvementRepository.findById(id).orElseThrow();
    }
}
