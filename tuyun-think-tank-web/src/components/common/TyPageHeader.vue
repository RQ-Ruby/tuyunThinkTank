<template>
  <header class="ty-page-header">
    <div>
      <span v-if="kicker" class="ty-kicker">{{ kicker }}</span>
      <h1 class="ty-title">{{ displayTitle }}</h1>
      <p v-if="displayDescription" class="description">{{ displayDescription }}</p>
      <slot name="meta" />
    </div>
    <div v-if="$slots.aside" class="aside"><slot name="aside" /></div>
    <p v-else-if="displayAside" class="ty-page-header__meta">{{ displayAside }}</p>
  </header>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useLocaleStore } from '@/stores/useLocaleStore'

const props = defineProps<{
  kicker?: string
  title: string
  description?: string
  aside?: string
}>()

const localeStore = useLocaleStore()
const displayTitle = computed(() => localeStore.entity(props.title))
const displayDescription = computed(() => localeStore.entity(props.description))
const displayAside = computed(() => localeStore.entity(props.aside))
</script>

<style scoped>
.ty-page-header{display:grid;grid-template-columns:minmax(0,1fr) minmax(240px,390px);align-items:end;gap:36px;padding-bottom:clamp(28px,5vw,58px);border-bottom:1px solid var(--ty-line-strong)}.ty-title{margin-top:18px}.description{max-width:720px;margin:20px 0 0;color:var(--ty-muted);font-size:14px;line-height:1.9}.aside{justify-self:end;color:var(--ty-muted);font-size:13px;line-height:1.8}.aside:empty{display:none}@media(max-width:900px){.ty-page-header{grid-template-columns:1fr}.aside{justify-self:start}}
</style>