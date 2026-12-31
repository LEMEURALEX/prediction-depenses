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

const SIX_MOIS = ['2026-07', '2026-08', '2026-09', '2026-10', '2026-11', '2026-12']

export const HISTORIQUE_VIDE: BudgetMensuel[] = SIX_MOIS.map((mois) => ({ ...BUDGET_VIDE, mois }))

/** Décembre 2026, dernier mois, est en dépassement. */
export const HISTORIQUE: BudgetMensuel[] = [
  ...SIX_MOIS.slice(0, 5).map((mois) => ({ ...BUDGET, mois })),
  {
    mois: '2026-12',
    revenus: 100,
    cible: { besoin: 50, envie: 30, epargne: 20 },
    reel: { besoin: 60, envie: 50, epargne: 20 },
    ecart: { besoin: -10, envie: -20, epargne: 0 },
    reste: -30,
  },
]
