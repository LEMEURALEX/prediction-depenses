export interface Repartition {
  besoin: number
  envie: number
  epargne: number
}

export interface BudgetMensuel {
  mois: string
  revenus: number
  cible: Repartition
  reel: Repartition
  /** cible − réel : positif = marge restante, négatif = dépassement. */
  ecart: Repartition
  /** revenus − total des dépenses. */
  reste: number
}
