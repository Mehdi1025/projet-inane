<script setup lang="ts">
import type { ChartData, ChartOptions, Plugin } from 'chart.js'
import Chart from 'primevue/chart'
import { computed } from 'vue'

// Barres Chart.js à une seule série, avec la valeur écrite au bout de chaque barre
// (lisible sans survol, sans couleur seule) et un tableau des données pour les lecteurs d'écran.
const props = withDefaults(
  defineProps<{
    libelles: string[]
    valeurs: number[]
    /** Couleur de chaque barre (une seule couleur si une seule valeur). */
    couleurs: string[]
    horizontal?: boolean
    hauteur?: number
    resume: string
    enteteLibelle: string
    enteteValeur: string
  }>(),
  { horizontal: false, hauteur: 260 },
)

const ENCRE = '#10262b'
const ENCRE_DOUCE = '#4a6166'
const GRILLE = '#e3ebea'

const valeursAuBout: Plugin<'bar'> = {
  id: 'valeursAuBout',
  afterDatasetsDraw(chart) {
    const { ctx } = chart
    const meta = chart.getDatasetMeta(0)
    ctx.save()
    ctx.fillStyle = ENCRE
    ctx.font = "600 13px 'Figtree Variable', Figtree, system-ui, sans-serif"
    meta.data.forEach((barre, i) => {
      const valeur = String(chart.data.datasets[0].data[i] ?? '')
      const { x, y } = barre.getProps(['x', 'y'], true)
      if (props.horizontal) {
        ctx.textAlign = 'left'
        ctx.textBaseline = 'middle'
        ctx.fillText(valeur, x + 6, y)
      } else {
        ctx.textAlign = 'center'
        ctx.textBaseline = 'bottom'
        ctx.fillText(valeur, x, y - 4)
      }
    })
    ctx.restore()
  },
}

const donnees = computed<ChartData<'bar'>>(() => ({
  labels: props.libelles,
  datasets: [
    {
      data: props.valeurs,
      backgroundColor: props.couleurs,
      borderRadius: 4,
      borderSkipped: 'start',
      maxBarThickness: props.horizontal ? 22 : 40,
      categoryPercentage: 0.7,
    },
  ],
}))

const options = computed<ChartOptions<'bar'>>(() => {
  const axeValeurs = {
    beginAtZero: true,
    grace: '12%',
    ticks: { precision: 0, color: ENCRE_DOUCE, font: { size: 12 } },
    grid: { color: GRILLE },
    border: { display: false },
  }
  const axeLibelles = {
    ticks: { color: ENCRE, font: { size: 13 } },
    grid: { display: false },
    border: { color: '#b9cbc9' },
  }
  return {
    indexAxis: props.horizontal ? 'y' : 'x',
    maintainAspectRatio: false,
    animation: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? false : { duration: 400 },
    plugins: {
      legend: { display: false },
      tooltip: { displayColors: false, padding: 10, backgroundColor: ENCRE },
    },
    scales: props.horizontal ? { x: axeValeurs, y: axeLibelles } : { x: axeLibelles, y: axeValeurs },
  }
})

const style = computed(() => ({ height: `${props.hauteur}px` }))
const lignes = computed(() => props.libelles.map((l, i) => ({ libelle: l, valeur: props.valeurs[i] })))
</script>

<template>
  <figure class="graphique">
    <div role="img" :aria-label="resume" :style="style">
      <Chart type="bar" :data="donnees" :options="options" :plugins="[valeursAuBout]" class="toile" />
    </div>
    <details>
      <summary>Voir les données</summary>
      <table>
        <thead>
          <tr>
            <th scope="col">{{ enteteLibelle }}</th>
            <th scope="col">{{ enteteValeur }}</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="l in lignes" :key="l.libelle">
            <th scope="row">{{ l.libelle }}</th>
            <td>{{ l.valeur }}</td>
          </tr>
        </tbody>
      </table>
    </details>
  </figure>
</template>

<style scoped>
.graphique {
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.toile {
  height: 100%;
}
details {
  font-size: 0.9rem;
  color: #4a6166;
}
summary {
  cursor: pointer;
  min-height: 32px;
  display: inline-flex;
  align-items: center;
  color: #0b5c63;
  font-weight: 600;
}
table {
  margin-top: 6px;
  border-collapse: collapse;
  min-width: 240px;
}
th,
td {
  text-align: left;
  padding: 4px 12px 4px 0;
  border-bottom: 1px solid #e3ebea;
  font-weight: 400;
}
td {
  text-align: right;
  font-variant-numeric: tabular-nums;
}
thead th {
  font-weight: 600;
}
</style>
