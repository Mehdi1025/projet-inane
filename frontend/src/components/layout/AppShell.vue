<script setup lang="ts">
import ClocheNotifications from '@/components/notifications/ClocheNotifications.vue'
import { useAuthStore } from '@/stores/auth'
import { useNotificationsStore } from '@/stores/notifications'
import Drawer from 'primevue/drawer'
import { computed, nextTick, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import AppFooter from './AppFooter.vue'
import AppLogo from './AppLogo.vue'

// Coquille des espaces connectés (maquette Passerelle).
// - variante « laterale » (recruteur, RH) : barre latérale pétrole nuit, élément actif en or ;
// - variante « haut » (candidat) : en-tête blanc avec onglets, pied de page sombre.
// Sous 960 px, la navigation passe dans un tiroir ouvert par le bouton « Menu ».

export interface EntreeNavigation {
  route: string
  libelle: string
  icone: string
  /** Autres routes qui rendent cette entrée active (pages de détail). */
  aussi?: string[]
}

const props = defineProps<{
  variante: 'laterale' | 'haut'
  espace: string
  navigation: EntreeNavigation[]
}>()

const auth = useAuthStore()
const notifications = useNotificationsStore()
const router = useRouter()
const route = useRoute()

const menuOuvert = ref(false)
// Après un changement de page : on ferme le tiroir et on place le focus au début du contenu,
// pour que le clavier et les lecteurs d'écran repartent du bon endroit.
const contenu = ref<HTMLElement | null>(null)
watch(
  () => route.path,
  async () => {
    menuOuvert.value = false
    await nextTick()
    contenu.value?.focus({ preventScroll: true })
  },
)

function seDeconnecter() {
  notifications.reinitialiser()
  auth.deconnecter()
  void router.push({ name: 'connexion' })
}

const LIBELLES_ROLE = { RH: 'Ressources humaines', RECRUTEUR: 'Recruteur', CANDIDAT: 'Candidat' } as const
const profil = computed(() => {
  const u = auth.utilisateur
  const prenom = u?.prenom ?? ''
  const nom = u?.nom ?? ''
  return {
    nom: `${prenom} ${nom}`.trim() || 'Mon compte',
    initiales: `${prenom.charAt(0)}${nom.charAt(0)}`.toUpperCase() || '?',
    role: u ? LIBELLES_ROLE[u.role] : '',
  }
})

const entrees = computed(() =>
  props.navigation.map((e) => {
    const nomRoute = String(route.name ?? '')
    const actif = nomRoute === e.route || (e.aussi ?? []).includes(nomRoute)
    return { ...e, actif, classes: { actif }, courant: actif ? ('page' as const) : undefined }
  }),
)

const dateDuJour = new Intl.DateTimeFormat('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' }).format(new Date())
const dateAffichee = dateDuJour.charAt(0).toUpperCase() + dateDuJour.slice(1)
const laterale = computed(() => props.variante === 'laterale')
</script>

<template>
  <div class="coquille" :class="`coquille-${variante}`">
    <a class="evitement" href="#contenu-principal">Aller au contenu</a>

    <!-- Barre latérale (recruteur, RH), visible à partir de 960 px -->
    <aside v-if="laterale" class="laterale" :aria-label="`Navigation, ${espace}`">
      <RouterLink :to="{ name: navigation[0]?.route }" class="marque" aria-label="Passerelle, accueil de l’espace">
        <AppLogo />
      </RouterLink>
      <nav class="nav-laterale">
        <RouterLink
          v-for="e in entrees"
          :key="e.route"
          :to="{ name: e.route }"
          class="entree"
          :class="e.classes"
          :aria-current="e.courant"
        >
          <i :class="e.icone" aria-hidden="true" />
          {{ e.libelle }}
        </RouterLink>
      </nav>
      <div class="bas-laterale">
        <RouterLink :to="{ name: 'faq' }" class="entree"><i class="pi pi-question-circle" aria-hidden="true" /> Centre d’aide</RouterLink>
        <button type="button" class="entree" @click="seDeconnecter"><i class="pi pi-sign-out" aria-hidden="true" /> Déconnexion</button>
      </div>
    </aside>

    <div class="colonne">
      <header class="haut" :class="{ 'haut-candidat': !laterale }">
        <button type="button" class="menu" aria-label="Ouvrir le menu" :aria-expanded="menuOuvert" @click="menuOuvert = true">
          <i class="pi pi-bars" aria-hidden="true" />
        </button>

        <template v-if="laterale">
          <RouterLink :to="{ name: navigation[0]?.route }" class="marque-mobile" aria-label="Passerelle"><AppLogo /></RouterLink>
          <p class="date">{{ dateAffichee }}</p>
        </template>
        <template v-else>
          <RouterLink to="/" class="marque-candidat" aria-label="Passerelle, accueil"><AppLogo /></RouterLink>
          <nav class="onglets" :aria-label="`Navigation, ${espace}`">
            <RouterLink :to="{ name: 'offres' }" class="onglet">Offres</RouterLink>
            <RouterLink
              v-for="e in entrees"
              :key="e.route"
              :to="{ name: e.route }"
              class="onglet"
              :class="e.classes"
              :aria-current="e.courant"
            >
              {{ e.libelle }}
            </RouterLink>
          </nav>
        </template>

        <div class="droite">
          <ClocheNotifications />
          <div class="profil">
            <span class="avatar" aria-hidden="true">{{ profil.initiales }}</span>
            <span class="identite">
              <span class="nom">{{ profil.nom }}</span>
              <span class="role">{{ profil.role }}</span>
            </span>
          </div>
          <button v-if="!laterale" type="button" class="deconnexion" @click="seDeconnecter">
            <i class="pi pi-sign-out" aria-hidden="true" />
            <span>Déconnexion</span>
          </button>
        </div>
      </header>

      <main id="contenu-principal" ref="contenu" class="contenu-app" tabindex="-1">
        <RouterView />
      </main>

      <AppFooter v-if="!laterale" />
    </div>

    <!-- Tiroir de navigation (petits écrans) -->
    <Drawer v-model:visible="menuOuvert" :header="espace" class="tiroir" :pt="{ root: { class: 'tiroir-passerelle' } }">
      <nav class="nav-tiroir" :aria-label="`Navigation, ${espace}`">
        <RouterLink v-if="!laterale" :to="{ name: 'offres' }" class="entree-tiroir">
          <i class="pi pi-briefcase" aria-hidden="true" /> Offres
        </RouterLink>
        <RouterLink
          v-for="e in entrees"
          :key="e.route"
          :to="{ name: e.route }"
          class="entree-tiroir"
          :class="e.classes"
          :aria-current="e.courant"
        >
          <i :class="e.icone" aria-hidden="true" />
          {{ e.libelle }}
        </RouterLink>
        <hr />
        <RouterLink :to="{ name: 'faq' }" class="entree-tiroir"><i class="pi pi-question-circle" aria-hidden="true" /> Centre d’aide</RouterLink>
        <button type="button" class="entree-tiroir" @click="seDeconnecter"><i class="pi pi-sign-out" aria-hidden="true" /> Déconnexion</button>
      </nav>
    </Drawer>
  </div>
</template>

<style scoped>
.coquille {
  color-scheme: light;
  min-height: 100vh;
  background: var(--p-brume);
  color: var(--p-texte);
}
.coquille-laterale {
  display: grid;
  grid-template-columns: 264px minmax(0, 1fr);
  /* La colonne de gauche reste pétrole nuit même quand la page est plus haute que l’écran. */
  background: linear-gradient(to right, var(--p-nuit) 264px, var(--p-brume) 264px);
}
.colonne {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 100vh;
}

.evitement {
  position: absolute;
  left: 12px;
  top: -60px;
  z-index: 100;
  padding: 10px 16px;
  border-radius: var(--p-rayon);
  background: var(--p-or);
  color: var(--p-or-texte);
  font-weight: 600;
}
.evitement:focus {
  top: 12px;
}

/* ---- Barre latérale ---- */
.laterale {
  position: sticky;
  top: 0;
  height: 100vh;
  display: flex;
  flex-direction: column;
  gap: 24px;
  padding: 22px 16px 20px;
  background: var(--p-nuit);
  color: #d7e8e7;
  overflow-y: auto;
}
.marque {
  color: #fff;
  padding: 4px 12px 0;
}
.nav-laterale {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.entree {
  display: flex;
  align-items: center;
  gap: 14px;
  min-height: 48px;
  padding: 0 14px;
  border: 0;
  border-radius: var(--p-rayon);
  background: none;
  color: #d7e8e7;
  font: 500 16px var(--p-police);
  text-align: left;
  cursor: pointer;
  transition: background-color 0.15s;
}
.entree i {
  width: 20px;
  font-size: 18px;
  text-align: center;
}
.entree:hover {
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
}
.entree.actif {
  background: var(--p-or);
  color: var(--p-or-texte);
  font-weight: 600;
}
.entree:focus-visible {
  outline: 3px solid var(--p-or);
  outline-offset: 2px;
}
.bas-laterale {
  margin-top: auto;
  padding-top: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.14);
  display: flex;
  flex-direction: column;
  gap: 4px;
}

/* ---- Barre du haut ---- */
.haut {
  position: sticky;
  top: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  gap: 16px;
  min-height: 72px;
  padding: 0 clamp(16px, 3vw, 40px);
  background: var(--p-surface);
  border-bottom: 1px solid var(--p-trait);
}
.date {
  margin: 0;
  color: var(--p-texte-doux);
  font-weight: 500;
}
.droite {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 16px;
}
.profil {
  display: flex;
  align-items: center;
  gap: 10px;
}
.avatar {
  width: 42px;
  height: 42px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--p-teinte);
  color: var(--p-petrole);
  font: 650 15px var(--p-police-titre);
  flex-shrink: 0;
}
.identite {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}
.nom {
  font-weight: 600;
}
.role {
  font-size: 14px;
  color: var(--p-texte-doux);
}
.menu {
  display: none;
  width: 44px;
  height: 44px;
  border: 1px solid var(--p-trait);
  border-radius: var(--p-rayon);
  background: var(--p-surface);
  color: var(--p-petrole);
  font-size: 18px;
  cursor: pointer;
}
.marque-mobile {
  display: none;
  color: var(--p-petrole);
}

/* En-tête candidat */
.haut-candidat {
  padding-inline: clamp(16px, 5vw, 80px);
}
.marque-candidat {
  color: var(--p-petrole);
  margin-right: 16px;
}
.onglets {
  display: flex;
  gap: 4px;
}
.onglet {
  display: inline-flex;
  align-items: center;
  min-height: 44px;
  padding: 0 16px;
  border-radius: var(--p-rayon);
  color: var(--p-texte-doux);
  font-weight: 500;
}
.onglet:hover {
  color: var(--p-petrole);
  background: var(--p-brume);
}
.onglet.actif {
  background: var(--p-teinte);
  color: var(--p-petrole-fonce);
  font-weight: 600;
}
.deconnexion {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-height: 44px;
  padding: 0 12px;
  border: 0;
  border-radius: var(--p-rayon);
  background: none;
  color: var(--p-texte-doux);
  font: 500 15px var(--p-police);
  cursor: pointer;
}
.deconnexion:hover {
  background: var(--p-brume);
  color: var(--p-petrole);
}

/* ---- Contenu ---- */
.contenu-app {
  flex: 1;
  width: 100%;
  max-width: 1280px;
  margin: 0 auto;
  padding: clamp(20px, 3vw, 40px) clamp(16px, 3vw, 40px) 56px;
}
.contenu-app:focus {
  outline: none;
}
.coquille-haut .contenu-app {
  padding-inline: clamp(16px, 5vw, 80px);
}

/* ---- Tiroir ---- */
.nav-tiroir {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.nav-tiroir hr {
  width: 100%;
  border: 0;
  border-top: 1px solid var(--p-trait);
  margin: 12px 0;
}
.entree-tiroir {
  display: flex;
  align-items: center;
  gap: 14px;
  min-height: 48px;
  padding: 0 14px;
  border: 0;
  border-radius: var(--p-rayon);
  background: none;
  color: var(--p-texte);
  font: 500 16px var(--p-police);
  text-align: left;
  cursor: pointer;
}
.entree-tiroir i {
  width: 20px;
  color: var(--p-petrole);
}
.entree-tiroir.actif {
  background: var(--p-or);
  color: var(--p-or-texte);
  font-weight: 600;
}
.entree-tiroir.actif i {
  color: inherit;
}

/* ---- Responsive ---- */
@media (max-width: 1100px) {
  .identite {
    display: none;
  }
  .deconnexion span {
    display: none;
  }
}
@media (max-width: 960px) {
  .coquille-laterale {
    grid-template-columns: minmax(0, 1fr);
    background: var(--p-brume);
  }
  .laterale,
  .onglets,
  .date,
  .deconnexion {
    display: none;
  }
  .menu {
    display: inline-grid;
    place-items: center;
  }
  .marque-mobile {
    display: inline-flex;
  }
  .haut {
    min-height: 64px;
    gap: 12px;
  }
}
</style>
