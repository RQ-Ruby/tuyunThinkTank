<template>
  <button class="locale-switch" type="button" :aria-label="localeStore.isEnglish ? 'Switch to Chinese' : 'Switch to English'" @click="localeStore.toggle">
    <span :class="{ active: localeStore.isEnglish }">EN</span>
    <i>/</i>
    <span :class="{ active: !localeStore.isEnglish }">中文</span>
  </button>
</template>

<script setup lang="ts">
import { useLocaleStore } from '@/stores/useLocaleStore'

const localeStore = useLocaleStore()
</script>

<style scoped>
.locale-switch{display:inline-flex;align-items:center;gap:5px;padding:5px 0;color:var(--ty-muted-light);font-size:9px;font-weight:700;letter-spacing:.08em;border:0;background:transparent;cursor:pointer}.locale-switch span.active{color:var(--ty-ink)}.locale-switch i{color:var(--ty-line-strong);font-style:normal}.locale-switch:hover span{color:var(--ty-ink)}
</style>