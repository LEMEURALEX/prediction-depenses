package com.github.lemeuralex.prediction_depenses.utilisateur;

import com.github.lemeuralex.prediction_depenses.utilisateur.internal.OctetsMax;
import jakarta.validation.constraints.NotBlank;

/** Confirmation par mot de passe : le compte supprimé est toujours celui de l'utilisateur connecté. */
public record SuppressionCompteRequest(
        // BCrypt ignore ce qui dépasse 72 octets : un mot de passe rallongé serait accepté
        @NotBlank(message = "le mot de passe est obligatoire")
        @OctetsMax(value = 72, message = "le mot de passe ne doit pas dépasser {value} octets en UTF-8")
        String motDePasse) {

    /** Sans la valeur saisie, au cas où la requête serait écrite dans un log. */
    @Override
    public String toString() {
        return "SuppressionCompteRequest[motDePasse=***]";
    }
}
