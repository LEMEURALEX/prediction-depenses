import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { useNavigate } from 'react-router'
import { ecouterSessionExpiree, ErreurApi, get, post } from '../commun/api'
import { ContexteSession, type EtatSession, type Session } from './contexteSession'
import { MESSAGE_GENERAL } from './erreursFormulaire'
import type { UtilisateurResponse } from './types'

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
async function lireSessionOuverte(): Promise<EtatSession> {
  const etat = await lireSession()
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
        setEtat({
          type: 'anonyme',
          message: { type: 'erreur', texte: 'Votre session a expiré' },
        }),
      ),
    [],
  )

  const effacerMessage = useCallback(
    () =>
      setEtat((precedent) =>
        precedent.type === 'anonyme' && precedent.message ? { type: 'anonyme' } : precedent,
      ),
    [],
  )

  const session = useMemo<Session>(
    () => ({
      etat,
      effacerMessage,
      reessayer: async () => {
        setEtat({ type: 'verification' })
        setEtat(await lireSession())
      },
      connecter: async (request) => {
        effacerMessage()
        await post('/api/connexion', request, SANS_SIGNALEMENT)
        setEtat(await lireSessionOuverte())
      },
      inscrire: async (request) => {
        await post<UtilisateurResponse>('/api/utilisateurs', request)

        // Compte créé : plus aucun échec ne doit ressembler à une erreur d'inscription
        let nouvelEtat: EtatSession
        try {
          await post('/api/connexion', request, SANS_SIGNALEMENT)
          nouvelEtat = await lireSessionOuverte()
        } catch {
          nouvelEtat = {
            type: 'anonyme',
            message: { type: 'succes', texte: 'Votre compte est créé. Connectez-vous.' },
          }
        }
        setEtat(nouvelEtat)
        if (nouvelEtat.type !== 'connecte') void navigate('/connexion', { replace: true })
      },
      deconnecter: async () => {
        try {
          await post('/api/deconnexion', undefined, SANS_SIGNALEMENT)
        } catch (erreur) {
          // Session déjà expirée : le résultat voulu est atteint
          if (!estNonAuthentifie(erreur)) throw erreur
        }
        setEtat({ type: 'anonyme' })
      },
    }),
    [etat, effacerMessage, navigate],
  )

  return <ContexteSession value={session}>{children}</ContexteSession>
}

export default FournisseurSession
