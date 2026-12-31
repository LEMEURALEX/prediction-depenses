export const CHEMIN_BUDGET = '/budget'

export function cheminBudget(mois: string): string {
  return `${CHEMIN_BUDGET}?mois=${mois}`
}
