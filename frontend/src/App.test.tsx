import { screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  afficherApplication,
  echec,
  EMAIL,
  sansReponse,
  simulerApi,
  utilisateur,
} from './test/application'

const MOI = 'GET /api/utilisateurs/moi'

afterEach(() => vi.unstubAllGlobals())

describe('Navigation', () => {
  it.each([
    '/',
    '/inconnue',
    '/budget',
    '/mouvements',
    '/mouvements/nouveau',
    '/mouvements/1/modifier',
    '/previsions',
  ])('sans_connexion_%s', async (chemin) => {
    simulerApi({ [MOI]: [echec(401)] })
    afficherApplication(chemin)
    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it.each(['/', '/connexion', '/inscription', '/inconnue'])('deja_connecte_%s', async (chemin) => {
    simulerApi({ [MOI]: [utilisateur] })
    afficherApplication(chemin)
    expect(await screen.findByRole('heading', { name: 'Budget' })).toBeInTheDocument()
    expect(screen.getByText(EMAIL)).toBeInTheDocument()
  })

  it('mode_strict', async () => {
    simulerApi({ [MOI]: [utilisateur] })
    afficherApplication('/', true)
    expect(await screen.findByText(EMAIL)).toBeInTheDocument()
  })

  it('verification_en_cours', () => {
    simulerApi({ [MOI]: [sansReponse] })
    afficherApplication('/')
    expect(screen.getByRole('status')).toHaveTextContent('Chargement…')
    expect(screen.queryByRole('heading')).not.toBeInTheDocument()
    expect(screen.queryByRole('button')).not.toBeInTheDocument()
  })
})
