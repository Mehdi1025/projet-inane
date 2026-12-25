<script setup lang="ts">
import { RouterLink } from 'vue-router'
import AvatarIllustre from './AvatarIllustre.vue'

type Ton = 'neutre' | 'petrole' | 'vert' | 'or'
interface Ligne {
  texte: string
  badge: string
  ton: Ton
  icone?: string
  avatar?: { initiales: string; palette: number; cheveuxLongs?: boolean }
}
interface Espace {
  role: string
  description: string
  theme: 'candidat' | 'recruteur' | 'rh'
  lien: { libelle: string; cible: string }
  apercu: Ligne[]
}

// Aperçus fictifs : ils montrent à quoi ressemble chaque espace.
const espaces: Espace[] = [
  {
    role: 'Candidat', theme: 'candidat',
    description: 'Postulez, passez les tests et recevez chaque réponse.',
    lien: { libelle: 'Créer mon compte', cible: '/inscription' },
    apercu: [
      { icone: 'pi pi-calendar', texte: 'Entretien, jeudi 7 janvier', badge: '10:00', ton: 'petrole' },
      { icone: 'pi pi-list-check', texte: 'Test JavaScript', badge: '82 / 100', ton: 'vert' },
      { icone: 'pi pi-sparkles', texte: 'Profil compatible', badge: '88 %', ton: 'or' },
    ],
  },
  {
    role: 'Recruteur', theme: 'recruteur',
    description: 'Triez, commentez et planifiez sans changer d’outil.',
    lien: { libelle: 'Ouvrir l’espace recruteur', cible: '/connexion' },
    apercu: [
      { avatar: { initiales: 'LH', palette: 1, cheveuxLongs: true }, texte: 'Lina Haddad', badge: 'Entretien', ton: 'petrole' },
      { avatar: { initiales: 'EF', palette: 3, cheveuxLongs: true }, texte: 'Emma Fischer', badge: 'Décision', ton: 'or' },
      { avatar: { initiales: 'SN', palette: 5, cheveuxLongs: true }, texte: 'Sara Nowak', badge: 'Sélection', ton: 'neutre' },
    ],
  },
  {
    role: 'Équipe RH', theme: 'rh',
    description: 'Accueillez chaque personne avec ses documents et son mentor.',
    lien: { libelle: 'Ouvrir l’espace RH', cible: '/connexion' },
    apercu: [
      { avatar: { initiales: 'KB', palette: 4 }, texte: 'Karim Benali', badge: '3 sur 5', ton: 'petrole' },
      { icone: 'pi pi-file-check', texte: 'Contrat de travail', badge: 'Validé', ton: 'vert' },
      { avatar: { initiales: 'IM', palette: 5, cheveuxLongs: true }, texte: 'Inès Morel', badge: 'Mentor', ton: 'neutre' },
    ],
  },
]
</script>

<template>
  <section id="espaces" class="espaces" aria-labelledby="titre-espaces">
    <div class="conteneur interieur">
      <h2 id="titre-espaces">Chacun son espace,<br />un seul dossier</h2>
      <div class="cartes">
        <article v-for="espace in espaces" :key="espace.role" class="carte" :class="espace.theme">
          <div>
            <h3>{{ espace.role }}</h3>
            <p>{{ espace.description }}</p>
          </div>
          <ul class="apercu" :aria-label="`Exemple d’espace ${espace.role}`">
            <li v-for="ligne in espace.apercu" :key="ligne.texte">
              <AvatarIllustre v-if="ligne.avatar" v-bind="ligne.avatar" />
              <i v-else :class="ligne.icone" class="icone" aria-hidden="true" />
              <span>{{ ligne.texte }}</span>
              <b class="badge" :class="ligne.ton">{{ ligne.badge }}</b>
            </li>
          </ul>
          <RouterLink :to="espace.lien.cible" class="lien">{{ espace.lien.libelle }}</RouterLink>
        </article>
      </div>
    </div>
  </section>
</template>

<style scoped>
.espaces { background: var(--brume); }
.interieur { padding-block: clamp(48px, 8vw, 80px); display: flex; flex-direction: column; gap: 32px; }
.cartes { display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 20px; }
.carte { border-radius: 22px; padding: 28px; display: flex; flex-direction: column; gap: 22px; }
h3 { font-size: 25px; }
.carte p { margin: 8px 0 0; }
.candidat { background: var(--or); color: #2b1e00; }
.candidat p { color: #4d3a0b; }
.recruteur { background: var(--petrole); color: #fff; }
.recruteur p { color: #d3e5e5; }
.rh { background: var(--teinte); color: var(--texte); }
.rh p { color: var(--texte-doux); }
.apercu {
  list-style: none; margin: auto 0 0; padding: 16px; background: #fff; color: #10262b; border-radius: 14px;
  box-shadow: 0 18px 40px -22px rgba(6, 40, 44, 0.55); display: flex; flex-direction: column; gap: 12px;
}
.apercu li { display: flex; align-items: center; gap: 10px; font-size: 14px; font-weight: 600; }
.apercu span { flex: 1; }
.icone { flex: none; width: 32px; text-align: center; font-size: 18px; color: var(--petrole); }
.badge { font-size: 13px; font-weight: 650; padding: 5px 8px; border-radius: 6px; white-space: nowrap; }
.neutre { background: #e6eceb; color: #3d5459; }
.petrole { background: #dcedec; color: #0a4a50; }
.vert { background: #ddf0e3; color: #1e6b42; }
.or { background: #fdf0cf; color: #744e00; }
.lien { color: inherit; font-weight: 650; min-height: 44px; display: inline-flex; align-items: center; text-decoration: underline; text-underline-offset: 4px; }
</style>
