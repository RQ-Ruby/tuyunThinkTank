<template>
  <div class="ty-section-header">
    <div class="ty-section-header__copy">
      <span v-if="kicker" class="ty-kicker">{{ kicker }}</span>
      <h2>{{ localeStore.entity(title) }}</h2>
      <p v-if="description">{{ localeStore.entity(description) }}</p>
    </div>
    <div v-if="$slots.default" class="section-aside"><slot /></div>
  </div>
</template>

<script setup lang="ts">
import { useLocaleStore } from '@/stores/useLocaleStore'

defineProps<{ kicker?: string; title: string; description?: string }>()
const localeStore = useLocaleStore()
</script>

<style scoped>
.section-aside{display:flex;align-items:center;gap:14px;flex:0 0 auto}
</style>
