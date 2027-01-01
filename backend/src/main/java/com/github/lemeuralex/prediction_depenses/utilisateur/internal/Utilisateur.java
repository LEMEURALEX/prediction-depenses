package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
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

    /** Fin du blocage. Absente ou passée : compte non bloqué. */
    @Nullable
    private Instant bloqueJusqua;

    /** Échecs de mot de passe consécutifs. */
    private int essaisRates;

    public Utilisateur(String email, String empreinteMotDePasse) {
        this.email = email;
        this.motDePasse = empreinteMotDePasse;
    }

    public void updateMotDePasse(String empreinteMotDePasse) {
        this.motDePasse = empreinteMotDePasse;
    }
}
