import type { MoyenneGlissante, Prediction } from '../prediction/types'
import { BUDGET, BUDGET_VIDE } from './budget'

/** Moyennes d'une prédiction de janvier 2027, de la plus ancienne à la plus récente. */
export function createMoyennes(montants: number[]): MoyenneGlissante[] {
  const mois = ['2026-09', '2026-10', '2026-11', '2026-12']
  return montants.map((montant, rang) => ({ dernierMois: mois[rang], montant }))
}

export const PREDICTION: Prediction = {
  budget: { ...BUDGET, mois: '2027-01' },
  tendance: [
    { sens: 'DEPENSE', categorie: 'BESOIN', moyennes: createMoyennes([0, 0, 140, 150]) },
    { sens: 'DEPENSE', categorie: 'ENVIE', moyennes: createMoyennes([0, 0, 50, 45]) },
    { sens: 'DEPENSE', categorie: 'EPARGNE', moyennes: createMoyennes([0, 0, 20, 20]) },
  ],
}

export const PREDICTION_VIDE: Prediction = {
  budget: { ...BUDGET_VIDE, mois: '2027-01' },
  tendance: PREDICTION.tendance.map((tendance) => ({
    ...tendance,
    moyennes: createMoyennes([0, 0, 0, 0]),
  })),
}
