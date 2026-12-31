import { describe, expect, it } from 'vitest'
import { calculerRemplissage } from './barre'

describe('Remplissage', () => {
  it.each([
    ['aucune_depense', 0, 1000, 0],
    ['valeur_intermediaire', 650, 1000, 65],
    ['cible_atteinte', 1000, 1000, 100],
    ['depassement', 1040, 1000, 100],
    ['cible_nulle_sans_depense', 0, 0, 100],
    ['cible_nulle_avec_depense', 5, 0, 100],
  ])('%s', (_cas, reel, cible, attendu) => {
    expect(calculerRemplissage(reel, cible)).toBe(attendu)
  })
})
