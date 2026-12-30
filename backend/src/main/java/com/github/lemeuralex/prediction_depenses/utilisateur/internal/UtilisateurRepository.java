package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    Optional<Utilisateur> findByEmail(String email);

    /**
     * Compte un échec de mot de passe et bloque le compte au cinquième. Le compteur repart alors de 0, pour laisser cinq
     * nouveaux essais après le blocage. Sans effet sur un email inconnu ou un compte bloqué.
     *
     * <p>En une seule instruction SQL : des échecs simultanés sont tous comptés.
     */
    @Modifying
    @Query("""
            update Utilisateur u
            set u.bloqueJusqua = case when u.essaisRates < 4 then u.bloqueJusqua else :finBlocage end,
                u.essaisRates = case when u.essaisRates < 4 then u.essaisRates + 1 else 0 end
            where u.email = :email and (u.bloqueJusqua is null or u.bloqueJusqua <= :maintenant)
            """)
    void enregistrerEchec(
            @Param("email") String email,
            @Param("maintenant") Instant maintenant,
            @Param("finBlocage") Instant finBlocage);

    /**
     * Remet les échecs à 0 et efface un blocage expiré, après un mot de passe correct.
     *
     * @return 0 si le compte est bloqué, même depuis un instant par une requête simultanée
     */
    @Modifying
    @Query("""
            update Utilisateur u
            set u.essaisRates = 0, u.bloqueJusqua = null
            where u.id = :id and (u.bloqueJusqua is null or u.bloqueJusqua <= :maintenant)
            """)
    int reinitialiserEssais(@Param("id") Long id, @Param("maintenant") Instant maintenant);

    /**
     * Supprime l'utilisateur et, par la cascade SQL, toutes ses données.
     *
     * @return 0 si le compte est bloqué ou déjà supprimé, même depuis un instant par une requête simultanée
     */
    @Modifying
    @Query("""
            delete from Utilisateur u
            where u.id = :id and (u.bloqueJusqua is null or u.bloqueJusqua <= :maintenant)
            """)
    int deleteUtilisateurById(@Param("id") Long id, @Param("maintenant") Instant maintenant);
}
