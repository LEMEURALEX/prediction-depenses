import { fireEvent, render, screen } from '@testing-library/react'
import { StrictMode } from 'react'
import { MemoryRouter } from 'react-router'
import { vi } from 'vitest'
import App from '../App'

export type Reponse = () => Response | Promise<Response>

export const EMAIL = 'alice@exemple.fr'
export const MOT_DE_PASSE = 'mot-de-passe-secret'

export const vide = (): Response => new Response(null, { status: 204 })
export const utilisateur = (): Response => Response.json({ email: EMAIL })
export const echec =
  (statut: number, corps: object = {}): Reponse =>
  () =>
    Response.json(corps, { status: statut })
export const reseauCoupe: Reponse = () => Promise.reject(new TypeError('Failed to fetch'))
export const sansReponse: Reponse = () => new Promise<Response>(() => {})

const LISTE_DU_MOIS = 'GET /api/mouvements?mois='
const listeVide: Reponse = () => Response.json([])

/** Réponse envoyée seulement à l'appel de `repondre`. */
export function differer(reponse: Reponse) {
  let repondre = () => {}
  const attente = new Promise<Response>((resolve) => {
    repondre = () => resolve(reponse())
  })
  return { reponse: () => attente, repondre: () => repondre() }
}

/**
 * Simule l'API : pour chaque « MÉTHODE chemin », les réponses successives, la dernière étant répétée.
 * Sans réponse prévue, la liste des mouvements d'un mois est vide : toute session ouverte l'affiche.
 * Renvoie le nombre d'appels reçus par une route.
 */
export function simulerApi(routes: Record<string, Reponse[]>) {
  const appels: string[] = []
  vi.stubGlobal('fetch', vi.fn((chemin: string, requete: RequestInit) => {
    // Premier effet de StrictMode, annulé aussitôt : il ne consomme pas de réponse
    if (requete.signal?.aborted) return reseauCoupe()
    const route = `${requete.method} ${chemin}`
    const reponses = routes[route] ?? (route.startsWith(LISTE_DU_MOIS) ? [listeVide] : undefined)
    if (!reponses) throw new Error(`Appel inattendu : ${route}`)
    const rang = appels.filter((appel) => appel === route).length
    appels.push(route)
    return Promise.resolve(reponses[Math.min(rang, reponses.length - 1)]())
  }))
  return (route: string) => appels.filter((appel) => appel === route).length
}

/** Corps JSON du dernier appel reçu par une route. */
export function lireCorpsEnvoye(route: string): unknown {
  const appel = vi
    .mocked(fetch)
    .mock.calls.findLast(([chemin, requete]) => `${requete?.method} ${String(chemin)}` === route)
  if (!appel) throw new Error(`Aucun appel : ${route}`)
  return JSON.parse(String(appel[1]?.body))
}

export function afficherApplication(chemin: string, strict = false) {
  const application = (
    <MemoryRouter initialEntries={[chemin]}>
      <App />
    </MemoryRouter>
  )
  return render(strict ? <StrictMode>{application}</StrictMode> : application)
}

/** Remplit le formulaire affiché et renvoie son bouton d'envoi. */
export async function remplirFormulaire(libelleBouton: string) {
  const bouton = await screen.findByRole('button', { name: libelleBouton })
  fireEvent.change(screen.getByLabelText('Adresse e-mail'), { target: { value: EMAIL } })
  fireEvent.change(screen.getByLabelText('Mot de passe'), { target: { value: MOT_DE_PASSE } })
  return bouton
}
