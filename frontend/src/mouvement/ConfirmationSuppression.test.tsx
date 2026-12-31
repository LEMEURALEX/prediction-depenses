import { act, fireEvent, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  afficherApplication,
  differer,
  echec,
  reseauCoupe,
  sansReponse,
  simulerApi,
  utilisateur,
  vide,
} from '../test/application'
import { COURSES, LOYER, saisir } from '../test/mouvement'

const MOI = 'GET /api/utilisateurs/moi'
const LECTURE = 'GET /api/mouvements/1'
const SUPPRESSION = 'DELETE /api/mouvements/1'
const PRECISION =
  "Il disparaîtra aussi des mois passés. Pour l'arrêter, indiquez plutôt une date de fin"

const courses = () => Response.json(COURSES)

afterEach(() => vi.unstubAllGlobals())

async function demanderSuppression(id = 1) {
  afficherApplication(`/mouvements/${id}/modifier?mois=2026-05`)
  fireEvent.click(await screen.findByRole('button', { name: 'Supprimer' }))
  return screen.getByRole('button', { name: 'Confirmer la suppression' })
}

describe('Confirmation', () => {
  it('ponctuel_puis_annulation', async () => {
    const compterAppels = simulerApi({ [MOI]: [utilisateur], [LECTURE]: [courses] })
    await demanderSuppression()
    expect(screen.getByRole('group', { name: 'Supprimer ce mouvement ?' })).toBeInTheDocument()
    expect(screen.queryByText(PRECISION)).not.toBeInTheDocument()
    const annuler = screen.getByRole('button', { name: 'Ne pas supprimer' })
    expect(annuler).toHaveFocus()
    fireEvent.click(annuler)
    expect(screen.queryByRole('group')).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Supprimer' })).toHaveFocus()
    expect(compterAppels(SUPPRESSION)).toBe(0)
  })

  it('fixe', async () => {
    simulerApi({
      [MOI]: [utilisateur],
      'GET /api/mouvements/2': [() => Response.json(LOYER)],
    })
    await demanderSuppression(2)
    expect(screen.getByRole('group')).toHaveAccessibleDescription(PRECISION)
  })

  it('aucun_focus_a_l_ouverture_de_la_page', async () => {
    simulerApi({ [MOI]: [utilisateur], [LECTURE]: [courses] })
    afficherApplication('/mouvements/1/modifier')
    expect(await screen.findByRole('button', { name: 'Supprimer' })).not.toHaveFocus()
  })
})

describe('Suppression', () => {
  it('double_clic_puis_retour_au_mois_d_origine', async () => {
    const reponse = differer(vide)
    const compterAppels = simulerApi({
      [MOI]: [utilisateur],
      [LECTURE]: [courses],
      [SUPPRESSION]: [reponse.reponse],
    })
    const bouton = await demanderSuppression()
    fireEvent.click(bouton)
    fireEvent.click(bouton)
    await act(async () => reponse.repondre())
    fireEvent.click(bouton)
    expect(await screen.findByRole('heading', { name: 'mai 2026' })).toBeInTheDocument()
    expect(compterAppels(SUPPRESSION)).toBe(1)
  })

  it('enregistrement_bloque_pendant_la_suppression', async () => {
    simulerApi({ [MOI]: [utilisateur], [LECTURE]: [courses], [SUPPRESSION]: [sansReponse] })
    fireEvent.click(await demanderSuppression())
    expect(screen.getByRole('button', { name: 'Enregistrer' })).toBeDisabled()
  })

  it('statut_404', async () => {
    simulerApi({ [MOI]: [utilisateur], [LECTURE]: [courses], [SUPPRESSION]: [echec(404)] })
    fireEvent.click(await demanderSuppression())
    expect(await screen.findByRole('alert')).toHaveTextContent("Ce mouvement n'existe plus")
    expect(screen.getByRole('link', { name: 'Retour à la liste' })).toHaveAttribute(
      'href',
      '/mouvements?mois=2026-05',
    )
  })

  it.each([
    ['statut_500', echec(500)],
    ['reseau_coupe', reseauCoupe],
  ])('%s', async (_cas, panne) => {
    simulerApi({ [MOI]: [utilisateur], [LECTURE]: [courses], [SUPPRESSION]: [panne] })
    const bouton = await demanderSuppression()
    saisir('Libellé', 'Marché')
    fireEvent.click(bouton)
    expect(await screen.findByRole('alert')).toHaveTextContent('Une erreur est survenue')
    expect(screen.getByLabelText('Libellé')).toHaveValue('Marché')
    expect(bouton).toBeEnabled()
  })

  it('statut_401', async () => {
    simulerApi({ [MOI]: [utilisateur], [LECTURE]: [courses], [SUPPRESSION]: [echec(401)] })
    fireEvent.click(await demanderSuppression())
    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
    expect(screen.getByRole('alert')).toHaveTextContent('Votre session a expiré')
  })
})
