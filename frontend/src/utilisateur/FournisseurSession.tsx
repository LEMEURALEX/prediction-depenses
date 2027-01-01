import { useCallback, useEffect, useMemo, useRef, useState, type ReactNode } from 'react'
import { useNavigate } from 'react-router'
import { ecouterSessionExpiree, ErreurApi, get, post } from '../commun/api'
import { ContexteSession, type EtatSession, type Session } from './contexteSession'
import { MESSAGE_GENERAL } from '../commun/erreursFormulaire'
import type { ConnexionRequest, UtilisateurResponse } from './types'

const SANS_SIGNALEMENT = { ignorerSessionExpiree: true }

/** Ne rejette jamais : tout échec correspond à un état. */
async function lireSession(signal?: AbortSignal): Promise<EtatSession> {
  try {
    const utilisateur = await get<UtilisateurResponse>('/api/utilisateurs/moi', {
      ...SANS_SIGNALEMENT,
      signal,
    })
    return { type: 'connecte', utilisateur }
  } catch (erreur) {
    return estNonAuthentifie(erreur) ? { type: 'anonyme' } : { type: 'injoignable' }
  }
}

/** Après une connexion acceptée, un 401 est anormal : il est accompagné d'un message. */
async function lireSessionOuverte(signal: AbortSignal): Promise<EtatSession> {
  const etat = await lireSession(signal)
  return etat.type === 'anonyme'
    ? { type: 'anonyme', message: { type: 'erreur', texte: MESSAGE_GENERAL } }
    : etat
}

function estNonAuthentifie(erreur: unknown): boolean {
  return erreur instanceof ErreurApi && erreur.statut === 401
}

function FournisseurSession({ children }: { children: ReactNode }) {
  const [etat, setEtat] = useState<EtatSession>({ type: 'verification' })
  const navigate = useNavigate()
  const operation = useRef<AbortController | null>(null)
  const effacements = useRef(0)

  /** Annule l'opération précédente : une réponse tardive ne doit pas remplacer un résultat plus récent. */
  const demarrerOperation = useCallback(() => {
    operation.current?.abort()
    operation.current = new AbortController()
    return operation.current.signal
  }, [])

  useEffect(() => {
    const controleur = new AbortController()
    void lireSession(controleur.signal).then((nouvelEtat) => {
      if (!controleur.signal.aborted) setEtat(nouvelEtat)
    })
    return () => controleur.abort()
  }, [])

  useEffect(
    () =>
      ecouterSessionExpiree(() =>
        // Réponse tardive après une déconnexion : aucune session à signaler
        setEtat((precedent) =>
          precedent.type === 'connecte'
            ? { type: 'anonyme', message: { type: 'erreur', texte: 'Votre session a expiré' } }
            : precedent,
        ),
      ),
    [],
  )

  const effacerMessage = useCallback(() => {
    effacements.current += 1
    setEtat((precedent) =>
      precedent.type === 'anonyme' && precedent.message ? { type: 'anonyme' } : precedent,
    )
  }, [])

  const ouvrirSession = useCallback(
    async (chemin: string, request?: ConnexionRequest) => {
      const signal = demarrerOperation()
      effacerMessage()
      const effacementsAuDepart = effacements.current
      try {
        await post(chemin, request, { ...SANS_SIGNALEMENT, signal })
      } catch (erreur) {
        // Remplacée par une autre opération : son annulation n'est pas un échec à signaler
        if (signal.aborted) return
        throw erreur
      }
      const nouvelEtat = await lireSessionOuverte(signal)
      if (signal.aborted) return
      setEtat(nouvelEtat)
      // Page quittée pendant l'envoi : le message ne doit pas attendre le retour de l'utilisateur
      if (effacements.current !== effacementsAuDepart) effacerMessage()
    },
    [demarrerOperation, effacerMessage],
  )

  const session = useMemo<Session>(
    () => ({
      etat,
      effacerMessage,
      reessayer: async () => {
        const signal = demarrerOperation()
        setEtat({ type: 'verification' })
        const nouvelEtat = await lireSession(signal)
        if (!signal.aborted) setEtat(nouvelEtat)
      },
      connecter: (request) => ouvrirSession('/api/connexion', request),
      connecterDemonstration: () => ouvrirSession('/api/connexion/demonstration'),
      inscrire: async (request) => {
        const signal = demarrerOperation()
        await post<UtilisateurResponse>('/api/utilisateurs', request, { signal })
        // Une autre opération a commencé entre-temps : ne pas remplacer sa session
        if (signal.aborted) return

        // Compte créé : plus aucun échec ne doit ressembler à une erreur d'inscription
        let nouvelEtat: EtatSession
        try {
          await post('/api/connexion', request, { ...SANS_SIGNALEMENT, signal })
          nouvelEtat = await lireSessionOuverte(signal)
        } catch {
          nouvelEtat = {
            type: 'anonyme',
            message: { type: 'succes', texte: 'Votre compte est créé. Connectez-vous.' },
          }
        }
        if (signal.aborted) return
        setEtat(nouvelEtat)
        if (nouvelEtat.type !== 'connecte') void navigate('/connexion', { replace: true })
      },
      deconnecter: async () => {
        const signal = demarrerOperation()
        try {
          await post('/api/deconnexion', undefined, { ...SANS_SIGNALEMENT, signal })
        } catch (erreur) {
          // Session déjà expirée : le résultat voulu est atteint
          if (!estNonAuthentifie(erreur)) throw erreur
        }
        if (!signal.aborted) setEtat({ type: 'anonyme' })
      },
    }),
    [etat, demarrerOperation, effacerMessage, ouvrirSession, navigate],
  )

  return <ContexteSession value={session}>{children}</ContexteSession>
}

export default FournisseurSession
