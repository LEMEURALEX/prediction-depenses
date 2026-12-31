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
import { BUDGET_VIDE, HISTORIQUE, HISTORIQUE_VIDE } from '../test/budget'
import { PREDICTION } from '../test/prediction'

const MOI = 'GET /api/utilisateurs/moi'
const JANVIER = 'GET /api/prediction/2027-01'
const FEVRIER = 'GET /api/prediction/2027-02'
const MARS = 'GET /api/prediction/2027-03'
const HISTORIQUE_DECEMBRE = 'GET /api/budget/historique?jusqua=2026-12&nombreMois=6'
const HISTORIQUE_JANVIER = 'GET /api/budget/historique?jusqua=2027-01&nombreMois=6'
const HISTORIQUE_FEVRIER = 'GET /api/budget/historique?jusqua=2027-02&nombreMois=6'
const AUCUN_HISTORIQUE = "Pas encore d'historique"
const DEPASSEMENT = 'Vos dépenses prévues dépassent vos revenus fixes'
const INVITATION =
  'Vos revenus ponctuels ne sont pas comptés. Ajoutez un revenu fixe pour voir vos objectifs'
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
    expect(chemins).toContain('/api/budget/historique?jusqua=2100-12&nombreMois=6')
    expect(await screen.findByText(AUCUN_HISTORIQUE)).toBeInTheDocument()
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

describe('Historique', () => {
  async function ouvrirHistorique(historique: BudgetMensuel[]) {
    simulerApi({
      [MOI]: [utilisateur],
      [HISTORIQUE_DECEMBRE]: [() => Response.json(historique)],
    })
    afficherApplication('/previsions?mois=2026-12')
    const section = await trouverSection('Historique')
    await waitFor(() => expect(within(section).queryByRole('status')).not.toBeInTheDocument())
    return section
  }

  it('chiffres', async () => {
    const section = within(await ouvrirHistorique(HISTORIQUE))
    expect(section.getByText('Voir les chiffres')).toBeInTheDocument()
    // « hidden » : le tableau est replié
    const lignes = section
      .getAllByRole('row', { hidden: true })
      .map((ligne) => Array.from(ligne.children, (cellule) => cellule.textContent))
    expect(lignes).toHaveLength(7)
    expect(lignes[0]).toEqual(['Mois', 'Revenus', 'Besoins', 'Envies', 'Épargne', 'Reste'])
    expect(lignes[1][0]).toBe('juillet 2026')
    expect(lignes[6].map((texte) => texte?.replace(/\s/g, ' '))).toEqual([
      'décembre 2026',
      '100,00 €',
      '60,00 €',
      '50,00 €',
      '20,00 €',
      '−30,00 €',
    ])
  })

  it('graphique_masque_aux_lecteurs_ecran', async () => {
    const section = await ouvrirHistorique(HISTORIQUE)
    const graphique = section.querySelector('svg')
    expect(graphique).toHaveAttribute('aria-hidden', 'true')
    const etiquettes = Array.from(graphique?.querySelectorAll('text') ?? [], (e) => e.textContent)
    expect(etiquettes).toEqual([
      ...['juil.', '2026', 'août', '2026', 'sept.', '2026'],
      ...['oct.', '2026', 'nov.', '2026', 'déc.', '2026'],
    ])
    expect(graphique?.outerHTML).not.toMatch(/NaN|Infinity/)
  })

  it('legende', async () => {
    const section = within(await ouvrirHistorique(HISTORIQUE))
    expect(section.getAllByRole('listitem').map((element) => element.textContent)).toEqual([
      'Besoins (en bas)',
      'Envies (au milieu)',
      'Épargne (en haut)',
      'Revenus (trait)',
    ])
  })

  it('six_mois_a_zero', async () => {
    const section = await ouvrirHistorique(HISTORIQUE_VIDE)
    expect(within(section).getByText(AUCUN_HISTORIQUE)).toBeInTheDocument()
    expect(section.querySelector('svg')).toBeNull()
    expect(within(section).queryByText('Voir les chiffres')).not.toBeInTheDocument()
  })

  it.each([
    ['revenus_seuls', { revenus: 10 }],
    ['depenses_seules', { reel: { besoin: 0, envie: 0, epargne: 10 } }],
  ])('mois_isole_avec_%s', async (_cas, changement) => {
    const section = await ouvrirHistorique([
      ...HISTORIQUE_VIDE.slice(1),
      { ...BUDGET_VIDE, ...changement },
    ])
    expect(section.querySelector('svg')).not.toBeNull()
    expect(within(section).queryByText(AUCUN_HISTORIQUE)).not.toBeInTheDocument()
  })
})

describe('Lecture', () => {
  it('echec_projection_seule', async () => {
    const compterAppels = simulerApi({
      [MOI]: [utilisateur],
      [JANVIER]: [echec(500), prediction()],
      [HISTORIQUE_DECEMBRE]: [() => Response.json(HISTORIQUE)],
    })
    afficherApplication('/previsions?mois=2026-12')
    expect(await screen.findByText('Voir les chiffres')).toBeInTheDocument()
    const projection = within(await trouverSection(/^Projection/))
    fireEvent.click(await projection.findByRole('button', { name: 'Réessayer' }))
    expect(await projection.findByText('Reste prévu')).toBeInTheDocument()
    expect(screen.getByText('Voir les chiffres')).toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
    expect(compterAppels(JANVIER)).toBe(2)
    expect(compterAppels(HISTORIQUE_DECEMBRE)).toBe(1)
  })

  it('echec_historique_seul', async () => {
    const compterAppels = simulerApi({
      [MOI]: [utilisateur],
      [JANVIER]: [prediction()],
      [HISTORIQUE_DECEMBRE]: [echec(500), () => Response.json(HISTORIQUE)],
    })
    afficherApplication('/previsions?mois=2026-12')
    expect(await screen.findByText('Reste prévu')).toBeInTheDocument()
    const historique = within(await trouverSection('Historique'))
    fireEvent.click(await historique.findByRole('button', { name: 'Réessayer' }))
    expect(await historique.findByText('Voir les chiffres')).toBeInTheDocument()
    expect(screen.getByText('Reste prévu')).toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
    expect(compterAppels(JANVIER)).toBe(1)
    expect(compterAppels(HISTORIQUE_DECEMBRE)).toBe(2)
  })

  it('session_expiree', async () => {
    simulerApi({
      [MOI]: [utilisateur],
      [JANVIER]: [echec(401)],
      [HISTORIQUE_DECEMBRE]: [echec(401)],
    })
    afficherApplication('/previsions?mois=2026-12')
    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
    expect(screen.getByRole('alert')).toHaveTextContent('Votre session a expiré')
  })

  it('historiques_en_desordre', async () => {
    const janvier = differer(() => Response.json(HISTORIQUE))
    const fevrier = differer(() => Response.json(HISTORIQUE_VIDE))
    const compterAppels = simulerApi({
      [MOI]: [utilisateur],
      [HISTORIQUE_JANVIER]: [janvier.reponse],
      [HISTORIQUE_FEVRIER]: [fevrier.reponse],
    })
    afficherApplication('/previsions?mois=2026-12')
    const suivant = await screen.findByRole('button', { name: 'Mois suivant' })
    fireEvent.click(suivant)
    fireEvent.click(suivant)
    await waitFor(() => expect(compterAppels(HISTORIQUE_FEVRIER)).toBe(1))
    expect(compterAppels(HISTORIQUE_JANVIER)).toBe(1)
    await act(async () => fevrier.repondre())
    await act(async () => janvier.repondre())
    expect(screen.getByText(AUCUN_HISTORIQUE)).toBeInTheDocument()
    expect(screen.queryByText('Voir les chiffres')).not.toBeInTheDocument()
  })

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
