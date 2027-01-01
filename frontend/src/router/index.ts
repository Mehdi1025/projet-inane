import { useAuthStore } from '@/stores/auth'
import type { Role } from '@/types'
import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

declare module 'vue-router' {
  interface RouteMeta {
    public?: boolean
    roles?: Role[]
    /** La page gère elle-même l'en-tête (page d'accueil). */
    pleinePage?: boolean
    /** Écran de compte : pas de pied de page. */
    sansPied?: boolean
  }
}

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    component: () => import('@/layouts/PublicLayout.vue'),
    children: [
      {
        path: '',
        name: 'accueil',
        component: () => import('@/views/public/AccueilView.vue'),
        meta: { public: true, pleinePage: true },
      },
      {
        path: 'offres',
        name: 'offres',
        component: () => import('@/views/public/OffresView.vue'),
        meta: { public: true },
      },
      {
        path: 'offres/:id',
        name: 'offre-detail',
        component: () => import('@/views/public/OffreDetailView.vue'),
        props: true,
        meta: { public: true },
      },
      {
        path: 'connexion',
        name: 'connexion',
        component: () => import('@/views/public/ConnexionView.vue'),
        meta: { public: true, pleinePage: true, sansPied: true },
      },
      {
        path: 'mot-de-passe-oublie',
        name: 'mot-de-passe-oublie',
        component: () => import('@/views/public/MotDePasseOublieView.vue'),
        meta: { public: true, pleinePage: true, sansPied: true },
      },
      {
        // Chemin fixé par le lien envoyé par le back (AuthService.motDePasseOublie).
        path: 'reinitialiser-mot-de-passe',
        name: 'reinitialiser-mot-de-passe',
        component: () => import('@/views/public/ReinitialiserMotDePasseView.vue'),
        meta: { public: true, pleinePage: true, sansPied: true },
      },
      {
        path: 'inscription',
        name: 'inscription',
        component: () => import('@/views/public/InscriptionView.vue'),
        meta: { public: true, pleinePage: true, sansPied: true },
      },
      {
        path: 'faq',
        name: 'faq',
        component: () => import('@/views/public/FaqView.vue'),
        meta: { public: true },
      },
      {
        path: 'rgpd',
        name: 'rgpd',
        component: () => import('@/views/public/RgpdView.vue'),
        meta: { public: true },
      },
      {
        path: 'mentions-legales',
        name: 'mentions-legales',
        component: () => import('@/views/public/MentionsLegalesView.vue'),
        meta: { public: true },
      },
    ],
  },
  {
    path: '/candidat',
    component: () => import('@/layouts/CandidatLayout.vue'),
    meta: { roles: ['CANDIDAT'] },
    children: [
      {
        path: 'mes-candidatures',
        name: 'mes-candidatures',
        component: () => import('@/views/candidat/MesCandidaturesView.vue'),
      },
      {
        path: 'mes-candidatures/:id',
        name: 'detail-candidature',
        component: () => import('@/views/candidat/DetailCandidatureView.vue'),
        props: true,
      },
      {
        path: 'onboarding',
        name: 'onboarding-candidat',
        component: () => import('@/views/candidat/OnboardingView.vue'),
      },
      {
        path: 'conseils',
        name: 'conseils-ia',
        component: () => import('@/views/candidat/ConseilsIaView.vue'),
      },
      {
        path: 'tests',
        name: 'mes-tests',
        component: () => import('@/views/candidat/MesTestsView.vue'),
      },
      {
        path: 'tests/:id',
        name: 'passer-test',
        component: () => import('@/views/candidat/PasserTestView.vue'),
        props: true,
      },
    ],
  },
  {
    path: '/recruteur',
    component: () => import('@/layouts/RecruteurLayout.vue'),
    meta: { roles: ['RECRUTEUR'] },
    children: [
      {
        path: 'offres',
        name: 'mes-offres',
        component: () => import('@/views/recruteur/MesOffresView.vue'),
      },
      {
        path: 'candidatures',
        name: 'candidatures-recruteur',
        component: () => import('@/views/recruteur/CandidaturesView.vue'),
      },
      {
        path: 'entretiens',
        name: 'entretiens',
        component: () => import('@/views/recruteur/EntretiensView.vue'),
      },
      {
        path: 'tests',
        name: 'tests',
        component: () => import('@/views/recruteur/TestsView.vue'),
      },
      {
        path: 'passages/:id/correction',
        name: 'corriger-passage',
        component: () => import('@/views/recruteur/CorrectionTestView.vue'),
        props: true,
      },
      {
        path: 'onboardings',
        name: 'onboardings-mentor',
        component: () => import('@/views/rh/OnboardingsView.vue'),
      },
      {
        path: 'onboardings/:id',
        name: 'onboarding-dossier-mentor',
        component: () => import('@/views/onboarding/DossierOnboardingView.vue'),
        props: true,
      },
    ],
  },
  {
    path: '/rh',
    component: () => import('@/layouts/RhLayout.vue'),
    meta: { roles: ['RH'] },
    children: [
      {
        path: 'offres',
        name: 'offres-rh',
        component: () => import('@/views/recruteur/MesOffresView.vue'),
      },
      {
        path: 'tableau-de-bord',
        name: 'tableau-de-bord',
        component: () => import('@/views/rh/TableauDeBordView.vue'),
      },
      {
        path: 'utilisateurs',
        name: 'utilisateurs',
        component: () => import('@/views/rh/UtilisateursView.vue'),
      },
      {
        path: 'onboardings',
        name: 'onboardings-rh',
        component: () => import('@/views/rh/OnboardingsView.vue'),
      },
      {
        path: 'passages/:id/correction',
        name: 'corriger-passage-rh',
        component: () => import('@/views/recruteur/CorrectionTestView.vue'),
        props: true,
      },
      {
        path: 'onboardings/:id',
        name: 'onboarding-dossier-rh',
        component: () => import('@/views/onboarding/DossierOnboardingView.vue'),
        props: true,
      },
    ],
  },
  {
    path: '/:chemin(.*)*',
    component: () => import('@/layouts/PublicLayout.vue'),
    meta: { public: true },
    children: [
      {
        path: '',
        name: 'introuvable',
        component: () => import('@/views/public/PageIntrouvableView.vue'),
        meta: { public: true },
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  // Les liens #parcours, #offres… défilent jusqu'à la section.
  scrollBehavior(to, _from, saved) {
    if (saved) return saved
    if (to.hash) return { el: to.hash, top: 16, behavior: 'smooth' }
    return { top: 0 }
  },
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.meta.public) {
    return true
  }

  if (!auth.estConnecte) {
    return { name: 'connexion', query: { redirect: to.fullPath } }
  }

  const rolesRequis = to.matched.flatMap((record) => record.meta.roles ?? [])
  if (rolesRequis.length > 0 && auth.utilisateur && !rolesRequis.includes(auth.utilisateur.role)) {
    return { name: 'accueil' }
  }

  return true
})

export default router