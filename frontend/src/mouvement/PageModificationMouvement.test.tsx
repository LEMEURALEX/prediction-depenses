import { act, fireEvent, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import {
  afficherApplication,
  differer,
  echec,
  lireCorpsEnvoye,
  reseauCoupe,
  sansReponse,
  simulerApi,
  utilisateur,
} from '../test/application'
import { COURSES, LOYER, saisir } from '../test/mouvement'

const MOI = 'GET /api/utilisateurs/moi'
const LECTURE = 'GET /api/mouvements/1'
const LECTURE_FIXE = 'GET /api/mouvements/2'
const MODIFICATION = 'PUT /api/mouvements/1'
const AVERTISSEMENT = "Cette modification s'applique à tous les mois, y compris passés"

const courses = () => Response.json(COURSES)
const loyer = () => Response.json(LOYER)

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date'], now: new Date(2026, 11, 15) })
})

afterEach(() => {
  vi.useRealTimers()
  vi.unstubAllGlobals()
})

async function ouvrirFormulaire(id = 1) {
  afficherApplication(`/mouvements/${id}/modifier?mois=2026-05`)
  return screen.findByRole('button', { name: 'Enregistrer' })
}

async function verifierIntrouvable() {
  expect(await screen.findByRole('alert')).toHaveTextContent("Ce mouvement n'existe plus")
  expect(screen.queryByLabelText('Libellé')).not.toBeInTheDocument()
  fireEvent.click(screen.getByRole('link', { name: 'Retour à la liste' }))
  expect(await screen.findByRole('heading', { name: 'mai 2026' })).toBeInTheDocument()
}

describe('Lecture', () => {
  it('ouverte_depuis_la_liste', async () => {
    simulerApi({
      [MOI]: [utilisateur],
      'GET /api/mouvements?mois=2026-12': [() => Response.json([COURSES])],
      [LECTURE]: [courses],
    })
    afficherApplication('/mouvements?mois=2026-12')
    fireEvent.click(await screen.findByRole('link', { name: 'Courses' }))
    expect(await screen.findByLabelText('Libellé')).toHaveValue('Courses')
    fireEvent.click(screen.getByRole('link', { name: 'Annuler' }))
    expect(await screen.findByRole('heading', { name: 'décembre 2026' })).toBeInTheDocument()
  })

  it('ponctuel_prerempli', async () => {
    simulerApi({ [MOI]: [utilisateur], [LECTURE]: [courses] })
    await ouvrirFormulaire()
    expect(screen.getByLabelText('Montant (€)')).toHaveValue('12,50')
    expect(screen.getByLabelText('Sens')).toHaveValue('DEPENSE')
    expect(screen.getByLabelText('Catégorie')).toHaveValue('BESOIN')
    expect(screen.getByLabelText('Récurrence')).toHaveValue('PONCTUEL')
    expect(screen.getByLabelText('Date')).toHaveValue('2026-12-01')
    expect(screen.queryByText(AVERTISSEMENT)).not.toBeInTheDocument()
  })

  it('fixe_prerempli', async () => {
    simulerApi({ [MOI]: [utilisateur], [LECTURE_FIXE]: [loyer] })
    await ouvrirFormulaire(2)
    expect(screen.getByLabelText('Date de fin (facultative)')).toHaveValue('2027-03-01')
    expect(screen.getByText(AVERTISSEMENT)).toBeInTheDocument()
    // L'avertissement porte sur le mouvement enregistré, pas sur la saisie
    saisir('Récurrence', 'PONCTUEL')
    expect(screen.getByText(AVERTISSEMENT)).toBeInTheDocument()
  })

  it('chargement', async () => {
    simulerApi({ [MOI]: [utilisateur], [LECTURE]: [sansReponse] })
    afficherApplication('/mouvements/1/modifier')
    await screen.findByRole('heading', { name: 'Modifier le mouvement' })
    expect(screen.getByRole('status')).toHaveTextContent('Chargement…')
  })

  it('statut_404', async () => {
    simulerApi({ [MOI]: [utilisateur], [LECTURE]: [echec(404)] })
    afficherApplication('/mouvements/1/modifier?mois=2026-05')
    await verifierIntrouvable()
  })

  it('statut_500_puis_nouvel_essai', async () => {
    simulerApi({ [MOI]: [utilisateur], [LECTURE]: [echec(500), courses] })
    afficherApplication('/mouvements/1/modifier')
    fireEvent.click(await screen.findByRole('button', { name: 'Réessayer' }))
    expect(await screen.findByLabelText('Libellé')).toHaveValue('Courses')
  })

  it('id_encode', async () => {
    const route = 'GET /api/mouvements/..%2Futilisateurs%2Fmoi'
    const compterAppels = simulerApi({ [MOI]: [utilisateur], [route]: [echec(400)] })
    afficherApplication('/mouvements/..%2Futilisateurs%2Fmoi/modifier')
    expect(await screen.findByRole('alert')).toHaveTextContent('Une erreur est survenue')
    expect(compterAppels(route)).toBe(1)
  })
})

describe('Modification', () => {
  it('retour_au_mois_d_origine', async () => {
    simulerApi({ [MOI]: [utilisateur], [LECTURE]: [courses], [MODIFICATION]: [courses] })
    const bouton = await ouvrirFormulaire()
    saisir('Montant (€)', '20')
    saisir('Date', '2027-08-02')
    fireEvent.click(bouton)
    expect(await screen.findByRole('heading', { name: 'mai 2026' })).toBeInTheDocument()
    expect(lireCorpsEnvoye(MODIFICATION)).toEqual({
      libelle: 'Courses',
      montant: 20,
      sens: 'DEPENSE',
      recurrence: 'PONCTUEL',
      categorie: 'BESOIN',
      dateMouvement: '2027-08-02',
      dateFin: null,
    })
  })

  it('depense_vers_entree_et_fixe_vers_ponctuel', async () => {
    const route = 'PUT /api/mouvements/2'
    simulerApi({ [MOI]: [utilisateur], [LECTURE_FIXE]: [loyer], [route]: [sansReponse] })
    const bouton = await ouvrirFormulaire(2)
    saisir('Sens', 'ENTREE')
    saisir('Récurrence', 'PONCTUEL')
    fireEvent.click(bouton)
    expect(lireCorpsEnvoye(route)).toMatchObject({ categorie: null, dateFin: null })
  })

  it('double_clic_y_compris_apres_reponse', async () => {
    const reponse = differer(courses)
    const compterAppels = simulerApi({
      [MOI]: [utilisateur],
      [LECTURE]: [courses],
      [MODIFICATION]: [reponse.reponse],
    })
    const bouton = await ouvrirFormulaire()
    fireEvent.click(bouton)
    fireEvent.click(bouton)
    await act(async () => reponse.repondre())
    fireEvent.click(bouton)
    expect(compterAppels(MODIFICATION)).toBe(1)
  })

  it('statut_400', async () => {
    const erreurs = [{ champ: 'libelle', message: 'le libellé est obligatoire' }]
    simulerApi({
      [MOI]: [utilisateur],
      [LECTURE]: [courses],
      [MODIFICATION]: [echec(400, { erreurs })],
    })
    const bouton = await ouvrirFormulaire()
    saisir('Libellé', '')
    fireEvent.click(bouton)
    await screen.findByText('le libellé est obligatoire')
    expect(screen.getByLabelText('Libellé')).toHaveAccessibleDescription('le libellé est obligatoire')
  })

  it('statut_404', async () => {
    simulerApi({ [MOI]: [utilisateur], [LECTURE]: [courses], [MODIFICATION]: [echec(404)] })
    fireEvent.click(await ouvrirFormulaire())
    await verifierIntrouvable()
  })

  it.each([
    ['statut_409', echec(409)],
    ['statut_500', echec(500)],
    ['reseau_coupe', reseauCoupe],
  ])('%s', async (_cas, panne) => {
    simulerApi({ [MOI]: [utilisateur], [LECTURE]: [courses], [MODIFICATION]: [panne] })
    const bouton = await ouvrirFormulaire()
    saisir('Libellé', 'Marché')
    fireEvent.click(bouton)
    expect(await screen.findByRole('alert')).toHaveTextContent('Une erreur est survenue')
    expect(screen.getByLabelText('Libellé')).toHaveValue('Marché')
    expect(bouton).toBeEnabled()
  })

  it('statut_401', async () => {
    simulerApi({ [MOI]: [utilisateur], [LECTURE]: [courses], [MODIFICATION]: [echec(401)] })
    fireEvent.click(await ouvrirFormulaire())
    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
    expect(screen.getByRole('alert')).toHaveTextContent('Votre session a expiré')
  })
})
