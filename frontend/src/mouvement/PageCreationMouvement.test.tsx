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
import { COURSES, saisir, saisirDateIncomplete } from '../test/mouvement'

const MOI = 'GET /api/utilisateurs/moi'
const CREATION = 'POST /api/mouvements'

const creation = (dateMouvement: string) => () =>
  Response.json({ ...COURSES, dateMouvement }, { status: 201 })

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date'], now: new Date(2026, 11, 15) })
})

afterEach(() => {
  vi.useRealTimers()
  vi.unstubAllGlobals()
})

async function ouvrirFormulaire(chemin = '/mouvements/nouveau') {
  afficherApplication(chemin)
  return screen.findByRole('button', { name: 'Ajouter' })
}

function remplir() {
  saisir('Libellé', 'Courses')
  saisir('Montant (€)', '12,50')
  saisir('Catégorie', 'BESOIN')
}

describe('Formulaire', () => {
  it('ouverture_depuis_liste_puis_annulation', async () => {
    simulerApi({ [MOI]: [utilisateur] })
    afficherApplication('/mouvements?mois=2026-03')
    fireEvent.click(await screen.findByRole('link', { name: 'Ajouter un mouvement' }))
    fireEvent.click(await screen.findByRole('link', { name: 'Annuler' }))
    expect(await screen.findByRole('heading', { name: 'mars 2026' })).toBeInTheDocument()
  })

  it('valeurs_initiales', async () => {
    simulerApi({ [MOI]: [utilisateur] })
    await ouvrirFormulaire()
    expect(screen.getByLabelText('Sens')).toHaveValue('DEPENSE')
    expect(screen.getByLabelText('Récurrence')).toHaveValue('PONCTUEL')
    expect(screen.getByLabelText('Date')).toHaveValue('2026-12-15')
    expect(screen.getByLabelText('Catégorie')).toHaveValue('')
    expect(screen.queryByLabelText('Date de fin (facultative)')).not.toBeInTheDocument()
  })

  it.each([
    ['ENTREE', 'ENTREE'],
    ['DEPENSE', 'DEPENSE'],
    ['abc', 'DEPENSE'],
  ])('sens_demande_%s', async (demande, affiche) => {
    simulerApi({ [MOI]: [utilisateur] })
    await ouvrirFormulaire(`/mouvements/nouveau?mois=2026-12&sens=${demande}`)
    expect(screen.getByLabelText('Sens')).toHaveValue(affiche)
  })

  it('champs_selon_sens_et_recurrence', async () => {
    simulerApi({ [MOI]: [utilisateur] })
    await ouvrirFormulaire()
    saisir('Sens', 'ENTREE')
    saisir('Récurrence', 'FIXE')
    expect(screen.queryByLabelText('Catégorie')).not.toBeInTheDocument()
    expect(screen.getByLabelText('Date de fin (facultative)')).toBeInTheDocument()
  })
})

describe('Envoi', () => {
  it.each(['12,50', '12.50'])('montant_%s', async (montant) => {
    simulerApi({ [MOI]: [utilisateur], [CREATION]: [sansReponse] })
    const bouton = await ouvrirFormulaire()
    remplir()
    saisir('Montant (€)', montant)
    fireEvent.click(bouton)
    expect(lireCorpsEnvoye(CREATION)).toEqual({
      libelle: 'Courses',
      montant: 12.5,
      sens: 'DEPENSE',
      recurrence: 'PONCTUEL',
      categorie: 'BESOIN',
      dateMouvement: '2026-12-15',
      dateFin: null,
    })
  })

  it('champs_vides', async () => {
    simulerApi({ [MOI]: [utilisateur], [CREATION]: [sansReponse] })
    const bouton = await ouvrirFormulaire()
    saisir('Date', '')
    fireEvent.click(bouton)
    expect(lireCorpsEnvoye(CREATION)).toMatchObject({
      montant: null,
      categorie: null,
      dateMouvement: null,
    })
  })

  it('champs_masques', async () => {
    simulerApi({ [MOI]: [utilisateur], [CREATION]: [sansReponse] })
    const bouton = await ouvrirFormulaire()
    remplir()
    saisir('Récurrence', 'FIXE')
    saisir('Date de fin (facultative)', '2027-03-01')
    saisir('Récurrence', 'PONCTUEL')
    saisir('Sens', 'ENTREE')
    fireEvent.click(bouton)
    expect(lireCorpsEnvoye(CREATION)).toMatchObject({ categorie: null, dateFin: null })
  })

  it('date_de_fin', async () => {
    simulerApi({ [MOI]: [utilisateur], [CREATION]: [sansReponse] })
    const bouton = await ouvrirFormulaire()
    remplir()
    saisir('Récurrence', 'FIXE')
    saisir('Date de fin (facultative)', '2027-03-01')
    fireEvent.click(bouton)
    expect(lireCorpsEnvoye(CREATION)).toMatchObject({ recurrence: 'FIXE', dateFin: '2027-03-01' })
  })

  it('double_clic_y_compris_apres_reponse', async () => {
    const reponse = differer(creation('2026-12-15'))
    const compterAppels = simulerApi({ [MOI]: [utilisateur], [CREATION]: [reponse.reponse] })
    const bouton = await ouvrirFormulaire()
    remplir()
    fireEvent.click(bouton)
    fireEvent.click(bouton)
    expect(bouton).toBeDisabled()
    await act(async () => reponse.repondre())
    fireEvent.click(bouton)
    expect(await screen.findByRole('heading', { name: 'Mouvements' })).toBeInTheDocument()
    expect(compterAppels(CREATION)).toBe(1)
  })

  it.each([
    ['2027-03-10', 'mars 2027'],
    ['1999-12-31', 'décembre 2026'],
  ])('retour_au_mois_du_%s', async (date, mois) => {
    simulerApi({ [MOI]: [utilisateur], [CREATION]: [creation(date)] })
    const bouton = await ouvrirFormulaire('/mouvements/nouveau?mois=2026-05')
    remplir()
    saisir('Date', date)
    fireEvent.click(bouton)
    expect(await screen.findByRole('heading', { name: mois })).toBeInTheDocument()
  })
})

describe('Saisie refusée sans appel', () => {
  it.each([
    ['abc', "le montant n'est pas un nombre"],
    ['1234567890123456', 'le montant a trop de chiffres'],
  ])('montant_%s', async (montant, message) => {
    const compterAppels = simulerApi({ [MOI]: [utilisateur] })
    const bouton = await ouvrirFormulaire()
    saisir('Montant (€)', montant)
    fireEvent.click(bouton)
    expect(screen.getByLabelText('Montant (€)')).toHaveAccessibleDescription(message)
    expect(screen.getByLabelText('Montant (€)')).toHaveValue(montant)
    expect(compterAppels(CREATION)).toBe(0)
  })

  it.each(['Date', 'Date de fin (facultative)'])('date_incomplete_%s', async (champ) => {
    const compterAppels = simulerApi({ [MOI]: [utilisateur] })
    const bouton = await ouvrirFormulaire()
    remplir()
    saisir('Récurrence', 'FIXE')
    saisirDateIncomplete(champ)
    fireEvent.click(bouton)
    expect(screen.getByLabelText(champ)).toHaveAccessibleDescription('la date est incomplète')
    expect(compterAppels(CREATION)).toBe(0)
  })
})

describe('Envoi refusé', () => {
  it('statut_400_decimales', async () => {
    const message = 'le montant doit avoir au plus 10 chiffres avant la virgule et 2 après'
    simulerApi({
      [MOI]: [utilisateur],
      [CREATION]: [echec(400, { erreurs: [{ champ: 'montant', message }] })],
    })
    const bouton = await ouvrirFormulaire()
    remplir()
    saisir('Montant (€)', '12,345')
    fireEvent.click(bouton)
    expect(await screen.findByText(message)).toBeInTheDocument()
    expect(screen.getByLabelText('Montant (€)')).toHaveAccessibleDescription(message)
    expect(lireCorpsEnvoye(CREATION)).toMatchObject({ montant: 12.345 })
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('statut_400_chaque_champ', async () => {
    const champs = {
      libelle: 'Libellé',
      montant: 'Montant (€)',
      sens: 'Sens',
      recurrence: 'Récurrence',
      categorie: 'Catégorie',
      dateMouvement: 'Date',
      dateFin: 'Date de fin (facultative)',
    }
    const erreurs = Object.keys(champs).map((champ) => ({ champ, message: `refus ${champ}` }))
    simulerApi({ [MOI]: [utilisateur], [CREATION]: [echec(400, { erreurs })] })
    const bouton = await ouvrirFormulaire()
    saisir('Récurrence', 'FIXE')
    fireEvent.click(bouton)
    await screen.findByText('refus libelle')
    for (const [champ, libelle] of Object.entries(champs)) {
      expect(screen.getByLabelText(libelle)).toHaveAccessibleDescription(`refus ${champ}`)
      expect(screen.getByLabelText(libelle)).toBeInvalid()
    }
  })

  it.each([
    ['statut_409', echec(409)],
    ['statut_500', echec(500)],
    ['reseau_coupe', reseauCoupe],
  ])('%s', async (_cas, panne) => {
    simulerApi({ [MOI]: [utilisateur], [CREATION]: [panne] })
    const bouton = await ouvrirFormulaire()
    remplir()
    fireEvent.click(bouton)
    expect(await screen.findByRole('alert')).toHaveTextContent('Une erreur est survenue')
    expect(screen.getByLabelText('Libellé')).toHaveValue('Courses')
    expect(screen.getByLabelText('Montant (€)')).toHaveValue('12,50')
    expect(screen.getByLabelText('Catégorie')).toHaveValue('BESOIN')
    expect(bouton).toBeEnabled()
  })

  it('statut_401', async () => {
    simulerApi({ [MOI]: [utilisateur], [CREATION]: [echec(401)] })
    fireEvent.click(await ouvrirFormulaire())
    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
    expect(screen.getByRole('alert')).toHaveTextContent('Votre session a expiré')
  })
})
