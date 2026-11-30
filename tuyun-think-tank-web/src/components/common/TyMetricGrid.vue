<template>
  <div class="metric-grid" :class="{ compact }">
    <div v-for="item in items" :key="item.label" class="metric-item">
      <strong>{{ item.value }}</strong>
      <span>{{ localeStore.entity(item.label) }}</span>
      <small v-if="item.note">{{ localeStore.entity(item.note) }}</small>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useLocaleStore } from '@/stores/useLocaleStore'

const localeStore = useLocaleStore()

withDefaults(defineProps<{
  items: Array<{ label: string; value: string | number; note?: string }>
  compact?: boolean
}>(), { compact: false })
</script>

<style scoped>
.metric-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));border-top:1px solid var(--ty-line-strong);border-bottom:1px solid var(--ty-line-strong)}.metric-item{min-height:142px;padding:24px 22px;border-right:1px solid var(--ty-line)}.metric-item:last-child{border-right:0}.metric-item strong{display:block;font-size:clamp(30px,3vw,48px);font-weight:400;letter-spacing:-.05em;line-height:1}.metric-item span{display:block;margin-top:14px;color:var(--ty-muted);font-size:10px;font-weight:700;letter-spacing:.12em;text-transform:uppercase}.metric-item small{display:block;margin-top:8px;color:var(--ty-muted-light);font-size:10px}.compact .metric-item{min-height:98px;padding:18px 16px}.compact .metric-item strong{font-size:28px}@media(max-width:900px){.metric-grid{grid-template-columns:repeat(2,minmax(0,1fr))}.metric-item:nth-child(2){border-right:0}.metric-item:nth-child(-n+2){border-bottom:1px solid var(--ty-line)}}@media(max-width:520px){.metric-grid{grid-template-columns:repeat(2,minmax(0,1fr))}.metric-item{min-height:112px;padding:18px 14px;border-right:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line)}.metric-item:nth-child(2n){border-right:0}.metric-item:nth-last-child(-n+2){border-bottom:0}}
</style>
