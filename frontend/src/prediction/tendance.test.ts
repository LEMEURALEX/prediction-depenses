import { describe, expect, it } from 'vitest'
import { createMoyennes } from '../test/prediction'
import { decrireTendance } from './tendance'

describe('Tendance', () => {
  // Les deux premières moyennes contredisent les deux dernières : elles ne doivent pas compter
  it.each([
    ['hausse', [900, 800, 140, 150], 'Ponctuels : 150,00\u00a0€ en moyenne, en hausse'],
    ['baisse', [10, 20, 160, 150], 'Ponctuels : 150,00\u00a0€ en moyenne, en baisse'],
    ['stable', [10, 900, 150, 150], 'Ponctuels : 150,00\u00a0€ en moyenne, stable'],
    ['aucun_ponctuel', [0, 0, 0, 0], 'Ponctuels : 0,00\u00a0€ en moyenne, stable'],
  ])('%s', (_cas, montants, texte) => {
    expect(decrireTendance(createMoyennes(montants))).toBe(texte)
  })
})
