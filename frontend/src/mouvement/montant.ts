import type { Sens } from './types'

const formatMontant = new Intl.NumberFormat('fr-FR', { style: 'currency', currency: 'EUR' })

/** Montant précédé de son signe : + pour une entrée, − pour une dépense. */
export function formaterMontant(montant: number, sens: Sens): string {
  return `${sens === 'ENTREE' ? '+' : '−'}${formatMontant.format(montant)}`
}

/** Espaces acceptés entre les milliers seulement : « 12 50 » ne doit pas devenir 1250. */
const FORMAT_NOMBRE = /^[+-]?((\d+|\d{1,3}(\s\d{3})+)([.,]\d*)?|[.,]\d+)$/
/** Au-delà, JavaScript pourrait arrondir le nombre avant de l'envoyer. */
const CHIFFRES_MAX = 15

type LectureMontant = { valeur: number | null } | { erreur: string }

/**
 * Lit un montant saisi avec une virgule ou un point, milliers séparés ou non par des espaces.
 * Ses limites sont vérifiées par l'API.
 */
export function lireMontant(texte: string): LectureMontant {
  const saisie = texte.trim()
  if (saisie === '') return { valeur: null }
  if (!FORMAT_NOMBRE.test(saisie)) return { erreur: "le montant n'est pas un nombre" }

  const nombre = saisie.replace(/\s/g, '').replace(',', '.')
  if (compterChiffres(nombre) > CHIFFRES_MAX) return { erreur: 'le montant a trop de chiffres' }
  return { valeur: Number(nombre) }
}

/** Chiffres significatifs, sans les zéros inutiles du début et de la fin des décimales. */
function compterChiffres(nombre: string): number {
  const utile = nombre.includes('.') ? nombre.replace(/0+$/, '') : nombre
  return utile.replace(/[+\-.]/g, '').replace(/^0+/, '').length
}

/** Montant tel qu'il serait saisi : « 12,50 ». */
export function ecrireMontant(montant: number): string {
  return montant.toFixed(2).replace('.', ',')
}
