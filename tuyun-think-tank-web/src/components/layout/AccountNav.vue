<template>
  <section class="account-nav" :class="{ 'is-links-only': linksOnly }">
    <div v-if="!linksOnly" class="account-identity">
      <img v-if="loginUser.userAvatar" :src="loginUser.userAvatar" alt="" />
      <span v-else class="account-avatar-fallback">{{ (loginUser.userName || loginUser.userAccount || 'T').slice(0, 1).toUpperCase() }}</span>
      <div><strong>{{ loginUser.userName || localeStore.ll('TUYUN member', '图云成员') }}</strong><span>{{ loginUser.userAccount }} · {{ loginUser.userRole === 'admin' ? localeStore.ll('Administrator', '管理员') : localeStore.ll('Creator', '创作者') }}</span></div>
    </div>
    <nav class="account-links">
      <router-link to="/user/profile">{{ localeStore.ll('Overview', '概览') }}</router-link>
      <router-link to="/my_uploads">{{ localeStore.ll('Uploads & Review', '上传与审批') }}</router-link>
      <router-link to="/favorites">{{ localeStore.ll('Saved', '收藏') }}</router-link>
      <router-link to="/my_space">{{ localeStore.ll('Spaces', '空间') }}</router-link>
    </nav>
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { useLocaleStore } from '@/stores/useLocaleStore'
withDefaults(defineProps<{ linksOnly?: boolean }>(), { linksOnly: false })
const loginUserStore = useLoginUserStore()
const localeStore = useLocaleStore()
const loginUser = computed(() => loginUserStore.loginUser)
</script>

<style scoped>
.account-nav{display:flex;align-items:center;justify-content:space-between;gap:32px;padding:18px 0;border-top:1px solid var(--ty-line-strong);border-bottom:1px solid var(--ty-line-strong)}.account-nav.is-links-only{border-top:0;padding-top:14px}.account-nav.is-links-only .account-links{justify-content:flex-start}.account-identity{display:flex;align-items:center;gap:12px}.account-identity img,.account-avatar-fallback{display:grid;width:38px;height:38px;flex:none;border-radius:50%;object-fit:cover;filter:grayscale(.2)}.account-avatar-fallback{color:var(--ty-surface);font-size:11px;font-weight:700;background:var(--ty-ink);place-items:center}.account-identity div{display:flex;flex-direction:column}.account-identity strong{font-size:12px;font-weight:600}.account-identity span{color:var(--ty-muted);font-size:9px}.account-links{display:flex;flex-wrap:wrap;gap:26px}.account-links a{position:relative;padding:5px 0;color:var(--ty-muted);font-size:11px;font-weight:600}.account-links a.router-link-active{color:var(--ty-ink)}.account-links a.router-link-active::after{position:absolute;right:0;bottom:0;left:0;height:1px;background:var(--ty-ink);content:''}@media(max-width:700px){.account-nav{align-items:flex-start;flex-direction:column;gap:20px}.account-links{gap:18px;overflow-x:auto;width:100%}.account-links a{white-space:nowrap}}
</style>
