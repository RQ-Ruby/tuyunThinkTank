<template>
  <div class="ty-empty">
    <span class="empty-index">{{ index }}</span>
    <h3>{{ localeStore.entity(title) }}</h3>
    <p>{{ localeStore.entity(description) }}</p>
    <slot />
  </div>
</template>

<script setup lang="ts">
import { useLocaleStore } from '@/stores/useLocaleStore'

const localeStore = useLocaleStore()

withDefaults(defineProps<{ title: string; description?: string; index?: string }>(), {
  description: '',
  index: '00',
})
</script>

<style scoped>
.empty-index{display:block;margin-bottom:16px;color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:14px;font-style:italic}.ty-empty p{max-width:480px;margin-inline:auto;font-size:13px}
</style>
