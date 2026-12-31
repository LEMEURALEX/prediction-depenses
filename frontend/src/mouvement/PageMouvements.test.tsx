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
import type { MouvementResponse } from './types'

const MOI = 'GET /api/utilisateurs/moi'
const DECEMBRE = 'GET /api/mouvements?mois=2026-12'
const JANVIER = 'GET /api/mouvements?mois=2027-01'
const FEVRIER = 'GET /api/mouvements?mois=2027-02'

const COURSES: MouvementResponse = {
  id: 1,
  libelle: 'Courses',
  montant: 1234.5,
  sens: 'DEPENSE',
  recurrence: 'PONCTUEL',
  categorie: 'BESOIN',
  dateMouvement: '2026-12-01',
  dateFin: null,
}

const liste =
  (...mouvements: MouvementResponse[]) =>
  () =>
    Response.json(mouvements)

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date'], now: new Date(2026, 11, 15) })
})

afterEach(() => {
  vi.useRealTimers()
  vi.unstubAllGlobals()
})

async function verifierMois(mois: string) {
  expect(await screen.findByRole('heading', { name: mois })).toBeInTheDocument()
}

describe('Mois', () => {
  it.each(['', '?mois=abc', '?mois=2026-13', '?mois=1999-12', '?mois=2101-01'])(
    'mois_en_cours_si_%s',
    async (parametre) => {
      const compterAppels = simulerApi({ [MOI]: [utilisateur], [DECEMBRE]: [liste(COURSES)] })
      afficherApplication(`/mouvements${parametre}`)
      await verifierMois('décembre 2026')
      expect(await screen.findByText('Courses')).toBeInTheDocument()
      expect(compterAppels(DECEMBRE)).toBe(1)
    },
  )

  it('suivant_puis_precedent', async () => {
    simulerApi({ [MOI]: [utilisateur] })
    afficherApplication('/mouvements?mois=2026-12')
    fireEvent.click(await screen.findByRole('button', { name: 'Mois suivant' }))
    await verifierMois('janvier 2027')
    fireEvent.click(screen.getByRole('button', { name: 'Mois précédent' }))
    await verifierMois('décembre 2026')
  })

  it.each([
    ['2000-01', 'Mois précédent', 'Mois suivant'],
    ['2100-12', 'Mois suivant', 'Mois précédent'],
  ])('limite_%s', async (mois, desactive, actif) => {
    simulerApi({ [MOI]: [utilisateur] })
    afficherApplication(`/mouvements?mois=${mois}`)
    expect(await screen.findByRole('button', { name: desactive })).toBeDisabled()
    expect(screen.getByRole('button', { name: actif })).toBeEnabled()
  })

  it('reponses_dans_le_desordre', async () => {
    const janvier = differer(liste({ ...COURSES, libelle: 'Janvier' }))
    const fevrier = differer(liste({ ...COURSES, libelle: 'Février' }))
    const compterAppels = simulerApi({
      [MOI]: [utilisateur],
      [JANVIER]: [janvier.reponse],
      [FEVRIER]: [fevrier.reponse],
    })
    afficherApplication('/mouvements?mois=2026-12')
    const suivant = await screen.findByRole('button', { name: 'Mois suivant' })
    fireEvent.click(suivant)
    fireEvent.click(suivant)
    await waitFor(() => expect(compterAppels(FEVRIER)).toBe(1))
    expect(compterAppels(JANVIER)).toBe(1)
    await act(async () => fevrier.repondre())
    await act(async () => janvier.repondre())
    expect(screen.getByText('Février')).toBeInTheDocument()
    expect(screen.queryByText('Janvier')).not.toBeInTheDocument()
  })
})

describe('Liste', () => {
  it('lignes_dans_l_ordre_de_l_api', async () => {
    const salaire: MouvementResponse = {
      ...COURSES,
      id: 2,
      libelle: 'Salaire',
      montant: 2000,
      sens: 'ENTREE',
      recurrence: 'FIXE',
      categorie: null,
      dateMouvement: '2020-05-28',
    }
    const cinema: MouvementResponse = {
      ...COURSES,
      id: 3,
      libelle: 'Abonnement',
      montant: 9.99,
      recurrence: 'FIXE',
      categorie: 'ENVIE',
      dateFin: '2027-03-01',
    }
    const livret: MouvementResponse = { ...COURSES, id: 4, libelle: 'Livret', categorie: 'EPARGNE' }
    simulerApi({ [MOI]: [utilisateur], [DECEMBRE]: [liste(salaire, cinema, COURSES, livret)] })
    afficherApplication('/mouvements?mois=2026-12')
    const lignes = await screen.findAllByRole('listitem')
    const attendus = [
      ['Salaire', '+2 000,00 €', 'Chaque mois'],
      ['Abonnement', '−9,99 €', 'Envie', "Chaque mois, jusqu'au 1er mars 2027"],
      ['Courses', '−1 234,50 €', 'Besoin', '1er décembre 2026'],
      ['Livret', '−1 234,50 €', 'Épargne', '1er décembre 2026'],
    ]
    expect(lignes).toHaveLength(attendus.length)
    attendus.forEach((textes, rang) =>
      textes.forEach((texte) =>
        expect(within(lignes[rang]).getByText(texte)).toBeInTheDocument(),
      ),
    )
  })

  it('chargement', async () => {
    simulerApi({ [MOI]: [utilisateur], [DECEMBRE]: [sansReponse] })
    afficherApplication('/mouvements?mois=2026-12')
    await verifierMois('décembre 2026')
    expect(screen.getByRole('status')).toHaveTextContent('Chargement…')
  })

  it('aucun_mouvement', async () => {
    simulerApi({ [MOI]: [utilisateur], [DECEMBRE]: [liste()] })
    afficherApplication('/mouvements?mois=2026-12')
    expect(await screen.findByText('Aucun mouvement ce mois-ci.')).toBeInTheDocument()
    expect(screen.queryByRole('status')).not.toBeInTheDocument()
  })

  it.each([
    ['statut_500', echec(500)],
    ['reseau_coupe', reseauCoupe],
  ])('%s_puis_nouvel_essai', async (_cas, panne) => {
    simulerApi({ [MOI]: [utilisateur], [DECEMBRE]: [panne, liste(COURSES)] })
    afficherApplication('/mouvements?mois=2026-12')
    const bouton = await screen.findByRole('button', { name: 'Réessayer' })
    expect(screen.getByRole('alert')).toHaveTextContent('Une erreur est survenue')
    fireEvent.click(bouton)
    expect(await screen.findByText('Courses')).toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('session_expiree', async () => {
    simulerApi({ [MOI]: [utilisateur], [DECEMBRE]: [echec(401)] })
    afficherApplication('/mouvements?mois=2026-12')
    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
    expect(screen.getByRole('alert')).toHaveTextContent('Votre session a expiré')
  })
})
