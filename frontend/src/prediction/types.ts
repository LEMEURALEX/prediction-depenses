import type { BudgetMensuel } from '../budget/types'
import type { Categorie, Sens } from '../mouvement/types'

export interface MoyenneGlissante {
  /** Dernier mois de la fenêtre, inclus dans la moyenne. */
  dernierMois: string
  montant: number
}

export interface Tendance {
  sens: Sens
  categorie: Categorie
  /** De la plus ancienne à la plus récente. */
  moyennes: MoyenneGlissante[]
}

export interface Prediction {
  /** Budget calculé sur les mouvements prévus : `reel` contient des montants prévus. */
  budget: BudgetMensuel
  /** Une ligne par catégorie de dépense. */
  tendance: Tendance[]
}
