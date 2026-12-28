package com.github.lemeuralex.prediction_depenses.mouvement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class MouvementServiceTest {

    private final MouvementRepository repository = mock(MouvementRepository.class);
    private final MouvementService service = new MouvementService(repository);

    @Nested
    class Accepte {

        private final Mouvement mouvement = new Mouvement("Loyer", new BigDecimal("650.00"),
                Sens.DEPENSE, Recurrence.FIXE, Categorie.BESOIN, LocalDate.of(2026, 12, 5));

        @Test
        void la_lecture_d_un_id_connu() {
            given(repository.findById(1L)).willReturn(Optional.of(mouvement));

            assertThat(service.findMouvementById(1L)).isEqualTo(MouvementResponse.fromMouvement(mouvement));
        }

        @Test
        void la_suppression_d_un_id_connu() {
            given(repository.findById(1L)).willReturn(Optional.of(mouvement));

            service.deleteMouvement(1L);

            verify(repository).delete(mouvement);
        }
    }

    @Nested
    class Refuse {

        @Test
        void la_lecture_d_un_id_inconnu() {
            given(repository.findById(42L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.findMouvementById(42L))
                    .isInstanceOf(MouvementIntrouvableException.class);
        }

        @Test
        void la_suppression_d_un_id_inconnu() {
            given(repository.findById(42L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.deleteMouvement(42L))
                    .isInstanceOf(MouvementIntrouvableException.class);
            verify(repository, never()).delete(any());
        }
    }
}
