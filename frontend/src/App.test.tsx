import { render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import App from './App'

afterEach(() => vi.unstubAllGlobals())

describe('App', () => {
  it.each([
    [200, 'Connecté'],
    [401, 'Non connecté'],
    [500, 'Erreur 500'],
    [502, 'API injoignable'],
  ])('reponse_%i', async (statut, message) => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('{}', { status: statut })))
    render(<App />)
    expect(await screen.findByText(message)).toBeInTheDocument()
  })

  it('api_injoignable', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))
    render(<App />)
    expect(await screen.findByText('API injoignable')).toBeInTheDocument()
  })
})
