/** Identique à `ErreurChamp` dans `GestionnaireErreurs` côté backend. */
export interface ErreurChamp {
  champ: string | null
  message: string | null
}

/** Réponse en échec de l'API, lue au format ProblemDetail. */
export class ErreurApi extends Error {
  readonly statut: number
  readonly titre: string | null
  readonly detail: string | null
  readonly erreurs: ErreurChamp[]

  constructor(statut: number, titre: string | null, detail: string | null, erreurs: ErreurChamp[]) {
    super(`Réponse ${statut} de l'API`)
    this.name = 'ErreurApi'
    this.statut = statut
    this.titre = titre
    this.detail = detail
    this.erreurs = erreurs
  }
}

export interface OptionsAppel {
  signal?: AbortSignal
  /** Un 401 n'est pas signalé comme une session expirée : l'appelant le traite lui-même. */
  ignorerSessionExpiree?: boolean
}

const abonnesSessionExpiree = new Set<() => void>()

/** Appelle `rappel` à chaque session expirée. Renvoie la fonction de désabonnement. */
export function ecouterSessionExpiree(rappel: () => void): () => void {
  abonnesSessionExpiree.add(rappel)
  return () => {
    abonnesSessionExpiree.delete(rappel)
  }
}

export function get<T>(chemin: string, options: OptionsAppel = {}): Promise<T> {
  return appeler<T>(chemin, { method: 'GET' }, options)
}

export function post<T = void>(
  chemin: string,
  corps?: unknown,
  options: OptionsAppel = {},
): Promise<T> {
  return ecrire<T>('POST', chemin, corps, options)
}

export function put<T = void>(
  chemin: string,
  corps: unknown,
  options: OptionsAppel = {},
): Promise<T> {
  return ecrire<T>('PUT', chemin, corps, options)
}

/** Envoie un DELETE : `delete` est un mot réservé. */
export function supprimer(chemin: string, options: OptionsAppel = {}): Promise<void> {
  return ecrire('DELETE', chemin, undefined, options)
}

function ecrire<T>(
  methode: 'POST' | 'PUT' | 'DELETE',
  chemin: string,
  corps: unknown,
  options: OptionsAppel,
): Promise<T> {
  const entetes = new Headers()
  // Lu à chaque envoi : le backend peut avoir renouvelé le jeton
  const jetonCsrf = lireCookie('XSRF-TOKEN')
  if (jetonCsrf !== null) entetes.set('X-XSRF-TOKEN', jetonCsrf)
  if (corps !== undefined) entetes.set('Content-Type', 'application/json')

  return appeler<T>(
    chemin,
    { method: methode, headers: entetes, body: corps === undefined ? undefined : JSON.stringify(corps) },
    options,
  )
}

async function appeler<T>(chemin: string, requete: RequestInit, options: OptionsAppel): Promise<T> {
  const reponse = await fetch(chemin, { ...requete, signal: options.signal })

  if (!reponse.ok) {
    if (reponse.status === 401 && !options.ignorerSessionExpiree) {
      abonnesSessionExpiree.forEach((rappel) => rappel())
    }
    throw await lireErreur(reponse)
  }
  return (reponse.status === 204 ? undefined : await reponse.json()) as T
}

async function lireErreur(reponse: Response): Promise<ErreurApi> {
  // Corps vide ou non JSON : réponse du proxy quand le backend est arrêté
  const corps: unknown = await reponse.json().catch(() => null)
  const probleme = estObjet(corps) ? corps : {}
  return new ErreurApi(
    reponse.status,
    lireTexte(probleme.title),
    lireTexte(probleme.detail),
    Array.isArray(probleme.erreurs)
      ? probleme.erreurs.filter(estObjet).map((erreur) => ({
          champ: lireTexte(erreur.champ),
          message: lireTexte(erreur.message),
        }))
      : [],
  )
}

function estObjet(valeur: unknown): valeur is Record<string, unknown> {
  return typeof valeur === 'object' && valeur !== null
}

function lireTexte(valeur: unknown): string | null {
  return typeof valeur === 'string' ? valeur : null
}

function lireCookie(nom: string): string | null {
  const prefixe = `${nom}=`
  const cookie = document.cookie.split('; ').find((element) => element.startsWith(prefixe))
  return cookie === undefined ? null : decodeURIComponent(cookie.slice(prefixe.length))
}
