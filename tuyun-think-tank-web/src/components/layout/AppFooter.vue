<template>
  <footer class="app-footer">
    <div class="footer-inner">
      <div class="footer-brand">
        <span class="footer-mark" aria-hidden="true">TY</span>
        <div>
          <strong>{{ localeStore.ll('TUYUN', '图云智库') }}</strong>
          <p>{{ localeStore.ll('Visual archive studio.', '企业视觉资产工作室') }}</p>
        </div>
      </div>
      <nav class="footer-nav" :aria-label="localeStore.ll('Footer navigation', '页脚导航')">
        <div>
          <span>{{ localeStore.ll('Library', '图库') }}</span>
          <router-link to="/explore">{{ localeStore.ll('Explore', '浏览图库') }}</router-link>
          <router-link to="/tag-explore">{{ localeStore.ll('Themes', '标签索引') }}</router-link>
          <router-link to="/my_space">{{ localeStore.ll('Spaces', '空间') }}</router-link>
        </div>
        <div>
          <span>{{ localeStore.ll('Studio', '工作台') }}</span>
          <router-link to="/my_uploads">{{ localeStore.ll('Uploads', '我的上传') }}</router-link>
          <router-link to="/favorites">{{ localeStore.ll('Saved', '收藏') }}</router-link>
          <router-link v-if="isAdmin" to="/admin/pictureManage">{{ localeStore.ll('Admin Console', '管理控制台') }}</router-link>
          <router-link v-else to="/user/profile">{{ localeStore.ll('Profile', '个人中心') }}</router-link>
        </div>
        <div>
          <span>{{ localeStore.ll('System', '系统') }}</span>
          <router-link to="/about">{{ localeStore.ll('About', '关于图云') }}</router-link>
          <a href="https://github.com/rich0807" target="_blank" rel="noreferrer">GitHub ↗</a>
        </div>
      </nav>
    </div>
    <div class="footer-bottom">
      <span>© 2026 TUYUN Archive Studio</span>
      <span>{{ localeStore.ll('Built for visual asset teams', '为视觉资产团队而建') }}</span>
    </div>
  </footer>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { useLocaleStore } from '@/stores/useLocaleStore'
const loginUserStore = useLoginUserStore()
const localeStore = useLocaleStore()
const isAdmin = computed(() => loginUserStore.loginUser.userRole === 'admin')
</script>

<style scoped>
.app-footer{color:var(--ty-surface);background:var(--ty-ink)}.footer-inner{display:grid;grid-template-columns:minmax(260px,1fr) minmax(480px,1.15fr);gap:80px;width:min(100% - var(--ty-page-x) * 2,1440px);margin-inline:auto;padding:78px 0 60px}.footer-brand{display:flex;align-items:flex-start;gap:18px}.footer-mark{display:grid;width:48px;height:48px;color:#111111;font-size:13px;font-weight:800;letter-spacing:-.08em;background:var(--ty-surface);place-items:center}.footer-brand strong{display:block;font-size:23px;font-weight:500;letter-spacing:-.04em}.footer-brand p{margin:8px 0 0;color:rgba(242,240,235,.48);font-size:11px;letter-spacing:.12em;text-transform:uppercase}.footer-nav{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:34px}.footer-nav>div{display:flex;flex-direction:column;align-items:flex-start;gap:9px}.footer-nav span:first-child{margin-bottom:8px;color:rgba(242,240,235,.4);font-size:9px;font-weight:700;letter-spacing:.18em;text-transform:uppercase}.footer-nav a,.footer-muted{color:rgba(242,240,235,.72);font-size:12px}.footer-nav a:hover{color:#fff}.footer-bottom{display:flex;justify-content:space-between;gap:20px;width:min(100% - var(--ty-page-x) * 2,1440px);margin-inline:auto;padding:18px 0 24px;color:rgba(242,240,235,.35);font-size:9px;letter-spacing:.12em;text-transform:uppercase;border-top:1px solid rgba(242,240,235,.12)}@media(max-width:900px){.footer-inner{grid-template-columns:1fr;gap:44px;padding:56px 0 44px}.footer-nav{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:560px){.footer-nav{grid-template-columns:1fr;gap:28px}.footer-bottom{flex-direction:column;gap:6px}}
</style>
