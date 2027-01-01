import { createContext, useContext } from 'react'
import type { ConnexionRequest, UtilisateurRequest, UtilisateurResponse } from './types'

export interface MessageSession {
  type: 'erreur' | 'succes'
  texte: string
}

export type EtatSession =
  | { type: 'verification' }
  | { type: 'injoignable' }
  | { type: 'anonyme'; message?: MessageSession }
  | { type: 'connecte'; utilisateur: UtilisateurResponse }

export interface Session {
  etat: EtatSession
  /** Relance la vérification après un échec. */
  reessayer: () => Promise<void>
  /** Rejette si les identifiants ne sont pas acceptés. */
  connecter: (request: ConnexionRequest) => Promise<void>
  /** Rejette si la démonstration n'est pas disponible. */
  connecterDemonstration: () => Promise<void>
  /** Rejette si le compte n'est pas créé. */
  inscrire: (request: UtilisateurRequest) => Promise<void>
  /** Rejette si la déconnexion échoue : l'utilisateur est toujours connecté. */
  deconnecter: () => Promise<void>
  effacerMessage: () => void
}

export const ContexteSession = createContext<Session | null>(null)

export function useSession(): Session {
  const session = useContext(ContexteSession)
  if (session === null) throw new Error('useSession doit être appelé dans FournisseurSession')
  return session
}
