import { act, fireEvent, screen, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { get } from '../commun/api'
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
const CONNEXION = 'POST /api/connexion'
const DISPONIBILITE = 'GET /api/connexion/demonstration'
const DEMONSTRATION = 'POST /api/connexion/demonstration'
const REFUS = "Identifiants invalides ou trop d'essais : réessayez plus tard"

afterEach(() => {
  vi.unstubAllGlobals()
  vi.restoreAllMocks()
})

async function envoyer() {
  fireEvent.click(await remplirFormulaire('Se connecter'))
}

function verifierSaisieConservee() {
  expect(screen.getByLabelText('Adresse e-mail')).toHaveValue(EMAIL)
  expect(screen.getByLabelText('Mot de passe')).toHaveValue(MOT_DE_PASSE)
  expect(screen.getByRole('button', { name: 'Se connecter' })).toBeEnabled()
}

describe('Formulaire', () => {
  it('autocomplete', async () => {
    simulerApi({ [MOI]: [echec(401)] })
    afficherApplication('/connexion')
    expect(await screen.findByLabelText('Adresse e-mail')).toHaveAttribute('autocomplete', 'email')
    expect(screen.getByLabelText('Mot de passe')).toHaveAttribute('autocomplete', 'current-password')
  })

  it('double_clic', async () => {
    const compterAppels = simulerApi({ [MOI]: [echec(401)], [CONNEXION]: [sansReponse] })
    afficherApplication('/connexion')
    const bouton = await remplirFormulaire('Se connecter')
    fireEvent.click(bouton)
    fireEvent.click(bouton)
    expect(bouton).toBeDisabled()
    expect(compterAppels(CONNEXION)).toBe(1)
  })

  it('aucun_secret_expose', async () => {
    const console_ = (['log', 'info', 'warn', 'error', 'debug'] as const).map((methode) =>
      vi.spyOn(console, methode),
    )
    simulerApi({ [MOI]: [echec(401)], [CONNEXION]: [echec(500)] })
    afficherApplication('/connexion')
    await envoyer()
    await screen.findByRole('alert')
    expect(localStorage).toHaveLength(0)
    expect(sessionStorage).toHaveLength(0)
    expect(window.location.href).not.toContain(MOT_DE_PASSE)
    // Envoi natif, si JavaScript échouait : le mot de passe irait dans le corps, pas dans l'URL
    expect(screen.getByLabelText<HTMLInputElement>('Mot de passe').form?.method).toBe('post')
    console_.forEach((espion) => expect(espion).not.toHaveBeenCalled())
  })
})

describe('Connexion acceptée', () => {
  it('redirection_accueil', async () => {
    simulerApi({ [MOI]: [echec(401), utilisateur], [CONNEXION]: [vide] })
    afficherApplication('/connexion')
    await envoyer()
    expect(await screen.findByText(EMAIL)).toBeInTheDocument()
  })

  it.each([
    ['statut_500', echec(500)],
    ['reseau_coupe', reseauCoupe],
  ])('lecture_session_%s_puis_nouvel_essai', async (_cas, panne) => {
    const compterAppels = simulerApi({
      [MOI]: [echec(401), panne, utilisateur],
      [CONNEXION]: [vide],
    })
    afficherApplication('/connexion')
    await envoyer()
    fireEvent.click(await screen.findByRole('button', { name: 'Réessayer' }))
    expect(await screen.findByText(EMAIL)).toBeInTheDocument()
    expect(compterAppels(CONNEXION)).toBe(1)
  })

  it('lecture_session_statut_401', async () => {
    simulerApi({ [MOI]: [echec(401)], [CONNEXION]: [vide] })
    afficherApplication('/connexion')
    await envoyer()
    expect((await screen.findByRole('alert')).textContent).toMatch(/^Une erreur est survenue/)
    expect(screen.getByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
  })
})

describe('Connexion refusée', () => {
  it('statut_400', async () => {
    const erreurs = [
      { champ: 'email', message: "l'email n'est pas valide" },
      { champ: 'email', message: "l'email ne doit pas dépasser 254 caractères" },
      { champ: 'motDePasse', message: 'le mot de passe est obligatoire' },
    ]
    simulerApi({ [MOI]: [echec(401)], [CONNEXION]: [echec(400, { erreurs })] })
    afficherApplication('/connexion')
    await envoyer()
    await screen.findByText("l'email n'est pas valide")
    const email = screen.getByLabelText('Adresse e-mail')
    expect(email).toBeInvalid()
    expect(email).toHaveAccessibleDescription(
      "l'email n'est pas valide l'email ne doit pas dépasser 254 caractères",
    )
    expect(screen.getByLabelText('Mot de passe')).toHaveAccessibleDescription(
      'le mot de passe est obligatoire',
    )
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
    verifierSaisieConservee()
  })

  it.each([
    ['statut_400_sans_erreurs', echec(400), 'Une erreur est survenue'],
    [
      'statut_400_champ_inconnu',
      echec(400, { erreurs: [{ champ: 'autre', message: 'refusé' }] }),
      'Une erreur est survenue',
    ],
    ['statut_401', echec(401, { detail: REFUS }), REFUS],
    ['statut_403', echec(403), 'Une erreur est survenue'],
    ['statut_500', echec(500), 'Une erreur est survenue'],
    ['reseau_coupe', reseauCoupe, 'Une erreur est survenue'],
  ])('%s', async (_cas, reponse, message) => {
    simulerApi({ [MOI]: [echec(401)], [CONNEXION]: [reponse] })
    afficherApplication('/connexion')
    await envoyer()
    expect(await screen.findByRole('alert')).toHaveTextContent(message)
    verifierSaisieConservee()
  })
})

describe('Démonstration', () => {
  const trouverBouton = () => screen.findByRole('button', { name: 'Essayer la démonstration' })

  it('connexion_acceptee', async () => {
    simulerApi({
      [MOI]: [echec(401), utilisateur],
      [DISPONIBILITE]: [vide],
      [DEMONSTRATION]: [vide],
    })
    afficherApplication('/connexion')
    const bouton = await trouverBouton()
    expect(bouton).toHaveAccessibleDescription(
      "Compte partagé entre tous les visiteurs, remis à zéro chaque nuit. N'y saisissez rien de personnel.",
    )
    fireEvent.click(bouton)
    expect(await screen.findByText(EMAIL)).toBeInTheDocument()
  })

  it.each([
    ['statut_404', echec(404)],
    ['statut_500', echec(500)],
    ['reseau_coupe', reseauCoupe],
  ])('connexion_refusee_%s', async (_cas, reponse) => {
    simulerApi({ [MOI]: [echec(401)], [DISPONIBILITE]: [vide], [DEMONSTRATION]: [reponse] })
    afficherApplication('/connexion')
    fireEvent.click(await trouverBouton())
    expect(await screen.findByRole('alert')).toHaveTextContent('Une erreur est survenue')
    expect(await trouverBouton()).toBeEnabled()
  })

  it('double_clic', async () => {
    const compterAppels = simulerApi({
      [MOI]: [echec(401)],
      [DISPONIBILITE]: [vide],
      [DEMONSTRATION]: [sansReponse],
    })
    afficherApplication('/connexion')
    const bouton = await trouverBouton()
    fireEvent.click(bouton)
    fireEvent.click(bouton)
    expect(bouton).toBeDisabled()
    expect(compterAppels(DEMONSTRATION)).toBe(1)
  })

  it.each([
    ['formulaire_puis_demonstration', CONNEXION, DEMONSTRATION, ['Se connecter', 'Essayer la démonstration']],
    ['demonstration_puis_formulaire', DEMONSTRATION, CONNEXION, ['Essayer la démonstration', 'Se connecter']],
  ])('annulation_sans_alerte_%s', async (_cas, annulee, suivante, boutons) => {
    const interrompue = differer(reseauCoupe)
    const compterAppels = simulerApi({
      [MOI]: [echec(401)],
      [DISPONIBILITE]: [vide],
      [annulee]: [interrompue.reponse],
      [suivante]: [sansReponse],
    })
    afficherApplication('/connexion')
    await trouverBouton()
    await remplirFormulaire('Se connecter')
    boutons.forEach((name) => fireEvent.click(screen.getByRole('button', { name })))
    expect(compterAppels(suivante)).toBe(1)
    await act(async () => interrompue.repondre())
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it.each([
    ['statut_200', utilisateur],
    ['statut_404', echec(404)],
    ['statut_500', echec(500)],
    ['reseau_coupe', reseauCoupe],
  ])('bouton_absent_%s', async (_cas, reponse) => {
    const disponibilite = differer(reponse)
    simulerApi({ [MOI]: [echec(401)], [DISPONIBILITE]: [disponibilite.reponse] })
    afficherApplication('/connexion')
    await screen.findByRole('button', { name: 'Se connecter' })
    await act(async () => disponibilite.repondre())
    expect(screen.queryByRole('button', { name: 'Essayer la démonstration' })).not.toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })
})

describe('Message de session', () => {
  async function expirerSession() {
    simulerApi({
      [MOI]: [utilisateur],
      'GET /api/autre': [echec(401)],
      [CONNEXION]: [echec(401, { detail: REFUS })],
    })
    afficherApplication('/')
    await screen.findByText(EMAIL)
    await act(() => get('/api/autre').catch(() => {}))
    await screen.findByText('Votre session a expiré')
  }

  it('efface_au_nouvel_essai', async () => {
    await expirerSession()
    await envoyer()
    expect(screen.queryByText('Votre session a expiré')).not.toBeInTheDocument()
    await screen.findByText(REFUS)
    expect(screen.getAllByRole('alert')).toHaveLength(1)
  })

  it('efface_au_changement_de_page', async () => {
    await expirerSession()
    fireEvent.click(screen.getByRole('link', { name: 'Créer un compte' }))
    fireEvent.click(await screen.findByRole('link', { name: 'Se connecter' }))
    await screen.findByRole('heading', { name: 'Connexion' })
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('absent_si_page_quittee_pendant_envoi', async () => {
    const lecture = differer(echec(401))
    const compterAppels = simulerApi({
      [MOI]: [echec(401), lecture.reponse],
      [CONNEXION]: [vide],
    })
    afficherApplication('/connexion')
    await envoyer()
    await waitFor(() => expect(compterAppels(MOI)).toBe(2))
    fireEvent.click(screen.getByRole('link', { name: 'Créer un compte' }))
    await screen.findByRole('heading', { name: 'Inscription' })
    await act(async () => lecture.repondre())
    fireEvent.click(screen.getByRole('link', { name: 'Se connecter' }))
    await screen.findByRole('heading', { name: 'Connexion' })
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })
})
