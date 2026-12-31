import { fireEvent, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { afficherApplication, echec, simulerApi, utilisateur } from './test/application'

const MOI = 'GET /api/utilisateurs/moi'

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date'], now: new Date(2026, 11, 15) })
})

afterEach(() => {
  vi.useRealTimers()
  vi.unstubAllGlobals()
})

async function verifierPage(titre: string, mois: string) {
  expect(await screen.findByRole('heading', { name: titre })).toBeInTheDocument()
  expect(screen.getByRole('heading', { name: mois })).toBeInTheDocument()
}

function verifierOngletActif(actif: string, inactif: string) {
  expect(screen.getByRole('link', { name: actif })).toHaveAttribute('aria-current', 'page')
  expect(screen.getByRole('link', { name: inactif })).not.toHaveAttribute('aria-current')
}

describe('Onglets', () => {
  it('mois_conserve_dans_les_deux_sens', async () => {
    simulerApi({ [MOI]: [utilisateur] })
    afficherApplication('/budget?mois=2026-03')
    await verifierPage('Budget', 'mars 2026')
    verifierOngletActif('Budget', 'Mouvements')

    fireEvent.click(screen.getByRole('link', { name: 'Mouvements' }))
    await verifierPage('Mouvements', 'mars 2026')
    verifierOngletActif('Mouvements', 'Budget')

    fireEvent.click(screen.getByRole('button', { name: 'Mois suivant' }))
    fireEvent.click(screen.getByRole('link', { name: 'Budget' }))
    await verifierPage('Budget', 'avril 2026')
  })

  it('creation_dans_onglet_mouvements', async () => {
    simulerApi({ [MOI]: [utilisateur] })
    afficherApplication('/mouvements/nouveau?mois=2026-03')
    await screen.findByRole('heading', { name: 'Nouveau mouvement' })
    verifierOngletActif('Mouvements', 'Budget')
    fireEvent.click(screen.getByRole('link', { name: 'Budget' }))
    await verifierPage('Budget', 'mars 2026')
  })

  it('absents_sans_connexion', async () => {
    simulerApi({ [MOI]: [echec(401)] })
    afficherApplication('/connexion')
    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
    expect(screen.queryByRole('navigation')).not.toBeInTheDocument()
  })
})
