export function cheminListe(mois: string): string {
  return `/mouvements?mois=${mois}`
}

/** `mois` : mois affiché dans la liste, pour y revenir. */
export function cheminCreation(mois: string): string {
  return `/mouvements/nouveau?mois=${mois}`
}
