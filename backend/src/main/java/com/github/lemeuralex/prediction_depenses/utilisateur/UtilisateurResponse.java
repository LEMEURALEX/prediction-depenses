package com.github.lemeuralex.prediction_depenses.utilisateur;

import com.github.lemeuralex.prediction_depenses.utilisateur.internal.Utilisateur;

public record UtilisateurResponse(String email) {

    static UtilisateurResponse from(Utilisateur utilisateur) {
        return new UtilisateurResponse(utilisateur.getEmail());
    }
}
