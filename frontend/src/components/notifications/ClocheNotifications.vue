<script setup lang="ts">
import { useNotificationsStore } from '@/stores/notifications'
import type { NotificationApp, TypeNotification } from '@/types'
import { ilYa } from '@/utils/dates'
import Popover from 'primevue/popover'
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'

const store = useNotificationsStore()
const router = useRouter()
const panneau = ref<InstanceType<typeof Popover> | null>(null)
const ouvert = ref(false)
const bouton = ref<HTMLButtonElement | null>(null)

const APPARENCE: Record<TypeNotification, { icone: string; ton: string }> = {
  CANDIDATURE_RECUE: { icone: 'pi pi-inbox', ton: 'petrole' },
  CANDIDATURE_ACCEPTEE: { icone: 'pi pi-check-circle', ton: 'vert' },
  CANDIDATURE_REFUSEE: { icone: 'pi pi-times-circle', ton: 'brique' },
  ENTRETIEN_PLANIFIE: { icone: 'pi pi-calendar', ton: 'or' },
  ENTRETIEN_MODIFIE: { icone: 'pi pi-calendar', ton: 'or' },
  TEST_A_PASSER: { icone: 'pi pi-list-check', ton: 'petrole' },
}

onMounted(store.demarrer)
onUnmounted(() => {
  store.arreter()
  document.removeEventListener('keydown', surTouche)
})

// Le lien envoyé par le back est une URL complète du front : on garde le chemin.
function cheminInterne(lien: string | null): string | null {
  if (!lien) return null
  try {
    const url = new URL(lien, window.location.origin)
    return url.pathname + url.search + url.hash
  } catch {
    return null
  }
}

async function ouvrir(notification: NotificationApp) {
  await store.marquerLue(notification)
  const chemin = cheminInterne(notification.lien)
  if (chemin) {
    panneau.value?.hide()
    await router.push(chemin)
  }
}

function surTouche(evenement: KeyboardEvent) {
  if (evenement.key === 'Escape') fermerAuClavier()
}

function quandOuvert() {
  ouvert.value = true
  void store.chargerListe()
  document.addEventListener('keydown', surTouche)
}

function quandFerme() {
  ouvert.value = false
  document.removeEventListener('keydown', surTouche)
}

// « Tout marquer comme lu » disparaît une fois cliqué : on garde le focus dans le panneau.
const section = ref<HTMLElement | null>(null)
async function toutLire() {
  section.value?.focus()
  await store.toutMarquerLu()
}

// Échap ferme le panneau et rend le focus à la cloche (navigation au clavier).
function fermerAuClavier() {
  panneau.value?.hide()
  bouton.value?.focus()
}

function basculer(evenement: Event) {
  panneau.value?.toggle(evenement)
}

// Tout ce qui s'affiche est préparé ici : aucun calcul dans le template.
const badge = computed(() => (store.nombreNonLues > 99 ? '99+' : String(store.nombreNonLues)))
const aDesNonLues = computed(() => store.nombreNonLues > 0)
const libelleBouton = computed(() =>
  aDesNonLues.value
    ? `Notifications, ${store.nombreNonLues} non lue${store.nombreNonLues > 1 ? 's' : ''}`
    : 'Notifications, aucune non lue',
)
const chargement = computed(() => store.etat === 'chargement' && store.liste.length === 0)
const erreur = computed(() => store.etat === 'erreur')
const vide = computed(() => store.etat === 'pret' && store.liste.length === 0)
const elements = computed(() =>
  store.liste.map((n) => ({
    id: n.id,
    titre: n.titre,
    message: n.message,
    quand: ilYa(n.createdAt),
    nonLue: !n.lue,
    etiquetteEtat: n.lue ? '' : 'Non lue. ',
    ...APPARENCE[n.type],
    ouvrir: () => ouvrir(n),
  })),
)
</script>

<template>
  <div class="cloche">
    <button
      ref="bouton"
      type="button"
      class="bouton"
      :aria-label="libelleBouton"
      aria-haspopup="dialog"
      :aria-expanded="ouvert"
      @click="basculer"
    >
      <i class="pi pi-bell" aria-hidden="true" />
      <span v-if="aDesNonLues" class="badge" aria-hidden="true">{{ badge }}</span>
    </button>

    <Popover ref="panneau" @show="quandOuvert" @hide="quandFerme">
      <section ref="section" class="panneau" role="dialog" aria-labelledby="titre-notifications" tabindex="-1">
        <header>
          <h2 id="titre-notifications">Notifications</h2>
          <button v-if="aDesNonLues" type="button" class="tout-lire" @click="toutLire">
            Tout marquer comme lu
          </button>
        </header>

        <div v-if="chargement" class="squelette" role="status" aria-label="Chargement des notifications">
          <span v-for="n in 3" :key="n" />
        </div>

        <p v-else-if="erreur" class="etat" role="alert">
          Les notifications n’ont pas pu être chargées.
          <button type="button" class="tout-lire" @click="store.chargerListe">Réessayer</button>
        </p>

        <p v-else-if="vide" class="etat">Aucune notification pour le moment.</p>

        <ul v-else aria-live="polite">
          <li v-for="n in elements" :key="n.id">
            <button type="button" class="element" :class="{ 'non-lue': n.nonLue }" @click="n.ouvrir">
              <span class="icone" :class="n.ton"><i :class="n.icone" aria-hidden="true" /></span>
              <span class="texte">
                <span class="visuellement-cache">{{ n.etiquetteEtat }}</span>
                <strong>{{ n.titre }}</strong>
                <span>{{ n.message }}</span>
                <small>{{ n.quand }}</small>
              </span>
              <span v-if="n.nonLue" class="point" aria-hidden="true" />
            </button>
          </li>
        </ul>
      </section>
    </Popover>
  </div>
</template>

<style scoped>
.cloche {
  position: relative;
  display: inline-flex;
}
.bouton {
  position: relative;
  width: 44px;
  height: 44px;
  border-radius: 10px;
  border: 1px solid transparent;
  background: transparent;
  color: var(--petrole);
  font-size: 19px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}
.bouton:hover {
  background: #eef7f6;
}
.bouton:focus-visible,
.element:focus-visible,
.tout-lire:focus-visible {
  outline: 3px solid var(--petrole);
  outline-offset: 2px;
}
.badge {
  position: absolute;
  top: 3px;
  right: 2px;
  min-width: 19px;
  height: 19px;
  padding: 0 5px;
  border-radius: 10px;
  background: var(--brique);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  line-height: 19px;
  text-align: center;
}
.panneau {
  outline: none;
  width: min(380px, calc(100vw - 32px));
  color: #10262b;
}
.panneau header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid #d3dedc;
}
h2 {
  margin: 0;
  font-size: 17px;
}
.tout-lire {
  border: 0;
  background: none;
  padding: 0 4px;
  min-height: 36px;
  color: var(--petrole);
  font-family: inherit;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  text-decoration: underline;
}
ul {
  list-style: none;
  margin: 0;
  padding: 0;
  max-height: min(420px, 60vh);
  overflow-y: auto;
}
.element {
  width: 100%;
  display: flex;
  gap: 12px;
  align-items: flex-start;
  text-align: left;
  border: 0;
  border-bottom: 1px solid #e6ecea;
  background: transparent;
  padding: 12px 4px;
  cursor: pointer;
  color: inherit;
  font: inherit;
}
.element:hover {
  background: #f2f6f5;
}
.non-lue {
  background: #f4faf9;
}
.icone {
  flex: none;
  width: 36px;
  height: 36px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
}
.petrole {
  background: #dcedec;
  color: #0a4a50;
}
.vert {
  background: #ddf0e3;
  color: #1e6b42;
}
.brique {
  background: #f9e3dd;
  color: #8e2e1b;
}
.or {
  background: #fdf0cf;
  color: #744e00;
}
.texte {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-size: 14px;
  line-height: 1.4;
}
.texte strong {
  font-size: 15px;
}
.texte span {
  color: #4a6166;
}
.texte small {
  color: #4a6166;
  font-size: 13px;
}
.point {
  flex: none;
  width: 9px;
  height: 9px;
  margin-top: 6px;
  border-radius: 50%;
  background: var(--petrole);
}
.etat {
  margin: 16px 4px;
  color: #4a6166;
}
.squelette {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 12px 4px;
}
.squelette span {
  height: 48px;
  border-radius: 8px;
  background: #eef2f1;
}
.visuellement-cache {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  clip: rect(0 0 0 0);
  white-space: nowrap;
}
</style>
