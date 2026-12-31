import type { BudgetMensuel } from '../budget/types'

export const BUDGET: BudgetMensuel = {
  mois: '2026-12',
  revenus: 2000,
  cible: { besoin: 1000, envie: 600, epargne: 400 },
  reel: { besoin: 650, envie: 45, epargne: 200 },
  ecart: { besoin: 350, envie: 555, epargne: 200 },
  reste: 1105,
}

const AUCUN_MONTANT = { besoin: 0, envie: 0, epargne: 0 }

export const BUDGET_VIDE: BudgetMensuel = {
  mois: '2026-12',
  revenus: 0,
  cible: AUCUN_MONTANT,
  reel: AUCUN_MONTANT,
  ecart: AUCUN_MONTANT,
  reste: 0,
}
