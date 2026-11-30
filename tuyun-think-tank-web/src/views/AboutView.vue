<template>
  <div class="about-page">
    <section class="about-hero ty-container">
      <div class="about-topline"><span class="ty-kicker">About</span><span>TUYUN / EST. 2026</span></div>
      <div class="about-hero-grid">
        <h1>{{ localeStore.ll('About', '关于图云') }}</h1>
        <div class="about-copy">
          <p>{{ localeStore.ll('TUYUN is a visual asset studio for teams that need images to stay findable, traceable and ready to use.', '图云是一套面向团队的视觉资产工作系统，让图片保持可查找、可追溯、可继续使用。') }}</p>
          <p>{{ localeStore.ll('It brings library management, team workspaces, image search, knowledge graphs and review workflows into one quiet interface.', '它把素材管理、团队空间、图片检索、知识图谱与审核流程放进同一个克制的界面。') }}</p>
        </div>
      </div>
    </section>

    <section class="about-statement ty-container">
      <div class="statement-label"><span class="ty-kicker">Principle</span><span>01 — 04</span></div>
      <div class="statement-list">
        <article v-for="(item, index) in principles" :key="item.title" class="statement-row">
          <span>{{ String(index + 1).padStart(2, '0') }}</span>
          <h2>{{ item.title }}</h2>
          <p>{{ item.description }}</p>
        </article>
      </div>
    </section>

    <section class="about-system ty-container">
      <div class="system-heading">
        <span class="ty-kicker">System map</span>
        <h2>{{ localeStore.ll('One archive. Six working layers.', '一套档案，六层工作能力。') }}</h2>
      </div>
      <div class="system-list">
        <div v-for="item in stacks" :key="item.label" class="system-row">
          <span>{{ item.label }}</span>
          <strong>{{ item.value }}</strong>
          <p>{{ item.note }}</p>
        </div>
      </div>
    </section>

    <section class="about-cta">
      <div class="ty-container cta-inner">
        <h2>{{ localeStore.ll('Start with a real archive.', '从一套真实的视觉档案开始。') }}</h2>
        <div class="cta-actions">
          <router-link to="/">{{ localeStore.ll('Enter the archive', '进入图库') }} <span>↗</span></router-link>
          <router-link to="/my_uploads">{{ localeStore.ll('Open the workspace', '打开工作台') }} <span>↘</span></router-link>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useLocaleStore } from '@/stores/useLocaleStore'

const localeStore = useLocaleStore()

const principles = computed(() => [
  { title: localeStore.ll('Order before scale', '先有秩序，再有规模'), description: localeStore.ll('Every image keeps a version, owner, permission boundary and review record.', '每一张图片都有版本、归属、权限边界与审核记录。') },
  { title: localeStore.ll('Images first', '图片优先'), description: localeStore.ll('The interface recedes so the work itself carries the visual weight.', '界面退到背景，让内容本身承担视觉表达。') },
  { title: localeStore.ll('Assistance with control', '辅助但不越权'), description: localeStore.ll('AI can search, compare and suggest. Permissions and final actions stay in the system.', 'AI 可以检索、比较与建议，权限与最终动作仍由系统控制。') },
  { title: localeStore.ll('Evidence over decoration', '结果必须可验证'), description: localeStore.ll('Search results, approvals and graph links come from real services.', '搜索、审批与图谱关系都来自真实服务。') },
])

const stacks = computed(() => [
  { label: 'Library', value: 'MySQL', note: localeStore.ll('Assets, spaces, people and review records.', '素材、空间、用户与审核记录。') },
  { label: 'Pixel', value: 'pgvector', note: localeStore.ll('Image and text share one multimodal vector space.', '图片与文字共享同一个多模态向量空间。') },
  { label: 'Graph', value: 'Neo4j', note: localeStore.ll('Themes, related tags and attribute relationships.', '主题、相关标签与属性关系。') },
  { label: 'Workflow', value: 'Flowable', note: localeStore.ll('Sequential, conditional and resubmission flows.', '顺序、条件与退回重提流程。') },
  { label: 'Assistant', value: 'ReAct', note: localeStore.ll('Tools, candidates and explicit confirmations.', '工具、候选与明确确认。') },
  { label: 'Interface', value: 'Vue 3', note: localeStore.ll('A public archive and focused admin workspace.', '公共资产库与专注的管理工作台。') },
])
</script>

<style scoped>
.about-page{background:var(--ty-paper)}.about-hero{padding-top:calc(var(--ty-header-height) + 94px);padding-bottom:118px}.about-topline{display:flex;justify-content:space-between;gap:20px;color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.16em;text-transform:uppercase;padding-bottom:18px;border-bottom:1px solid var(--ty-line)}.about-hero-grid{display:grid;grid-template-columns:minmax(260px,.68fr) minmax(520px,1.32fr);gap:clamp(60px,10vw,180px);padding-top:74px}.about-hero h1{margin:0;font-size:clamp(70px,9vw,148px);font-weight:400;letter-spacing:-.075em;line-height:.86}.about-copy{max-width:760px}.about-copy p{margin:0 0 24px;color:var(--ty-ink-soft);font-size:clamp(18px,1.45vw,24px);line-height:1.72;letter-spacing:-.015em}.about-statement{padding-bottom:118px}.statement-label{display:flex;justify-content:space-between;gap:24px;color:var(--ty-muted);font-size:9px;letter-spacing:.12em;padding-bottom:18px;border-bottom:1px solid var(--ty-line-strong)}.statement-row{display:grid;grid-template-columns:70px minmax(260px,.8fr) minmax(360px,1.2fr);gap:32px;align-items:start;padding:32px 0;border-bottom:1px solid var(--ty-line)}.statement-row>span{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:10px;font-style:italic}.statement-row h2{margin:0;font-size:clamp(24px,2.3vw,36px);font-weight:400;letter-spacing:-.04em}.statement-row p{margin:0;color:var(--ty-muted);font-size:13px;line-height:1.8}.about-system{padding-bottom:128px}.system-heading{display:grid;grid-template-columns:minmax(0,1fr) minmax(360px,1fr);align-items:end;padding-bottom:28px;border-bottom:1px solid var(--ty-line-strong)}.system-heading h2{grid-column:2;margin:16px 0 0;font-size:clamp(38px,4.6vw,68px);font-weight:400;letter-spacing:-.055em;line-height:1}.system-list{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));border-left:1px solid var(--ty-line)}.system-row{min-height:188px;padding:22px;border-right:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line)}.system-row>span{color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.14em;text-transform:uppercase}.system-row strong{display:block;margin-top:42px;font-size:26px;font-weight:400;letter-spacing:-.04em}.system-row p{margin:8px 0 0;color:var(--ty-muted);font-size:11px;line-height:1.7}.about-cta{padding:112px 0;color:var(--ty-surface);background:var(--ty-ink)}.cta-inner{display:grid;grid-template-columns:minmax(0,1fr) auto;align-items:end;gap:40px}.about-cta h2{max-width:900px;margin:0;font-size:clamp(46px,6vw,92px);font-weight:400;letter-spacing:-.06em;line-height:.96}.cta-actions{display:flex;gap:28px}.cta-actions a{display:inline-flex;gap:10px;padding-bottom:5px;color:var(--ty-surface);font-size:11px;font-weight:700;border-bottom:1px solid rgba(255,255,255,.45)}@media(max-width:980px){.about-hero-grid{grid-template-columns:1fr;gap:46px}.statement-row{grid-template-columns:48px 1fr}.statement-row p{grid-column:2}.system-heading{grid-template-columns:1fr}.system-heading h2{grid-column:1}.system-list{grid-template-columns:repeat(2,minmax(0,1fr))}.cta-inner{grid-template-columns:1fr}}@media(max-width:650px){.about-hero{padding-top:calc(var(--ty-header-height) + 56px);padding-bottom:82px}.about-hero-grid{padding-top:42px}.about-hero h1{font-size:64px}.statement-row{grid-template-columns:1fr;gap:12px;padding:26px 0}.statement-row p{grid-column:auto}.about-statement,.about-system{padding-bottom:86px}.system-list{grid-template-columns:1fr}.about-cta{padding:82px 0}.cta-actions{align-items:flex-start;flex-direction:column;gap:14px}}
</style>