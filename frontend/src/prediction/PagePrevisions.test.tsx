import { act, fireEvent, screen, waitFor, within } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { BudgetMensuel } from '../budget/types'
import {
  afficherApplication,
  differer,
  echec,
  sansReponse,
  simulerApi,
  utilisateur,
} from '../test/application'
import { BUDGET_VIDE } from '../test/budget'
import { PREDICTION } from '../test/prediction'

const MOI = 'GET /api/utilisateurs/moi'
const JANVIER = 'GET /api/prediction/2027-01'
const FEVRIER = 'GET /api/prediction/2027-02'
const MARS = 'GET /api/prediction/2027-03'
const DEPASSEMENT = 'Vos dépenses prévues dépassent vos revenus fixes'
const INVITATION = 'Ajoutez un revenu fixe pour voir vos objectifs'
const CALCUL =
  'Calcul : mouvements fixes du mois et moyenne de vos dépenses ponctuelles sur les trois mois ' +
  'précédents. Les revenus ponctuels ne sont pas comptés. Avec moins de trois mois complets de ' +
  'données, la prévision est sous-estimée.'

const prediction =
  (changement: Partial<BudgetMensuel> = {}) =>
  () =>
    Response.json({ ...PREDICTION, budget: { ...PREDICTION.budget, ...changement } })

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date'], now: new Date(2026, 11, 15) })
})

afterEach(() => {
  vi.useRealTimers()
  vi.unstubAllGlobals()
})

function trouverSection(titre: string | RegExp) {
  return screen.findByRole('region', { name: titre })
}

async function ouvrirProjection(changement: Partial<BudgetMensuel> = {}) {
  simulerApi({ [MOI]: [utilisateur], [JANVIER]: [prediction(changement)] })
  afficherApplication('/previsions?mois=2026-12')
  const section = within(await trouverSection('Projection : janvier 2027'))
  await section.findByText('Reste prévu')
  return section
}

describe('Projection', () => {
  it('mois_suivant_annee_suivante', async () => {
    const compterAppels = simulerApi({ [MOI]: [utilisateur], [JANVIER]: [prediction()] })
    afficherApplication('/previsions?mois=2026-12')
    expect(await screen.findByText('Reste prévu')).toBeInTheDocument()
    expect(compterAppels(JANVIER)).toBe(1)
  })

  it.each([
    ['positif', 1105, '1 105,00 €'],
    ['nul', 0, '0,00 €'],
  ])('reste_%s', async (_cas, reste, montant) => {
    const section = await ouvrirProjection({ reste })
    expect(section.getByText(montant)).toBeInTheDocument()
    expect(section.getByText('sur 2 000,00 € de revenus fixes')).toBeInTheDocument()
    expect(section.queryByText(DEPASSEMENT)).not.toBeInTheDocument()
  })

  it('reste_negatif', async () => {
    const section = await ouvrirProjection({ reste: -40 })
    expect(section.getByText('−40,00 €')).toBeInTheDocument()
    expect(section.getByText(DEPASSEMENT)).toBeInTheDocument()
  })

  it('categories', async () => {
    const section = await ouvrirProjection({ ecart: { besoin: 350, envie: -40, epargne: 200 } })
    const lignes = section.getAllByRole('listitem')
    const attendus = [
      [
        'Besoins (50 %)',
        '650,00 €',
        '/ 1 000,00 €',
        'Il resterait 350,00 €',
        'Ponctuels : 150,00 € en moyenne, en hausse',
      ],
      [
        'Envies (30 %)',
        '45,00 €',
        '/ 600,00 €',
        'Dépassement prévu de 40,00 €',
        'Ponctuels : 45,00 € en moyenne, en baisse',
      ],
      [
        'Épargne (20 %)',
        '200,00 €',
        '/ 400,00 €',
        "Il manquerait 200,00 € pour atteindre l'objectif",
        'Ponctuels : 20,00 € en moyenne, stable',
      ],
    ]
    expect(lignes).toHaveLength(3)
    attendus.forEach((textes, rang) =>
      textes.forEach((texte) => expect(within(lignes[rang]).getByText(texte)).toBeInTheDocument()),
    )
    expect(section.queryByText(INVITATION)).not.toBeInTheDocument()
  })

  it('aucun_revenu_fixe', async () => {
    const section = await ouvrirProjection({
      ...BUDGET_VIDE,
      reel: { besoin: 50, envie: 20, epargne: 10 },
      ecart: { besoin: -50, envie: -20, epargne: -10 },
      reste: -80,
    })
    expect(section.getByText('50,00 €')).toBeInTheDocument()
    expect(section.getByText('Ponctuels : 150,00 € en moyenne, en hausse')).toBeInTheDocument()
    expect(section.getByText(INVITATION)).toBeInTheDocument()
    expect(section.queryByText(/^\/|resterait|manquerait|prévu de|atteint|objectif$/)).toBeNull()
  })

  it('aucune_au_dela_du_dernier_mois', async () => {
    simulerApi({ [MOI]: [utilisateur] })
    afficherApplication('/previsions?mois=2100-12')
    const section = within(await trouverSection('Projection'))
    expect(
      section.getByText('Aucune projection au-delà de décembre 2100'),
    ).toBeInTheDocument()
    expect(section.queryByText(CALCUL)).not.toBeInTheDocument()
    const chemins = vi.mocked(fetch).mock.calls.map(([chemin]) => String(chemin))
    expect(chemins.filter((chemin) => chemin.startsWith('/api/prediction'))).toEqual([])
  })
})

describe('Texte de calcul', () => {
  it.each([
    ['chargement', sansReponse, 'Chargement…'],
    ['erreur', echec(500), 'Une erreur est survenue'],
    ['succes', prediction(), 'Reste prévu'],
  ])('%s', async (_cas, reponse, repere) => {
    simulerApi({ [MOI]: [utilisateur], [JANVIER]: [reponse] })
    afficherApplication('/previsions?mois=2026-12')
    const section = within(await trouverSection('Projection : janvier 2027'))
    expect(await section.findByText(new RegExp(repere))).toBeInTheDocument()
    expect(section.getByText(CALCUL)).toBeInTheDocument()
  })
})

describe('Lecture', () => {
  it('projections_en_desordre', async () => {
    const fevrier = differer(prediction({ reste: 1 }))
    const mars = differer(prediction({ reste: 2 }))
    const compterAppels = simulerApi({
      [MOI]: [utilisateur],
      [FEVRIER]: [fevrier.reponse],
      [MARS]: [mars.reponse],
    })
    afficherApplication('/previsions?mois=2026-12')
    const suivant = await screen.findByRole('button', { name: 'Mois suivant' })
    fireEvent.click(suivant)
    fireEvent.click(suivant)
    await waitFor(() => expect(compterAppels(MARS)).toBe(1))
    expect(compterAppels(FEVRIER)).toBe(1)
    await act(async () => mars.repondre())
    await act(async () => fevrier.repondre())
    const section = within(await trouverSection('Projection : mars 2027'))
    expect(section.getByText('2,00 €')).toBeInTheDocument()
    expect(section.queryByText('1,00 €')).not.toBeInTheDocument()
  })
})
