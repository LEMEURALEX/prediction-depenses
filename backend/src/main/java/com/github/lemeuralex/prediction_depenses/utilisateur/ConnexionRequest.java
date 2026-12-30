package com.github.lemeuralex.prediction_depenses.utilisateur;

import com.github.lemeuralex.prediction_depenses.utilisateur.internal.OctetsMax;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConnexionRequest(
        @NotBlank(message = "l'email est obligatoire")
        @Email(message = "l'email n'est pas valide")
        @Size(max = 254, message = "l'email ne doit pas dépasser {max} caractères")
        String email,

        // BCrypt ignore ce qui dépasse 72 octets : un mot de passe rallongé serait accepté
        @NotBlank(message = "le mot de passe est obligatoire")
        @OctetsMax(value = 72, message = "le mot de passe ne doit pas dépasser {value} octets en UTF-8")
        String motDePasse) {

    /** Même normalisation qu'à l'inscription, pour retrouver l'email enregistré. */
    public ConnexionRequest {
        // Email absent du JSON : signalé ensuite par @NotBlank
        if (email != null) {
            email = UtilisateurRequest.normaliserEmail(email);
        }
    }

    /** Sans aucune valeur saisie, au cas où la requête serait écrite dans un log. */
    @Override
    public String toString() {
        return "ConnexionRequest[email=***, motDePasse=***]";
    }
}
