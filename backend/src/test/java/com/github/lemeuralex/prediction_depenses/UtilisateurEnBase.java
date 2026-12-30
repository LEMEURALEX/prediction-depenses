package com.github.lemeuralex.prediction_depenses;

import org.springframework.jdbc.core.JdbcTemplate;

/** Utilisateurs créés et supprimés en SQL, pour les tests des modules qui n'ont pas accès à leur repository. */
public final class UtilisateurEnBase {

    private UtilisateurEnBase() {}

    public static Long createUtilisateur(JdbcTemplate jdbcTemplate, String email) {
        return jdbcTemplate.queryForObject(
                "insert into utilisateur (email, mot_de_passe) values (?, 'empreinte') returning id",
                Long.class,
                email);
    }

    /** Supprime aussi ses mouvements, en cascade. */
    public static void deleteUtilisateur(JdbcTemplate jdbcTemplate, Long id) {
        jdbcTemplate.update("delete from utilisateur where id = ?", id);
    }
}
