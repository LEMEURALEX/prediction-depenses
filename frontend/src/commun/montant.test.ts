import { describe, expect, it } from 'vitest'
import { formaterMontant } from './montant'

describe('Format', () => {
  it.each([
    [12.5, '12,50\u00a0€'],
    [0, '0,00\u00a0€'],
    [-0.01, '−0,01\u00a0€'],
    [9999999999.99, '9\u202f999\u202f999\u202f999,99\u00a0€'],
    [-9999999999.99, '−9\u202f999\u202f999\u202f999,99\u00a0€'],
  ])('%s', (montant, texte) => {
    expect(formaterMontant(montant)).toBe(texte)
  })
})
