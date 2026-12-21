<script setup lang="ts">
import PlaceholderPage from '@/components/PlaceholderPage.vue'

defineProps<{
  id: string
}>()
</script>

<template>
  <PlaceholderPage :titre="`Offre ${id}`" />
</template>