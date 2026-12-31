import { describe, expect, it } from 'vitest'
import { BUDGET_VIDE } from '../test/budget'
import { calculerBarres } from './graphique'
import type { BudgetMensuel } from './types'

function createBudget(revenus: number, besoin: number, envie: number, epargne: number): BudgetMensuel {
  return { ...BUDGET_VIDE, revenus, reel: { besoin, envie, epargne } }
}

describe('Barres', () => {
  it('tout_a_zero', () => {
    expect(calculerBarres([BUDGET_VIDE, BUDGET_VIDE], 100)).toEqual([
      { mois: '2026-12', segments: [], revenus: 0 },
      { mois: '2026-12', segments: [], revenus: 0 },
    ])
  })

  it('aucun_mois', () => {
    expect(calculerBarres([], 100)).toEqual([])
  })

  it('revenus_superieurs_aux_depenses', () => {
    const [barre] = calculerBarres([createBudget(2000, 1000, 400, 200)], 100)
    expect(barre.revenus).toBe(100)
    expect(barre.segments).toEqual([
      { categorie: 'besoin', bas: 0, haut: 50 },
      { categorie: 'envie', bas: 52, haut: 70 },
      { categorie: 'epargne', bas: 72, haut: 80 },
    ])
  })

  it('depenses_superieures_aux_revenus', () => {
    const [barre] = calculerBarres([createBudget(500, 1000, 600, 400)], 100)
    expect(barre.revenus).toBe(25)
    expect(barre.segments.map(({ haut }) => haut)).toEqual([50, 80, 100])
  })

  it('depenses_sans_revenu', () => {
    const [barre] = calculerBarres([createBudget(0, 0, 50, 0)], 100)
    expect(barre).toMatchObject({
      segments: [{ categorie: 'envie', bas: 0, haut: 100 }],
      revenus: 0,
    })
  })

  it('meme_echelle_pour_tous_les_mois', () => {
    const barres = calculerBarres([createBudget(1000, 500, 0, 0), createBudget(4000, 500, 0, 0)], 100)
    expect(barres.map(({ revenus }) => revenus)).toEqual([25, 100])
    expect(barres.map(({ segments }) => segments[0].haut)).toEqual([12.5, 12.5])
  })

  it('petits_montants_visibles_et_separes', () => {
    const [barre] = calculerBarres([createBudget(1_000_000, 0.01, 0.01, 0.01)], 100)
    expect(barre.segments).toEqual([
      { categorie: 'besoin', bas: 0, haut: 1 },
      { categorie: 'envie', bas: 3, haut: 4 },
      { categorie: 'epargne', bas: 6, haut: 7 },
    ])
  })

  it.each([
    ['tout_a_zero', BUDGET_VIDE],
    ['revenus_seuls', createBudget(100, 0, 0, 0)],
    ['depenses_seules', createBudget(0, 1, 2, 3)],
    ['montants_maximaux', createBudget(9999999999.99, 9999999999.99, 0.01, 9999999999.99)],
  ])('valeurs_finies_%s', (_cas, budget) => {
    const valeurs = calculerBarres([budget], 100).flatMap(({ revenus, segments }) => [
      revenus,
      ...segments.flatMap(({ bas, haut }) => [bas, haut]),
    ])
    expect(valeurs.every(Number.isFinite)).toBe(true)
  })
})
