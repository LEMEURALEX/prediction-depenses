/** Remplissage de la barre, de 0 à 100. */
export function calculerRemplissage(reel: number, cible: number): number {
  // Comparer d'abord : la cible vaut 0 si le revenu est de quelques centimes
  return reel >= cible ? 100 : (reel / cible) * 100
}
