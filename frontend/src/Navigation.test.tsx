import { fireEvent, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { afficherApplication, echec, EMAIL, simulerApi, utilisateur } from './test/application'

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

function verifierOngletActif(actif: string) {
  const actifs = screen.getAllByRole('link', { current: 'page' })
  expect(actifs.map((lien) => lien.textContent)).toEqual([actif])
}

describe('Onglets', () => {
  it('mois_conserve_entre_onglets', async () => {
    simulerApi({ [MOI]: [utilisateur] })
    afficherApplication('/budget?mois=2026-03')
    await verifierPage('Budget', 'mars 2026')
    verifierOngletActif('Budget')

    fireEvent.click(screen.getByRole('link', { name: 'Mouvements' }))
    await verifierPage('Mouvements', 'mars 2026')
    verifierOngletActif('Mouvements')

    fireEvent.click(screen.getByRole('button', { name: 'Mois suivant' }))
    fireEvent.click(screen.getByRole('link', { name: 'Prévisions' }))
    await verifierPage('Prévisions', 'avril 2026')
    verifierOngletActif('Prévisions')

    fireEvent.click(screen.getByRole('button', { name: 'Mois suivant' }))
    fireEvent.click(screen.getByRole('link', { name: 'Budget' }))
    await verifierPage('Budget', 'mai 2026')
  })

  it('creation_dans_onglet_mouvements', async () => {
    simulerApi({ [MOI]: [utilisateur] })
    afficherApplication('/mouvements/nouveau?mois=2026-03')
    await screen.findByRole('heading', { name: 'Nouveau mouvement' })
    verifierOngletActif('Mouvements')
    fireEvent.click(screen.getByRole('link', { name: 'Budget' }))
    await verifierPage('Budget', 'mars 2026')
  })

  it('ordre_identite_onglets_deconnexion_contenu', async () => {
    simulerApi({ [MOI]: [utilisateur] })
    afficherApplication('/mouvements?mois=2026-03')
    await verifierPage('Mouvements', 'mars 2026')
    const attendus = [
      screen.getByText(EMAIL),
      screen.getByRole('link', { name: 'Budget' }),
      screen.getByRole('link', { name: 'Mouvements' }),
      screen.getByRole('link', { name: 'Prévisions' }),
      screen.getByRole('button', { name: 'Se déconnecter' }),
      screen.getByRole('button', { name: 'Mois précédent' }),
      screen.getByRole('button', { name: 'Mois suivant' }),
      screen.getByRole('link', { name: 'Ajouter un mouvement' }),
    ]
    const enOrdre = [...document.querySelectorAll<HTMLElement>('*')].filter((element) =>
      attendus.includes(element),
    )
    expect(enOrdre).toEqual(attendus)
  })

  it('absents_sans_connexion', async () => {
    simulerApi({ [MOI]: [echec(401)] })
    afficherApplication('/connexion')
    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
    expect(screen.queryByRole('navigation')).not.toBeInTheDocument()
  })
})
