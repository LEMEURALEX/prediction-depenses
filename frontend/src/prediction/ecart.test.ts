import { describe, expect, it } from 'vitest'
import { decrireEcartPrevu } from './ecart'

describe.each(['besoin', 'envie'] as const)('Écart prévu %s', (categorie) => {
  it.each([
    ['positif', 100, 'Il resterait 100,00\u00a0€', 'neutre'],
    ['nul', 0, 'Budget atteint', 'neutre'],
    ['negatif', -40, 'Dépassement prévu de 40,00\u00a0€', 'erreur'],
  ])('%s', (_cas, ecart, texte, etat) => {
    expect(decrireEcartPrevu(categorie, ecart)).toEqual({ texte, etat })
  })
})

describe('Écart prévu epargne', () => {
  it.each([
    ['positif', 100, "Il manquerait 100,00\u00a0€ pour atteindre l'objectif", 'neutre'],
    ['nul', 0, 'Objectif atteint', 'neutre'],
    ['negatif', -40, "40,00\u00a0€ de plus que l'objectif", 'succes'],
  ])('%s', (_cas, ecart, texte, etat) => {
    expect(decrireEcartPrevu('epargne', ecart)).toEqual({ texte, etat })
  })
})
