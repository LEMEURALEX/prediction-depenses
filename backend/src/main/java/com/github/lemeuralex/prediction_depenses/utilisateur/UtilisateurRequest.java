package com.github.lemeuralex.prediction_depenses.utilisateur;

import com.github.lemeuralex.prediction_depenses.utilisateur.internal.OctetsMax;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Locale;

public record UtilisateurRequest(
        @NotBlank(message = "l'email est obligatoire")
        @Email(message = "l'email n'est pas valide")
        @Size(max = 254, message = "l'email ne doit pas dépasser {max} caractères")
        String email,

        // 72 octets : limite de BCrypt
        @NotBlank(message = "le mot de passe est obligatoire")
        @Size(min = 12, message = "le mot de passe doit avoir au moins {min} caractères")
        @OctetsMax(value = 72, message = "le mot de passe ne doit pas dépasser {value} octets en UTF-8")
        String motDePasse) {

    /** Normalise l'email avant la validation : {@code @Email} refuserait les espaces autour. */
    public UtilisateurRequest {
        // Email absent du JSON : signalé ensuite par @NotBlank
        if (email != null) {
            email = normaliserEmail(email);
        }
    }

    static String normaliserEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    /** Sans aucune valeur saisie, au cas où la requête serait écrite dans un log. */
    @Override
    public String toString() {
        return "UtilisateurRequest[email=***, motDePasse=***]";
    }
}
