import { describe, expect, it } from 'vitest'
import { lireMontant } from './montant'

describe('Accepte', () => {
  it.each([
    ['12,50', 12.5],
    ['12.50', 12.5],
    ['12,345', 12.345],
    [' 12 ', 12],
    ['12,', 12],
    [',5', 0.5],
    ['0', 0],
    ['-5', -5],
    ['9999999999,99', 9999999999.99],
    ['123456789012345', 123456789012345],
    ['0001234567890,1234500000', 1234567890.12345],
  ])('%s', (texte, valeur) => {
    expect(lireMontant(texte)).toEqual({ valeur })
  })

  it.each(['', '   '])('vide_%j', (texte) => {
    expect(lireMontant(texte)).toEqual({ valeur: null })
  })
})

describe('Refuse', () => {
  it.each(['abc', '12abc', '1 200', '1,2,3', '1.200,50', '1e3', ',', '-', '--5', 'Infinity', '0x10'])(
    'texte_%s',
    (texte) => {
      expect(lireMontant(texte)).toEqual({ erreur: "le montant n'est pas un nombre" })
    },
  )

  it.each(['1234567890123456', '1234567890,000000001', '1'.repeat(400)])('trop_long_%s', (texte) => {
    expect(lireMontant(texte)).toEqual({ erreur: 'le montant a trop de chiffres' })
  })
})
