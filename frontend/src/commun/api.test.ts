import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { ecouterSessionExpiree, ErreurApi, get, post, put, supprimer } from './api'

const fetchSimule = vi.fn<typeof fetch>()

beforeEach(() => {
  fetchSimule.mockReset()
  vi.stubGlobal('fetch', fetchSimule)
})

afterEach(() => {
  vi.unstubAllGlobals()
  document.cookie = 'XSRF-TOKEN=; max-age=0'
})

function lireEntetes(appel: number) {
  return new Headers(fetchSimule.mock.calls[appel][1]?.headers)
}

async function recupererErreur(appel: Promise<unknown>): Promise<ErreurApi> {
  const erreur: unknown = await appel.then(
    () => null,
    (raison: unknown) => raison,
  )
  if (!(erreur instanceof ErreurApi)) throw new Error('ErreurApi attendue')
  return erreur
}

describe('Jeton CSRF', () => {
  it.each([
    ['POST', () => post('/api/test', { a: 1 }), '{"a":1}', 'application/json'],
    ['PUT', () => put('/api/test', { a: 1 }), '{"a":1}', 'application/json'],
    ['DELETE', () => supprimer('/api/test'), undefined, null],
  ])('ecriture_%s_avec_entete', async (methode, ecrire, corps, type) => {
    document.cookie = 'XSRF-TOKEN=jeton-1'
    fetchSimule.mockResolvedValue(new Response(null, { status: 204 }))
    expect(await ecrire()).toBeUndefined()
    expect(lireEntetes(0).get('X-XSRF-TOKEN')).toBe('jeton-1')
    expect(lireEntetes(0).get('Content-Type')).toBe(type)
    expect(fetchSimule.mock.calls[0][1]).toMatchObject({ method: methode, body: corps })
  })

  it('cookie_relu_avant_chaque_ecriture', async () => {
    fetchSimule.mockImplementation(async () => new Response(null, { status: 204 }))
    document.cookie = 'XSRF-TOKEN=jeton-1'
    await post('/api/test')
    document.cookie = 'XSRF-TOKEN=jeton-2'
    await post('/api/test')
    expect(lireEntetes(1).get('X-XSRF-TOKEN')).toBe('jeton-2')
  })

  it('lecture_sans_entete', async () => {
    document.cookie = 'XSRF-TOKEN=jeton-1'
    fetchSimule.mockResolvedValue(Response.json({}))
    await get('/api/test')
    expect(lireEntetes(0).has('X-XSRF-TOKEN')).toBe(false)
  })
})

describe('Réponse', () => {
  it('corps_json', async () => {
    fetchSimule.mockResolvedValue(Response.json({ email: 'alice@exemple.fr' }))
    expect(await get('/api/test')).toEqual({ email: 'alice@exemple.fr' })
  })

  it('corps_json_apres_put', async () => {
    fetchSimule.mockResolvedValue(Response.json({ id: 1 }))
    expect(await put('/api/test', {})).toEqual({ id: 1 })
  })

  it('statut_204_sans_corps', async () => {
    fetchSimule.mockResolvedValue(new Response(null, { status: 204 }))
    expect(await post('/api/test')).toBeUndefined()
  })

  it('probleme_detaille', async () => {
    const erreurs = [{ champ: 'email', message: "l'email est obligatoire" }]
    fetchSimule.mockResolvedValue(
      Response.json({ title: 'Titre', detail: 'Détail', erreurs }, { status: 400 }),
    )
    expect(await recupererErreur(post('/api/test'))).toMatchObject({
      statut: 400,
      titre: 'Titre',
      detail: 'Détail',
      erreurs,
    })
  })

  it('echec_sans_json', async () => {
    fetchSimule.mockResolvedValue(new Response('Bad Gateway', { status: 502 }))
    expect(await recupererErreur(get('/api/test'))).toMatchObject({
      statut: 502,
      titre: null,
      detail: null,
      erreurs: [],
    })
  })

  it('reseau_coupe', async () => {
    fetchSimule.mockRejectedValue(new TypeError('Failed to fetch'))
    await expect(get('/api/test')).rejects.toThrow(TypeError)
  })
})

describe('Session expirée', () => {
  it.each([
    ['statut_401', 401, {}, 1],
    ['statut_401_ignore', 401, { ignorerSessionExpiree: true }, 0],
    ['statut_403', 403, {}, 0],
  ])('%s', async (_cas, statut, options, appels) => {
    const rappel = vi.fn()
    const arreter = ecouterSessionExpiree(rappel)
    fetchSimule.mockResolvedValue(new Response(null, { status: statut }))
    await recupererErreur(get('/api/test', options))
    arreter()
    expect(rappel).toHaveBeenCalledTimes(appels)
  })

  it('abonne_retire', async () => {
    const rappel = vi.fn()
    ecouterSessionExpiree(rappel)()
    fetchSimule.mockResolvedValue(new Response(null, { status: 401 }))
    await recupererErreur(get('/api/test'))
    expect(rappel).not.toHaveBeenCalled()
  })
})
