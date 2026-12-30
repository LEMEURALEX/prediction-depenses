package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    Optional<Utilisateur> findByEmail(String email);

    boolean existsByIdAndAutoriseTrue(Long id);

    /**
     * Compte un échec de mot de passe et bloque le compte au cinquième. Le compteur repart alors de 0, pour que
     * l'administrateur n'ait que {@code autorise} à modifier. Sans effet sur un email inconnu ou un compte bloqué.
     *
     * <p>En une seule instruction SQL : des échecs simultanés sont tous comptés.
     */
    @Modifying
    @Query("""
            update Utilisateur u
            set u.autorise = case when u.essaisRates < 4 then true else false end,
                u.essaisRates = case when u.essaisRates < 4 then u.essaisRates + 1 else 0 end
            where u.email = :email and u.autorise = true
            """)
    void enregistrerEchec(@Param("email") String email);

    /**
     * Remet les échecs à 0 après un mot de passe correct.
     *
     * @return 0 si le compte est bloqué, même depuis un instant par une requête simultanée
     */
    @Modifying
    @Query("update Utilisateur u set u.essaisRates = 0 where u.id = :id and u.autorise = true")
    int reinitialiserEssais(@Param("id") Long id);

    /**
     * Supprime l'utilisateur et, par la cascade SQL, toutes ses données.
     *
     * @return 0 si une requête simultanée l'a déjà supprimé ou bloqué
     */
    @Modifying
    @Query("delete from Utilisateur u where u.id = :id and u.autorise = true")
    int deleteUtilisateurById(@Param("id") Long id);
}
