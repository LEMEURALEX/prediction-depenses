package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    Optional<Utilisateur> findByEmail(String email);

    /**
     * Supprime l'utilisateur et, par la cascade SQL, toutes ses données.
     *
     * @return nombre de lignes supprimées : 0 si une requête simultanée l'a déjà supprimé, cas où {@code delete}
     *     lèverait une erreur
     */
    @Modifying
    @Query("delete from Utilisateur u where u.id = :id")
    int deleteUtilisateurById(@Param("id") Long id);
}
