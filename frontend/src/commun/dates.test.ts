import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  decalerMois,
  formaterDate,
  formaterMois,
  formaterMoisCourt,
  lireDateDuJour,
  lireMois,
} from './dates'

function figerInstant(instant: string) {
  vi.useFakeTimers({ toFake: ['Date'], now: new Date(instant) })
}

afterEach(() => {
  vi.useRealTimers()
  vi.unstubAllEnvs()
})

describe('Fuseau horaire', () => {
  // Décalage vérifié : il prouve que le fuseau est réellement appliqué
  it.each([
    ['America/Los_Angeles', 480, '2026-12-31'],
    ['Europe/Paris', -60, '2027-01-01'],
    ['Pacific/Kiritimati', -840, '2027-01-01'],
  ])('%s', (fuseau, decalage, dateDuJour) => {
    vi.stubEnv('TZ', fuseau)
    figerInstant('2026-12-31T23:30:00Z')
    expect(new Date().getTimezoneOffset()).toBe(decalage)
    expect(formaterDate('2026-12-01')).toBe('1er décembre 2026')
    expect(formaterMois('2026-12')).toBe('décembre 2026')
    expect(formaterMoisCourt('2026-12')).toBe('déc.')
    expect(lireDateDuJour()).toBe(dateDuJour)
    expect(lireMois(null)).toBe(dateDuJour.slice(0, 7))
  })
})

describe('Format', () => {
  it.each([
    ['2026-12-02', '2 décembre 2026'],
    ['2026-12-11', '11 décembre 2026'],
    ['2026-12-31', '31 décembre 2026'],
  ])('%s', (date, attendu) => {
    expect(formaterDate(date)).toBe(attendu)
  })
})

describe('Mois demandé', () => {
  it.each(['2000-01', '2026-02', '2100-12'])('valide_%s', (mois) => {
    figerInstant('2026-12-15T12:00:00Z')
    expect(lireMois(mois)).toBe(mois)
  })

  it.each([null, '', 'abc', '2026-13', '2026-00', '2026-1', '2026-12-01', '1999-12', '2101-01'])(
    'remplace_%s',
    (mois) => {
      figerInstant('2026-12-15T12:00:00Z')
      expect(lireMois(mois)).toBe('2026-12')
    },
  )
})

describe('Décalage', () => {
  it.each([
    ['2026-12', 1, '2027-01'],
    ['2027-01', -1, '2026-12'],
    ['2026-06', 1, '2026-07'],
    ['2026-12', -1, '2026-11'],
  ])('%s_%i', (mois, decalage, attendu) => {
    expect(decalerMois(mois, decalage)).toBe(attendu)
  })
})
