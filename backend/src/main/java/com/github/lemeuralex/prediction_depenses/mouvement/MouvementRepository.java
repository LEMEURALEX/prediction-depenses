package com.github.lemeuralex.prediction_depenses.mouvement;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MouvementRepository extends JpaRepository<Mouvement, Long> {

    /** Mouvements ponctuels de la période (bornes incluses) et mouvements fixes déjà commencés à la fin de celle-ci. */
    @Query("""
            select m
            from Mouvement m
            where (m.recurrence = Recurrence.PONCTUEL and m.dateMouvement between :debut and :fin)
               or (m.recurrence = Recurrence.FIXE and m.dateMouvement <= :fin)
            order by m.dateMouvement, m.id
            """)
    List<Mouvement> findByPeriode(@Param("debut") LocalDate debut, @Param("fin") LocalDate fin);
}
