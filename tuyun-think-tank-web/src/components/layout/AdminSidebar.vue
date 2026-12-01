<template>
  <aside class="admin-sidebar">
    <div class="admin-label">
      <span>CONTROL ROOM</span>
      <small>{{ localeStore.ll('TUYUN Admin Console', '图云管理控制台') }}</small>
    </div>

    <router-link to="/admin" class="admin-overview-link" :class="{ active: route.path === '/admin' }">
      <span class="link-number">00</span>
      <span>{{ localeStore.ll('Overview', '运行概览') }}</span>
      <small>↗</small>
    </router-link>

    <div v-for="group in groups" :key="group.label" class="admin-group">
      <span class="group-label">{{ group.label }}</span>
      <router-link
        v-for="item in group.items"
        :key="item.path"
        :to="item.path"
        class="admin-nav-item"
        :class="{ active: route.path === item.path }"
      >
        <span>{{ item.title }}</span>
        <small>{{ item.code }}</small>
      </router-link>
    </div>

    <div class="admin-system">
      <span>LOCAL SYSTEMS</span>
      <div><i class="status-dot"></i> MySQL / active</div>
      <div><i class="status-dot"></i> pgvector / active</div>
      <div><i class="status-dot"></i> Neo4j / local</div>
      <div><i class="status-dot"></i> Flowable / local</div>
    </div>
  </aside>
</template>

<script setup lang="ts">
import { useRoute } from 'vue-router'
import { useLocaleStore } from '@/stores/useLocaleStore'

const route = useRoute()
const localeStore = useLocaleStore()
const groups = [
  {
    label: 'Content',
    items: [{ title: localeStore.ll('Content & Review', '内容与审核'), path: '/admin/pictureManage', code: '01' }],
  },
  {
    label: 'Organization',
    items: [
      { title: localeStore.ll('Users', '用户管理'), path: '/admin/userManage', code: '02' },
      { title: localeStore.ll('Workspaces', '空间治理'), path: '/admin/spaceManage', code: '03' },
    ],
  },
  {
    label: 'Intelligence',
    items: [
      { title: localeStore.ll('Vectors', '向量索引'), path: '/admin/vectorManage', code: '04' },
      { title: localeStore.ll('Knowledge Graph', '知识图谱'), path: '/admin/graphManage', code: '05' },
      { title: localeStore.ll('Agent Ops', '助手治理'), path: '/admin/agentManage', code: '06' },
    ],
  },
]
</script>

<style scoped>
.admin-sidebar{position:fixed;z-index:900;top:var(--ty-header-height);bottom:0;left:0;display:flex;width:232px;flex-direction:column;padding:28px 22px 24px;border-right:1px solid var(--ty-line);background:var(--ty-paper-deep);overflow-y:auto;overscroll-behavior:contain;scrollbar-gutter:stable}.admin-label{display:flex;flex-direction:column;gap:6px;margin-bottom:28px;padding-bottom:20px;border-bottom:1px solid var(--ty-line-strong)}.admin-label span,.group-label,.admin-system>span{color:var(--ty-muted);font-size:8px;font-weight:700;letter-spacing:.16em;text-transform:uppercase}.admin-label small{color:var(--ty-ink);font-size:13px;font-weight:500}.admin-overview-link,.admin-nav-item{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:9px 0;color:var(--ty-muted);font-size:11px;border-bottom:1px solid transparent}.admin-overview-link{margin-bottom:22px;padding:12px 0;border-top:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line)}.admin-overview-link span:first-child,.admin-nav-item small{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:9px;font-style:italic}.admin-overview-link.active,.admin-nav-item.active{color:var(--ty-ink);font-weight:700}.admin-overview-link:hover,.admin-nav-item:hover{color:var(--ty-ink)}.admin-group{display:flex;flex-direction:column;margin-bottom:24px}.group-label{margin-bottom:8px}.admin-nav-item{padding-left:12px;border-left:1px solid transparent}.admin-nav-item.active{padding-left:12px;border-left-color:var(--ty-ink);background:rgba(17,17,15,.03)}.admin-system{display:flex;flex-direction:column;gap:7px;margin-top:auto;padding-top:20px;border-top:1px solid var(--ty-line)}.admin-system>span{margin-bottom:5px}.admin-system div{display:flex;align-items:center;gap:7px;color:var(--ty-muted);font-size:9px}.status-dot{width:5px;height:5px;border-radius:50%;background:var(--ty-success)}@media(max-width:900px){.admin-sidebar{position:sticky;top:var(--ty-header-height);width:100%;height:auto;padding:12px 16px;flex-direction:row;align-items:center;gap:16px;overflow-x:auto;border-right:0;border-bottom:1px solid var(--ty-line)}.admin-label,.admin-system,.group-label{display:none}.admin-overview-link{flex:none;margin:0;padding:8px 0;border:0}.admin-group{display:flex;flex:none;flex-direction:row;gap:14px;margin:0}.admin-nav-item{padding:8px 0;border:0;white-space:nowrap}.admin-nav-item.active{padding-left:0;border:0;background:transparent;border-bottom:1px solid var(--ty-ink)}}
</style>
