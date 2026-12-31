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
    ['2 000,00', 2000],
    ['1 234 567.5', 1234567.5],
    // Espaces insécables, tels qu'affichés dans la liste
    ['2\u202f000,00', 2000],
    ['2\u00a0000,00', 2000],
    ['-5', -5],
    ['9999999999,99', 9999999999.99],
    ['123456789012345', 123456789012345],
    ['123 456 789 012 345', 123456789012345],
    ['0001234567890,1234500000', 1234567890.12345],
  ])('%s', (texte, valeur) => {
    expect(lireMontant(texte)).toEqual({ valeur })
  })

  it.each(['', '   '])('vide_%j', (texte) => {
    expect(lireMontant(texte)).toEqual({ valeur: null })
  })
})

describe('Refuse', () => {
  it.each([
    'abc',
    '12abc',
    '12 50',
    '1 2000',
    '1234 567',
    '1  200',
    '1,234 5',
    '1,2,3',
    '1.200,50',
    '1e3',
    ',',
    '-',
    '--5',
    'Infinity',
    '0x10',
  ])('texte_%s', (texte) => {
    expect(lireMontant(texte)).toEqual({ erreur: "le montant n'est pas un nombre" })
  })

  it.each(['1234567890123456', '1234567890,000000001', '1'.repeat(400)])('trop_long_%s', (texte) => {
    expect(lireMontant(texte)).toEqual({ erreur: 'le montant a trop de chiffres' })
  })
})
