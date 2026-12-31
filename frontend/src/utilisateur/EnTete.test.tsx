import { fireEvent, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  afficherApplication,
  echec,
  EMAIL,
  reseauCoupe,
  simulerApi,
  utilisateur,
  vide,
} from '../test/application'

const MOI = 'GET /api/utilisateurs/moi'
const DECONNEXION = 'POST /api/deconnexion'

afterEach(() => vi.unstubAllGlobals())

describe('Déconnexion', () => {
  it.each([
    ['statut_204', vide],
    ['statut_401', echec(401)],
  ])('%s', async (_cas, reponse) => {
    const compterAppels = simulerApi({ [MOI]: [utilisateur], [DECONNEXION]: [reponse] })
    afficherApplication('/')
    const bouton = await screen.findByRole('button', { name: 'Se déconnecter' })
    fireEvent.click(bouton)
    fireEvent.click(bouton)
    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
    expect(compterAppels(DECONNEXION)).toBe(1)
  })

  it.each([
    ['statut_500', echec(500)],
    ['reseau_coupe', reseauCoupe],
  ])('%s', async (_cas, panne) => {
    simulerApi({ [MOI]: [utilisateur], [DECONNEXION]: [panne] })
    afficherApplication('/')
    const bouton = await screen.findByRole('button', { name: 'Se déconnecter' })
    fireEvent.click(bouton)
    expect(await screen.findByRole('alert')).toHaveTextContent('Une erreur est survenue')
    expect(screen.getByText(EMAIL)).toBeInTheDocument()
    expect(bouton).toBeEnabled()
  })
})
