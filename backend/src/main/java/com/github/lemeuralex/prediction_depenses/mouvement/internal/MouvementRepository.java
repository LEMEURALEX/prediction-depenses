package com.github.lemeuralex.prediction_depenses.mouvement.internal;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MouvementRepository extends JpaRepository<Mouvement, Long> {

    Optional<Mouvement> findByIdAndUtilisateurId(Long id, Long utilisateurId);

    List<Mouvement> findByUtilisateurId(Long utilisateurId);

    /** En une seule instruction SQL, sans charger les mouvements. */
    @Modifying
    @Query("delete from Mouvement m where m.utilisateurId = :utilisateurId")
    void deleteByUtilisateurId(@Param("utilisateurId") Long utilisateurId);

    /**
     * Mouvements de l'utilisateur : ponctuels de la période (bornes incluses) et fixes en cours pendant celle-ci,
     * déjà commencés à la fin de la période et pas encore terminés à son début (date de fin incluse).
     */
    @Query("""
            select m
            from Mouvement m
            where m.utilisateurId = :utilisateurId
              and ((m.recurrence = Recurrence.PONCTUEL and m.dateMouvement between :debut and :fin)
                or (m.recurrence = Recurrence.FIXE and m.dateMouvement <= :fin
                    and (m.dateFin is null or m.dateFin >= :debut)))
            order by m.dateMouvement, m.id
            """)
    List<Mouvement> findByPeriode(
            @Param("utilisateurId") Long utilisateurId, @Param("debut") LocalDate debut, @Param("fin") LocalDate fin);
}
