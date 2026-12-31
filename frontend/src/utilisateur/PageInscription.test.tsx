import { act, fireEvent, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  afficherApplication,
  differer,
  echec,
  EMAIL,
  MOT_DE_PASSE,
  remplirFormulaire,
  reseauCoupe,
  sansReponse,
  simulerApi,
  utilisateur,
  vide,
} from '../test/application'

const MOI = 'GET /api/utilisateurs/moi'
const INSCRIPTION = 'POST /api/utilisateurs'
const CONNEXION = 'POST /api/connexion'
const COMPTE_CREE = 'Votre compte est créé. Connectez-vous.'

const creation = () => Response.json({ email: EMAIL }, { status: 201 })

afterEach(() => vi.unstubAllGlobals())

async function envoyer() {
  fireEvent.click(await remplirFormulaire('Créer mon compte'))
}

function verifierSaisieConservee() {
  expect(screen.getByLabelText('Adresse e-mail')).toHaveValue(EMAIL)
  expect(screen.getByLabelText('Mot de passe')).toHaveValue(MOT_DE_PASSE)
  expect(screen.getByRole('button', { name: 'Créer mon compte' })).toBeEnabled()
}

describe('Formulaire', () => {
  it('autocomplete', async () => {
    simulerApi({ [MOI]: [echec(401)] })
    afficherApplication('/inscription')
    expect(await screen.findByLabelText('Adresse e-mail')).toHaveAttribute('autocomplete', 'email')
    expect(screen.getByLabelText('Mot de passe')).toHaveAttribute('autocomplete', 'new-password')
  })

  it('double_clic', async () => {
    const compterAppels = simulerApi({ [MOI]: [echec(401)], [INSCRIPTION]: [sansReponse] })
    afficherApplication('/inscription')
    const bouton = await remplirFormulaire('Créer mon compte')
    fireEvent.click(bouton)
    fireEvent.click(bouton)
    expect(bouton).toBeDisabled()
    expect(compterAppels(INSCRIPTION)).toBe(1)
  })
})

describe('Inscription acceptée', () => {
  it('connexion_automatique', async () => {
    simulerApi({
      [MOI]: [echec(401), utilisateur],
      [INSCRIPTION]: [creation],
      [CONNEXION]: [vide],
    })
    afficherApplication('/inscription')
    await envoyer()
    expect(await screen.findByText(EMAIL)).toBeInTheDocument()
  })

  it.each([
    ['statut_401', echec(401)],
    ['statut_500', echec(500)],
    ['reseau_coupe', reseauCoupe],
  ])('connexion_%s', async (_cas, panne) => {
    simulerApi({ [MOI]: [echec(401)], [INSCRIPTION]: [creation], [CONNEXION]: [panne] })
    afficherApplication('/inscription')
    await envoyer()
    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
    expect(screen.getByRole('status')).toHaveTextContent(COMPTE_CREE)
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it.each([
    ['statut_500', echec(500)],
    ['reseau_coupe', reseauCoupe],
  ])('lecture_session_%s_puis_nouvel_essai', async (_cas, panne) => {
    simulerApi({
      [MOI]: [echec(401), panne, utilisateur],
      [INSCRIPTION]: [creation],
      [CONNEXION]: [vide],
    })
    afficherApplication('/inscription')
    await envoyer()
    const bouton = await screen.findByRole('button', { name: 'Réessayer' })
    expect(screen.queryByText(COMPTE_CREE)).not.toBeInTheDocument()
    fireEvent.click(bouton)
    expect(await screen.findByText(EMAIL)).toBeInTheDocument()
  })

  it('lecture_session_statut_401', async () => {
    simulerApi({ [MOI]: [echec(401)], [INSCRIPTION]: [creation], [CONNEXION]: [vide] })
    afficherApplication('/inscription')
    await envoyer()
    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
    expect(screen.getByRole('alert').textContent).toMatch(/^Une erreur est survenue/)
    expect(screen.queryByText(COMPTE_CREE)).not.toBeInTheDocument()
  })
})

describe('Inscription refusée', () => {
  it('statut_400', async () => {
    const erreurs = [
      { champ: 'motDePasse', message: 'le mot de passe est obligatoire' },
      { champ: 'motDePasse', message: 'le mot de passe doit avoir au moins 12 caractères' },
    ]
    simulerApi({ [MOI]: [echec(401)], [INSCRIPTION]: [echec(400, { erreurs })] })
    afficherApplication('/inscription')
    await envoyer()
    await screen.findByText('le mot de passe est obligatoire')
    expect(screen.getByLabelText('Mot de passe')).toHaveAccessibleDescription(
      'le mot de passe est obligatoire le mot de passe doit avoir au moins 12 caractères',
    )
    verifierSaisieConservee()
  })

  it('statut_409', async () => {
    simulerApi({ [MOI]: [echec(401)], [INSCRIPTION]: [echec(409)] })
    afficherApplication('/inscription')
    await envoyer()
    await screen.findByText('Cette adresse e-mail est déjà utilisée')
    expect(screen.getByLabelText('Adresse e-mail')).toHaveAccessibleDescription(
      'Cette adresse e-mail est déjà utilisée',
    )
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
    verifierSaisieConservee()
  })

  it.each([
    ['statut_500', echec(500)],
    ['reseau_coupe', reseauCoupe],
  ])('%s', async (_cas, panne) => {
    simulerApi({ [MOI]: [echec(401)], [INSCRIPTION]: [panne] })
    afficherApplication('/inscription')
    await envoyer()
    expect(await screen.findByRole('alert')).toHaveTextContent('Une erreur est survenue')
    verifierSaisieConservee()
  })
})

describe('Page quittée pendant une inscription', () => {
  async function quitterPuisSeConnecter() {
    fireEvent.click(screen.getByRole('link', { name: 'Se connecter' }))
    fireEvent.click(await remplirFormulaire('Se connecter'))
  }

  it('connexion_refusee_entre_temps', async () => {
    const inscription = differer(creation)
    const compterAppels = simulerApi({
      [MOI]: [echec(401)],
      [INSCRIPTION]: [inscription.reponse],
      [CONNEXION]: [echec(401, { detail: 'refus' })],
    })
    afficherApplication('/inscription')
    await envoyer()
    await quitterPuisSeConnecter()
    await screen.findByText('refus')
    await act(async () => inscription.repondre())
    expect(screen.getByRole('alert')).toHaveTextContent('refus')
    expect(screen.queryByText(COMPTE_CREE)).not.toBeInTheDocument()
    expect(compterAppels(CONNEXION)).toBe(1)
  })

  it('connexion_acceptee_entre_temps', async () => {
    const inscription = differer(creation)
    const compterAppels = simulerApi({
      [MOI]: [echec(401), utilisateur],
      [INSCRIPTION]: [inscription.reponse],
      [CONNEXION]: [vide, echec(500)],
    })
    afficherApplication('/inscription')
    await envoyer()
    await quitterPuisSeConnecter()
    await screen.findByText(EMAIL)
    await act(async () => inscription.repondre())
    expect(screen.getByText(EMAIL)).toBeInTheDocument()
    expect(compterAppels(CONNEXION)).toBe(1)
  })
})
