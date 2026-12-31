/** Mois au format AAAA-MM et dates au format AAAA-MM-JJ, comme dans l'API. */

export const PREMIER_MOIS = '2000-01'
export const DERNIER_MOIS = '2100-12'

const FORMAT_MOIS = /^\d{4}-(0[1-9]|1[0-2])$/

// UTC partout : dans un fuseau en retard, minuit UTC tombe la veille
const formatMois = new Intl.DateTimeFormat('fr-FR', {
  month: 'long',
  year: 'numeric',
  timeZone: 'UTC',
})
const formatMoisCourt = new Intl.DateTimeFormat('fr-FR', { month: 'short', timeZone: 'UTC' })
const formatDate = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'long', timeZone: 'UTC' })

/** Date du jour, à l'heure locale. */
export function lireDateDuJour(): string {
  const maintenant = new Date()
  const mois = completer(maintenant.getMonth() + 1, 2)
  return `${completer(maintenant.getFullYear(), 4)}-${mois}-${completer(maintenant.getDate(), 2)}`
}

/** Mois demandé, ou mois en cours s'il est absent, invalide ou hors des limites de l'API. */
export function lireMois(texte: string | null): string {
  const valide =
    texte !== null && FORMAT_MOIS.test(texte) && texte >= PREMIER_MOIS && texte <= DERNIER_MOIS
  return valide ? texte : extraireMois(lireDateDuJour())
}

export function extraireMois(date: string): string {
  return date.slice(0, 7)
}

export function decalerMois(mois: string, decalage: number): string {
  const [annee, numero] = mois.split('-').map(Number)
  const total = annee * 12 + numero - 1 + decalage
  return `${completer(Math.floor(total / 12), 4)}-${completer((total % 12) + 1, 2)}`
}

/** Exemple : « décembre 2026 ». */
export function formaterMois(mois: string): string {
  return formatMois.format(new Date(`${mois}-01T00:00:00Z`))
}

/** Mois sans l'année. Exemple : « déc. ». */
export function formaterMoisCourt(mois: string): string {
  return formatMoisCourt.format(new Date(`${mois}-01T00:00:00Z`))
}

/** Exemple : « 1er décembre 2026 ». */
export function formaterDate(date: string): string {
  // Intl écrit « 1 décembre »
  return formatDate.format(new Date(`${date}T00:00:00Z`)).replace(/^1 /, '1er ')
}

function completer(nombre: number, longueur: number): string {
  return String(nombre).padStart(longueur, '0')
}
