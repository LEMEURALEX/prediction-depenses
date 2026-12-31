import { act, fireEvent, screen, waitFor, within } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import {
  afficherApplication,
  differer,
  echec,
  reseauCoupe,
  sansReponse,
  simulerApi,
  utilisateur,
} from '../test/application'
import { BUDGET, BUDGET_VIDE } from '../test/budget'
import { COURSES, saisir } from '../test/mouvement'
import type { BudgetMensuel } from './types'

const MOI = 'GET /api/utilisateurs/moi'
const DECEMBRE = 'GET /api/budget/2026-12'
const JANVIER = 'GET /api/budget/2027-01'
const FEVRIER = 'GET /api/budget/2027-02'
const DEPASSEMENT = 'Vos dépenses dépassent vos revenus'
const INVITATION = 'Ajoutez un revenu pour voir vos objectifs'

const reponse =
  (changement: Partial<BudgetMensuel> = {}) =>
  () =>
    Response.json({ ...BUDGET, ...changement })

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date'], now: new Date(2026, 11, 15) })
})

afterEach(() => {
  vi.useRealTimers()
  vi.unstubAllGlobals()
})

async function ouvrirBudget(changement: Partial<BudgetMensuel> = {}) {
  simulerApi({ [MOI]: [utilisateur], [DECEMBRE]: [reponse(changement)] })
  afficherApplication('/budget?mois=2026-12')
  await screen.findByText('Reste ce mois-ci')
}

function lireBarres(): number[] {
  return screen
    .queryAllByRole<HTMLProgressElement>('progressbar', { hidden: true })
    .map((barre) => barre.value)
}

describe('Reste', () => {
  it.each([
    ['positif', 1105, '1 105,00 €'],
    ['nul', 0, '0,00 €'],
  ])('%s', async (_cas, reste, montant) => {
    await ouvrirBudget({ reste })
    expect(screen.getByText(montant)).toBeInTheDocument()
    expect(screen.getByText('sur 2 000,00 € de revenus')).toBeInTheDocument()
    expect(screen.queryByText(DEPASSEMENT)).not.toBeInTheDocument()
  })

  it('negatif', async () => {
    await ouvrirBudget({ reste: -40 })
    expect(screen.getByText('−40,00 €')).toBeInTheDocument()
    expect(screen.getByText(DEPASSEMENT)).toBeInTheDocument()
  })
})

describe('Catégories', () => {
  it.each([
    [
      'positif',
      { besoin: 100, envie: 200, epargne: 300 },
      ['Il reste 100,00 €', 'Il reste 200,00 €', "Encore 300,00 € pour atteindre l'objectif"],
    ],
    [
      'nul',
      { besoin: 0, envie: 0, epargne: 0 },
      ['Budget atteint', 'Budget atteint', 'Objectif atteint'],
    ],
    [
      'negatif',
      { besoin: -40, envie: -50, epargne: -60 },
      ['Dépassé de 40,00 €', 'Dépassé de 50,00 €', "60,00 € de plus que l'objectif"],
    ],
  ])('ecart_%s', async (_cas, ecart, phrases) => {
    await ouvrirBudget({ ecart })
    const lignes = screen.getAllByRole('listitem')
    expect(lignes).toHaveLength(3)
    phrases.forEach((phrase, rang) =>
      expect(within(lignes[rang]).getByText(phrase)).toBeInTheDocument(),
    )
  })

  it('reel_et_cible', async () => {
    await ouvrirBudget()
    const lignes = screen.getAllByRole('listitem')
    const attendus = [
      ['Besoins (50 %)', '650,00 €', '/ 1 000,00 €'],
      ['Envies (30 %)', '45,00 €', '/ 600,00 €'],
      ['Épargne (20 %)', '200,00 €', '/ 400,00 €'],
    ]
    attendus.forEach(([titre, reel, cible], rang) => {
      const ligne = within(lignes[rang])
      expect(ligne.getByRole('heading', { name: titre })).toBeInTheDocument()
      expect(ligne.getByText(reel)).toBeInTheDocument()
      expect(ligne.getByText(cible)).toBeInTheDocument()
    })
  })

  it('barres', async () => {
    await ouvrirBudget({ reel: { besoin: 0, envie: 150, epargne: 500 } })
    expect(lireBarres()).toEqual([0, 25, 100])
    // Sans « hidden » : ce que perçoit un lecteur d'écran
    expect(screen.queryByRole('progressbar')).not.toBeInTheDocument()
  })
})

describe('Aucun revenu', () => {
  it.each([
    ['sans_depense', BUDGET_VIDE, ['0,00 €', '0,00 €', '0,00 €']],
    [
      'avec_depenses',
      {
        ...BUDGET_VIDE,
        reel: { besoin: 50, envie: 20, epargne: 10 },
        ecart: { besoin: -50, envie: -20, epargne: -10 },
        reste: -80,
      },
      ['50,00 €', '20,00 €', '10,00 €'],
    ],
  ])('%s', async (_cas, budget, montants) => {
    await ouvrirBudget(budget)
    const lignes = screen.getAllByRole('listitem')
    montants.forEach((montant, rang) =>
      expect(within(lignes[rang]).getByText(montant)).toBeInTheDocument(),
    )
    expect(screen.getByText(INVITATION)).toBeInTheDocument()
    expect(lireBarres()).toEqual([])
    expect(screen.queryByText(/Il reste|Dépassé|atteint|objectif$/)).not.toBeInTheDocument()
    expect(document.body).not.toHaveTextContent(/NaN|Infinity|∞/)
  })

  it('invitation_absente_avec_revenu', async () => {
    await ouvrirBudget()
    expect(screen.queryByText(INVITATION)).not.toBeInTheDocument()
  })

  it('ajout_revenu_puis_retour_au_budget', async () => {
    simulerApi({
      [MOI]: [utilisateur],
      'POST /api/mouvements': [
        () => Response.json({ ...COURSES, dateMouvement: '2027-01-05' }, { status: 201 }),
      ],
    })
    afficherApplication('/budget?mois=2026-12')
    fireEvent.click(await screen.findByRole('link', { name: 'Ajouter un revenu' }))
    expect(screen.getByLabelText('Sens')).toHaveValue('ENTREE')
    saisir('Libellé', 'Salaire')
    fireEvent.click(screen.getByRole('button', { name: 'Ajouter' }))
    expect(await screen.findByRole('heading', { name: 'Budget' })).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'janvier 2027' })).toBeInTheDocument()
  })

  it('annulation_puis_retour_au_budget', async () => {
    simulerApi({ [MOI]: [utilisateur] })
    afficherApplication('/budget?mois=2026-03')
    fireEvent.click(await screen.findByRole('link', { name: 'Ajouter un revenu' }))
    fireEvent.click(screen.getByRole('link', { name: 'Annuler' }))
    expect(await screen.findByRole('heading', { name: 'Budget' })).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'mars 2026' })).toBeInTheDocument()
  })
})

describe('Lecture', () => {
  it('chargement', async () => {
    simulerApi({ [MOI]: [utilisateur], [DECEMBRE]: [sansReponse] })
    afficherApplication('/budget?mois=2026-12')
    expect(await screen.findByRole('heading', { name: 'décembre 2026' })).toBeInTheDocument()
    expect(screen.getByRole('status')).toHaveTextContent('Chargement…')
  })

  it.each([
    ['statut_500', echec(500)],
    ['reseau_coupe', reseauCoupe],
  ])('%s_puis_nouvel_essai', async (_cas, panne) => {
    simulerApi({ [MOI]: [utilisateur], [DECEMBRE]: [panne, reponse()] })
    afficherApplication('/budget?mois=2026-12')
    const bouton = await screen.findByRole('button', { name: 'Réessayer' })
    expect(screen.getByRole('alert')).toHaveTextContent('Une erreur est survenue')
    fireEvent.click(bouton)
    expect(await screen.findByText('1 105,00 €')).toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('session_expiree', async () => {
    simulerApi({ [MOI]: [utilisateur], [DECEMBRE]: [echec(401)] })
    afficherApplication('/budget?mois=2026-12')
    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
    expect(screen.getByRole('alert')).toHaveTextContent('Votre session a expiré')
  })

  it('reponses_en_desordre', async () => {
    const janvier = differer(reponse({ reste: 1 }))
    const fevrier = differer(reponse({ reste: 2 }))
    const compterAppels = simulerApi({
      [MOI]: [utilisateur],
      [JANVIER]: [janvier.reponse],
      [FEVRIER]: [fevrier.reponse],
    })
    afficherApplication('/budget?mois=2026-12')
    const suivant = await screen.findByRole('button', { name: 'Mois suivant' })
    fireEvent.click(suivant)
    fireEvent.click(suivant)
    await waitFor(() => expect(compterAppels(FEVRIER)).toBe(1))
    expect(compterAppels(JANVIER)).toBe(1)
    await act(async () => fevrier.repondre())
    await act(async () => janvier.repondre())
    expect(screen.getByText('2,00 €')).toBeInTheDocument()
    expect(screen.queryByText('1,00 €')).not.toBeInTheDocument()
  })
})
