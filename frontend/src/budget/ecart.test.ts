import { describe, expect, it } from 'vitest'
import { decrireEcart } from './ecart'

describe.each(['besoin', 'envie'] as const)('Écart %s', (categorie) => {
  it.each([
    ['positif', 100, 'Il reste 100,00\u00a0€', 'neutre'],
    ['nul', 0, 'Budget atteint', 'neutre'],
    ['negatif', -40, 'Dépassé de 40,00\u00a0€', 'erreur'],
  ])('%s', (_cas, ecart, texte, etat) => {
    expect(decrireEcart(categorie, ecart)).toEqual({ texte, etat })
  })
})

describe('Écart epargne', () => {
  it.each([
    ['positif', 100, "Encore 100,00\u00a0€ pour atteindre l'objectif", 'neutre'],
    ['nul', 0, 'Objectif atteint', 'neutre'],
    ['negatif', -40, "40,00\u00a0€ de plus que l'objectif", 'succes'],
  ])('%s', (_cas, ecart, texte, etat) => {
    expect(decrireEcart('epargne', ecart)).toEqual({ texte, etat })
  })
})
