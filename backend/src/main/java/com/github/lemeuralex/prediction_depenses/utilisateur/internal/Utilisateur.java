package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Utilisateur {

    @Id
    @Nullable
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String email;

    /** Empreinte BCrypt, jamais le mot de passe saisi. */
    private String motDePasse;

    public Utilisateur(String email, String empreinteMotDePasse) {
        this.email = email;
        this.motDePasse = empreinteMotDePasse;
    }
}
