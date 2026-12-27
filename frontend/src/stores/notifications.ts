import {
  compterNonLues,
  listerNotifications,
  marquerLue as apiMarquerLue,
  toutMarquerLu as apiToutMarquerLu,
} from '@/api/notification'
import type { NotificationApp } from '@/types'
import { defineStore } from 'pinia'
import { ref } from 'vue'

/** Toutes les 60 s, on regarde s'il y a de nouvelles notifications. */
const INTERVALLE_MS = 60_000

export const useNotificationsStore = defineStore('notifications', () => {
  const nombreNonLues = ref(0)
  const liste = ref<NotificationApp[]>([])
  const etat = ref<'inactif' | 'chargement' | 'pret' | 'erreur'>('inactif')

  let minuteur: ReturnType<typeof setInterval> | null = null

  async function rafraichirCompteur() {
    try {
      nombreNonLues.value = await compterNonLues()
    } catch {
      // Compteur non critique : on garde la dernière valeur connue.
    }
  }

  /** Charge les 10 dernières notifications (à l'ouverture du panneau). */
  async function chargerListe() {
    etat.value = 'chargement'
    try {
      const page = await listerNotifications(10)
      liste.value = page.content
      etat.value = 'pret'
      await rafraichirCompteur()
    } catch {
      etat.value = 'erreur'
    }
  }

  async function marquerLue(notification: NotificationApp) {
    if (notification.lue) return
    // Mise à jour immédiate de l'écran, annulée si le serveur refuse.
    notification.lue = true
    nombreNonLues.value = Math.max(0, nombreNonLues.value - 1)
    try {
      await apiMarquerLue(notification.id)
    } catch {
      notification.lue = false
      nombreNonLues.value += 1
    }
  }

  async function toutMarquerLu() {
    const avant = liste.value.map((n) => n.lue)
    const nombreAvant = nombreNonLues.value
    liste.value.forEach((n) => (n.lue = true))
    nombreNonLues.value = 0
    try {
      await apiToutMarquerLu()
    } catch {
      liste.value.forEach((n, i) => (n.lue = avant[i] ?? n.lue))
      nombreNonLues.value = nombreAvant
    }
  }

  function quandOngletRevient() {
    if (document.visibilityState === 'visible') void rafraichirCompteur()
  }

  /** Démarre le suivi du compteur (appelé par la cloche quand elle apparaît). */
  function demarrer() {
    if (minuteur) return
    void rafraichirCompteur()
    minuteur = setInterval(() => {
      // Inutile d'interroger l'API quand l'onglet est caché.
      if (document.visibilityState === 'visible') void rafraichirCompteur()
    }, INTERVALLE_MS)
    document.addEventListener('visibilitychange', quandOngletRevient)
  }

  /** Arrête le suivi (déconnexion ou changement d'espace). */
  function arreter() {
    if (minuteur) clearInterval(minuteur)
    minuteur = null
    document.removeEventListener('visibilitychange', quandOngletRevient)
  }

  function reinitialiser() {
    arreter()
    nombreNonLues.value = 0
    liste.value = []
    etat.value = 'inactif'
  }

  return { nombreNonLues, liste, etat, chargerListe, marquerLue, toutMarquerLu, demarrer, arreter, reinitialiser }
})
