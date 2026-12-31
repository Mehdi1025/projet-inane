<script setup lang="ts">
import { deposerDocumentOnboarding, mesDossiersOnboarding } from '@/api/onboarding'
import type { DossierOnboarding, DocumentOnboarding } from '@/types'
import PastilleStatut from '@/components/ui/PastilleStatut.vue'
import Message from 'primevue/message'
import { RouterLink } from 'vue-router'
import { computed, onMounted, ref } from 'vue'

const dossiers = ref<DossierOnboarding[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')
const message = ref<string | null>(null)
const erreur = ref<string | null>(null)
const uploadId = ref<string | null>(null)

const dossier = computed(() => dossiers.value[0] ?? null)

const dateLongue = new Intl.DateTimeFormat('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' })
const vue = computed(() => {
  const d = dossier.value
  if (!d) return null
  const faites = d.etapes.filter((e) => e.terminee).length
  const prochaine = [...d.etapes].sort((a, b) => a.ordre - b.ordre).find((e) => !e.terminee)
  return {
    largeur: `${d.progression}%`,
    resume: `${faites} étape${faites > 1 ? 's' : ''} sur ${d.etapes.length} · ${d.documentsValides} document${d.documentsValides > 1 ? 's' : ''} validé${d.documentsValides > 1 ? 's' : ''} sur ${d.documentsTotal}`,
    arrivee: d.dateArrivee ? dateLongue.format(new Date(`${d.dateArrivee}T12:00:00`)) : 'À confirmer par la RH',
    mentor: d.mentorNom ?? 'Bientôt désigné',
    etapes: [...d.etapes]
      .sort((a, b) => a.ordre - b.ordre)
      .map((e) => ({ ...e, prochaine: e.id === prochaine?.id, etat: e.terminee ? 'Terminée' : e.id === prochaine?.id ? 'Prochaine étape' : 'À venir' })),
    aFournir: d.documents.filter((doc) => doc.statut === 'ATTENDU' || doc.statut === 'REFUSE').length,
  }
})
const TON_DOC: Record<DocumentOnboarding['statut'], 'neutre' | 'encours' | 'valide' | 'refus'> = {
  ATTENDU: 'neutre',
  DEPOSE: 'encours',
  VALIDE: 'valide',
  REFUSE: 'refus',
}

onMounted(async () => {
  try {
    dossiers.value = await mesDossiersOnboarding()
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
})

const libelleDoc: Record<DocumentOnboarding['statut'], string> = {
  ATTENDU: 'À fournir',
  DEPOSE: 'Déposé',
  VALIDE: 'Validé',
  REFUSE: 'Refusé',
}

async function deposer(doc: DocumentOnboarding, event: Event) {
  const input = event.target as HTMLInputElement
  const fichier = input.files?.[0]
  if (!fichier) return
  uploadId.value = doc.id
  erreur.value = null
  message.value = null
  try {
    await deposerDocumentOnboarding(doc.id, fichier)
    dossiers.value = await mesDossiersOnboarding()
    message.value = 'Document envoyé.'
  } catch {
    erreur.value = 'Envoi refusé (PDF, 5 Mo max.).'
  } finally {
    uploadId.value = null
    input.value = ''
  }
}
</script>

<template>
  <section class="page">
    <div class="tete-page">
      <div>
        <h1>Mon intégration</h1>
        <p>Tout ce qu’il faut pour préparer votre arrivée, au même endroit.</p>
      </div>
    </div>

    <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>
    <Message v-if="message" severity="success" :closable="false">{{ message }}</Message>

    <p v-if="etat === 'chargement'" role="status">Chargement de votre dossier…</p>
    <p v-else-if="etat === 'erreur'" class="etat-vide" role="alert"><strong>Votre dossier n’a pas pu être chargé.</strong> Rechargez la page dans quelques instants.</p>
    <div v-else-if="!dossier || !vue" class="etat-vide">
      <strong>Pas encore d’intégration en cours.</strong>
      <p>Votre dossier d’intégration s’ouvrira ici dès qu’une de vos candidatures sera acceptée.</p>
      <RouterLink :to="{ name: 'mes-candidatures' }" class="bouton bouton-secondaire">Suivre mes candidatures</RouterLink>
    </div>

    <template v-else>
      <article class="vedette">
        <div>
          <p class="sur-titre">Votre futur poste</p>
          <h2>{{ dossier.poste }}</h2>
        </div>
        <dl class="infos">
          <div>
            <dt>Arrivée</dt>
            <dd>{{ vue.arrivee }}</dd>
          </div>
          <div>
            <dt>Mentor</dt>
            <dd>{{ vue.mentor }}</dd>
          </div>
        </dl>
        <div class="avancement">
          <div class="jauge" role="progressbar" :aria-valuenow="dossier.progression" aria-valuemin="0" aria-valuemax="100" :aria-valuetext="`${dossier.progression} %`">
            <span :style="{ width: vue.largeur }" />
          </div>
          <p><strong>{{ dossier.progression }} %</strong> · {{ vue.resume }}</p>
        </div>
      </article>

      <div class="grille">
        <section class="surface" aria-labelledby="titre-etapes">
          <h2 id="titre-etapes">Votre parcours</h2>
          <ol class="etapes">
            <li v-for="e in vue.etapes" :key="e.id" :class="{ fait: e.terminee, prochaine: e.prochaine }">
              <span class="repere" aria-hidden="true"><i v-if="e.terminee" class="pi pi-check" /></span>
              <div>
                <strong>{{ e.libelle }}</strong>
                <span class="visuellement-cache">, {{ e.etat }}</span>
                <span v-if="e.description" class="discret">{{ e.description }}</span>
              </div>
            </li>
          </ol>
        </section>

        <section class="surface" aria-labelledby="titre-docs">
          <h2 id="titre-docs">Documents à fournir</h2>
          <p class="discret intro-docs">Au format PDF, 5 Mo au plus. La RH les vérifie et vous prévient en cas de problème.</p>
          <ul class="docs">
            <li v-for="doc in dossier.documents" :key="doc.id">
              <div class="doc-haut">
                <strong>{{ doc.libelle }}</strong>
                <PastilleStatut :ton="TON_DOC[doc.statut]" :libelle="libelleDoc[doc.statut]" />
              </div>
              <p v-if="doc.commentaireRh" class="commentaire"><i class="pi pi-info-circle" aria-hidden="true" /> {{ doc.commentaireRh }}</p>
              <label v-if="doc.statut === 'ATTENDU' || doc.statut === 'REFUSE'" class="depot" :class="{ occupe: uploadId === doc.id }">
                <input
                  type="file"
                  accept="application/pdf,.pdf"
                  class="visuellement-cache"
                  :disabled="uploadId === doc.id"
                  @change="(ev) => deposer(doc, ev)"
                />
                <i class="pi pi-upload" aria-hidden="true" />
                {{ doc.statut === 'REFUSE' ? 'Déposer une nouvelle version' : 'Déposer le PDF' }}
                <span class="visuellement-cache">pour {{ doc.libelle }}</span>
              </label>
            </li>
          </ul>
        </section>
      </div>
    </template>
  </section>
</template>

<style scoped>
.vedette {
  display: grid;
  grid-template-columns: minmax(0, 1.3fr) minmax(0, 1fr);
  gap: 24px 40px;
  margin-bottom: 24px;
  padding: clamp(22px, 3vw, 36px);
  border-radius: var(--p-rayon-surface);
  background: var(--p-nuit);
  color: #fff;
}
.sur-titre {
  margin: 0 0 4px;
  color: #b8d3d2;
}
.vedette h2 {
  margin: 0;
  color: #fff;
  font-size: clamp(24px, 2.6vw, 30px);
}
.infos {
  margin: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 16px 40px;
}
.infos dt {
  color: #b8d3d2;
  font-size: 15px;
}
.infos dd {
  margin: 2px 0 0;
  font-weight: 600;
  font-size: 17px;
}
.avancement {
  grid-column: 1 / -1;
}
.jauge {
  height: 10px;
  border-radius: 5px;
  background: rgba(255, 255, 255, 0.2);
  overflow: hidden;
}
.jauge span {
  display: block;
  height: 100%;
  border-radius: 5px;
  background: var(--p-or);
}
.avancement p {
  margin: 10px 0 0;
  color: #d7e8e7;
}
.grille {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 380px), 1fr));
  gap: 24px;
  align-items: start;
}
.surface h2 {
  font-size: 20px;
}
.discret {
  display: block;
  margin: 0;
  color: var(--p-texte-doux);
  font-size: 15px;
}
.etapes {
  list-style: none;
  margin: 0;
  padding: 0;
}
.etapes li {
  position: relative;
  display: flex;
  gap: 14px;
  padding: 0 0 22px;
}
.etapes li:not(:last-child)::before {
  content: '';
  position: absolute;
  left: 12px;
  top: 28px;
  bottom: 2px;
  width: 3px;
  border-radius: 2px;
  background: #b9cbc9;
}
.etapes li.fait:not(:last-child)::before {
  background: var(--p-petrole);
}
.repere {
  flex-shrink: 0;
  width: 26px;
  height: 26px;
  border-radius: 50%;
  border: 3px solid #b9cbc9;
  background: #fff;
  display: grid;
  place-items: center;
  font-size: 11px;
}
.fait .repere {
  border-color: var(--p-petrole);
  background: var(--p-petrole);
  color: #fff;
}
.prochaine .repere {
  border-color: var(--p-or);
  background: var(--p-or);
}
.prochaine .repere::after {
  content: '';
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--p-or-texte);
}
.etapes strong {
  display: block;
}
.fait strong {
  color: var(--p-texte-doux);
}
.intro-docs {
  margin-bottom: 8px;
}
.docs {
  list-style: none;
  margin: 0;
  padding: 0;
}
.docs li {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 16px 0;
  border-top: 1px solid var(--p-trait);
}
.doc-haut {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}
.commentaire {
  margin: 0;
  padding: 10px 12px;
  border-radius: var(--p-rayon);
  background: #f9e3dd;
  color: #8e2e1b;
  font-size: 15px;
}
.depot {
  align-self: flex-start;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-height: 44px;
  padding: 0 16px;
  border: 1px solid #9fb6b5;
  border-radius: var(--p-rayon);
  background: #fff;
  color: var(--p-petrole);
  font-weight: 600;
  cursor: pointer;
}
.depot:hover {
  background: var(--p-brume);
}
.depot:focus-within {
  outline: 3px solid var(--p-petrole);
  outline-offset: 2px;
}
.occupe {
  opacity: 0.6;
  cursor: progress;
}
@media (max-width: 720px) {
  .vedette {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
