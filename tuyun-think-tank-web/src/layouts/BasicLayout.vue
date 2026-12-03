<template>
  <router-view v-if="hideLayout" />
  <div v-else class="app-shell">
    <AppHeader />
    <main class="site-main" :class="{ 'site-main--home': route.path === '/', 'site-main--admin': isAdminArea, 'site-main--agent': isAgentArea }">
      <div v-if="isAdminArea" class="admin-layout">
        <AdminSidebar />
        <div class="admin-content">
          <router-view v-slot="{ Component }">
            <transition name="page" mode="out-in"><component :is="Component" /></transition>
          </router-view>
        </div>
      </div>
      <router-view v-else v-slot="{ Component }">
        <transition name="page" mode="out-in"><component :is="Component" /></transition>
      </router-view>
    </main>
    <AppFooter v-if="showFooter" />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import AppHeader from '@/components/layout/AppHeader.vue'
import AppFooter from '@/components/layout/AppFooter.vue'
import AdminSidebar from '@/components/layout/AdminSidebar.vue'

const route = useRoute()
const hideLayout = computed(() => Boolean(route.meta.hideLayout))
const isAdminArea = computed(() => route.path.startsWith('/admin'))
const isAgentArea = computed(() => route.path === '/agent')
const showFooter = computed(() => ['/', '/explore', '/my_space', '/my_uploads', '/favorites', '/tag-explore', '/about', '/admin'].includes(route.path))
</script>

<style scoped>
.app-shell{display:flex;min-height:100vh;flex-direction:column;background:var(--ty-paper)}.site-main{flex:1;min-width:0;padding-top:var(--ty-header-height)}.site-main--home{padding-top:0}.site-main--agent{min-height:calc(100dvh - var(--ty-header-height));overflow:hidden}.admin-layout{display:grid;grid-template-columns:232px minmax(0,1fr);min-height:calc(100vh - var(--ty-header-height))}.admin-content{grid-column:2;min-width:0;padding:46px clamp(24px,3vw,52px) 64px}.page-enter-active,.page-leave-active{transition:opacity .4s ease,transform .4s cubic-bezier(.2,.7,.2,1)}.page-enter-from{opacity:0;transform:translateY(12px)}.page-leave-to{opacity:0;transform:translateY(-8px)}@media(max-width:900px){.admin-layout{display:block;min-height:0}.admin-content{padding:26px 16px 48px}}
</style>
