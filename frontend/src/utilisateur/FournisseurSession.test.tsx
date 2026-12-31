import { act, fireEvent, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { get } from '../commun/api'
import {
  afficherApplication,
  echec,
  EMAIL,
  reseauCoupe,
  simulerApi,
  utilisateur,
} from '../test/application'

const MOI = 'GET /api/utilisateurs/moi'

afterEach(() => vi.unstubAllGlobals())

describe('FournisseurSession', () => {
  it('session_expiree', async () => {
    simulerApi({ [MOI]: [utilisateur], 'GET /api/autre': [echec(401)] })
    afficherApplication('/')
    await screen.findByText(EMAIL)
    await act(() => get('/api/autre').catch(() => {}))
    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
    expect(screen.getByRole('alert')).toHaveTextContent('Votre session a expiré')
  })

  it.each([
    ['statut_500', echec(500)],
    ['reseau_coupe', reseauCoupe],
  ])('demarrage_%s_puis_nouvel_essai', async (_cas, panne) => {
    simulerApi({ [MOI]: [panne, utilisateur] })
    afficherApplication('/')
    const bouton = await screen.findByRole('button', { name: 'Réessayer' })
    expect(screen.getByRole('alert')).toHaveTextContent('Une erreur est survenue')
    fireEvent.click(bouton)
    expect(await screen.findByText(EMAIL)).toBeInTheDocument()
  })
})
