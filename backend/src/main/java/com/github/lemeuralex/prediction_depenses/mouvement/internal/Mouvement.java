package com.github.lemeuralex.prediction_depenses.mouvement.internal;

import com.github.lemeuralex.prediction_depenses.mouvement.Categorie;
import com.github.lemeuralex.prediction_depenses.mouvement.Recurrence;
import com.github.lemeuralex.prediction_depenses.mouvement.Sens;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Mouvement {

    @Id
    @Nullable
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Propriétaire, fixé à la création. Simple id : l'entité Utilisateur appartient à un autre module. */
    @Column(updatable = false)
    private Long utilisateurId;

    private String libelle;
    private BigDecimal montant;

    @Enumerated(EnumType.STRING)
    private Sens sens;

    @Enumerated(EnumType.STRING)
    private Recurrence recurrence;

    @Nullable
    @Enumerated(EnumType.STRING)
    private Categorie categorie;

    private LocalDate dateMouvement;

    /** Dernier jour d'application d'un mouvement fixe, inclus ; absente s'il court toujours. */
    @Nullable
    private LocalDate dateFin;

    public Mouvement(
            Long utilisateurId,
            String libelle,
            BigDecimal montant,
            Sens sens,
            Recurrence recurrence,
            @Nullable Categorie categorie,
            LocalDate dateMouvement,
            @Nullable LocalDate dateFin) {
        this.utilisateurId = utilisateurId;
        this.libelle = libelle;
        this.montant = montant;
        this.sens = sens;
        this.recurrence = recurrence;
        this.categorie = categorie;
        this.dateMouvement = dateMouvement;
        this.dateFin = dateFin;
    }

    /** Remplace tous les champs, sauf l'id et le propriétaire. */
    public void update(
            String libelle,
            BigDecimal montant,
            Sens sens,
            Recurrence recurrence,
            @Nullable Categorie categorie,
            LocalDate dateMouvement,
            @Nullable LocalDate dateFin) {
        this.libelle = libelle;
        this.montant = montant;
        this.sens = sens;
        this.recurrence = recurrence;
        this.categorie = categorie;
        this.dateMouvement = dateMouvement;
        this.dateFin = dateFin;
    }
}
