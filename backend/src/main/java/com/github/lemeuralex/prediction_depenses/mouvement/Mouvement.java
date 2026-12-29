package com.github.lemeuralex.prediction_depenses.mouvement;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Mouvement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String libelle;
    private BigDecimal montant;
    @Enumerated(EnumType.STRING)
    private Sens sens;
    @Enumerated(EnumType.STRING)
    private Recurrence recurrence;
    @Enumerated(EnumType.STRING)
    private Categorie categorie;
    private LocalDate dateMouvement;

    public Mouvement(String libelle, BigDecimal montant, Sens sens,
                     Recurrence recurrence, Categorie categorie, LocalDate dateMouvement) {
        this.libelle = libelle;
        this.montant = montant;
        this.sens = sens;
        this.recurrence = recurrence;
        this.categorie = categorie;
        this.dateMouvement = dateMouvement;
    }

    /** Remplace tous les champs, sauf l'id. */
    public void update(String libelle, BigDecimal montant, Sens sens,
                       Recurrence recurrence, Categorie categorie, LocalDate dateMouvement) {
        this.libelle = libelle;
        this.montant = montant;
        this.sens = sens;
        this.recurrence = recurrence;
        this.categorie = categorie;
        this.dateMouvement = dateMouvement;
    }

}
