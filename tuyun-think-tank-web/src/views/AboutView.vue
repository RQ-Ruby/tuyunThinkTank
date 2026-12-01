<template>
  <div class="about-page" :class="{ 'is-zh': !localeStore.isEnglish }">
    <section class="about-hero ty-container">
      <div class="about-topline"><span class="ty-kicker">About</span><span>TUYUN / EST. 2026</span></div>
      <div class="about-hero-grid">
        <h1>{{ localeStore.ll('About', '关于图云') }}</h1>
        <div class="about-copy">
          <p>{{ localeStore.ll('TUYUN is a visual asset studio for teams that need images to stay findable, traceable and ready to use.', '图云是一套面向团队的视觉资产工作系统，让图片保持可查找、可追溯、可继续使用。') }}</p>
          <p>{{ localeStore.ll('Teams can find images, organize projects, request review and publish from one place, with a clear record behind every decision.', '团队可以在一个地方查找图片、整理项目、提交审核并完成发布，每项决定都有清楚记录。') }}</p>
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
        <span class="ty-kicker">{{ localeStore.ll('What you can do', '主要功能') }}</span>
        <h2>{{ localeStore.ll('One visual library. Six everyday jobs.', '一套视觉图库，六项日常工作。') }}</h2>
      </div>
      <div class="system-list">
        <div v-for="item in services" :key="item.label" class="system-row">
          <span>{{ item.label }}</span>
          <strong>{{ item.value }}</strong>
          <p>{{ item.note }}</p>
        </div>
      </div>
    </section>

    <section class="about-cta">
      <div class="ty-container cta-inner">
        <h2>{{ localeStore.ll('Start organizing your image library.', '开始整理你的图片库。') }}</h2>
        <div class="cta-actions">
          <router-link to="/">{{ localeStore.ll('Open public library', '进入公共图库') }} <span>↗</span></router-link>
          <router-link to="/my_uploads">{{ localeStore.ll('Open my workspace', '打开我的空间') }} <span>↘</span></router-link>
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
  { title: localeStore.ll('Every change has a record', '每次变更都有记录'), description: localeStore.ll('Versions, review notes and publication status stay together.', '版本、审核意见与发布状态都集中保留。') },
])

const services = computed(() => [
  { label: localeStore.ll('Find', '查找'), value: localeStore.ll('Search', '搜索'), note: localeStore.ll('Find an image by title, scene or reference image.', '按标题、画面描述或参考图查找图片。') },
  { label: localeStore.ll('Organize', '整理'), value: localeStore.ll('Spaces', '空间'), note: localeStore.ll('Keep personal drafts and team projects in clear collections.', '把个人草稿与团队项目放进清晰的空间。') },
  { label: localeStore.ll('Review', '审核'), value: localeStore.ll('Approval', '审批'), note: localeStore.ll('Submit images and collect review feedback in one place.', '集中提交图片并收集审核意见。') },
  { label: localeStore.ll('Track', '追踪'), value: localeStore.ll('History', '记录'), note: localeStore.ll('See versions, status changes and decisions over time.', '随时查看版本、状态变化与处理决定。') },
  { label: localeStore.ll('Assist', '辅助'), value: localeStore.ll('Image assistant', '图片助手'), note: localeStore.ll('Describe what you need and compare suitable images.', '描述需求并比较合适的图片。') },
  { label: localeStore.ll('Control', '管控'), value: localeStore.ll('Access', '权限'), note: localeStore.ll('Give each person the right level of access.', '为每位成员设置合适的访问权限。') },
])
</script>

<style scoped>
.about-page{background:var(--ty-paper)}.about-hero{padding-top:72px;padding-bottom:104px}.about-topline{display:flex;justify-content:space-between;gap:20px;color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.16em;text-transform:uppercase;padding-bottom:18px;border-bottom:1px solid var(--ty-line)}.about-hero-grid{display:grid;grid-template-columns:minmax(260px,.68fr) minmax(520px,1.32fr);gap:clamp(60px,10vw,180px);padding-top:74px}.about-hero h1{margin:0;font-size:clamp(36px,3.6vw,44px);font-weight:450;letter-spacing:-.035em;line-height:1.08}.about-copy{max-width:760px}.about-copy p{margin:0 0 24px;color:var(--ty-ink-soft);font-size:clamp(18px,1.45vw,24px);line-height:1.72;letter-spacing:-.015em}.about-statement{padding-bottom:118px}.statement-label{display:flex;justify-content:space-between;gap:24px;color:var(--ty-muted);font-size:9px;letter-spacing:.12em;padding-bottom:18px;border-bottom:1px solid var(--ty-line-strong)}.statement-row{display:grid;grid-template-columns:70px minmax(260px,.8fr) minmax(360px,1.2fr);gap:32px;align-items:start;padding:32px 0;border-bottom:1px solid var(--ty-line)}.statement-row>span{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:10px;font-style:italic}.statement-row h2{margin:0;font-size:clamp(24px,2.3vw,36px);font-weight:400;letter-spacing:-.04em}.statement-row p{margin:0;color:var(--ty-muted);font-size:13px;line-height:1.8}.about-system{padding-bottom:128px}.system-heading{display:grid;grid-template-columns:minmax(0,1fr) minmax(360px,1fr);align-items:end;padding-bottom:28px;border-bottom:1px solid var(--ty-line-strong)}.system-heading h2{grid-column:2;margin:16px 0 0;font-size:clamp(28px,2.6vw,36px);font-weight:450;letter-spacing:-.03em;line-height:1.12}.system-list{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));border-left:1px solid var(--ty-line)}.system-row{min-height:188px;padding:22px;border-right:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line)}.system-row>span{color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.14em;text-transform:uppercase}.system-row strong{display:block;margin-top:42px;font-size:26px;font-weight:400;letter-spacing:-.04em}.system-row p{margin:8px 0 0;color:var(--ty-muted);font-size:11px;line-height:1.7}.about-cta{padding:112px 0;color:var(--ty-surface);background:var(--ty-ink)}.cta-inner{display:grid;grid-template-columns:minmax(0,1fr) auto;align-items:end;gap:40px}.about-cta h2{max-width:900px;margin:0;font-size:clamp(28px,3vw,40px);font-weight:450;letter-spacing:-.03em;line-height:1.12}.cta-actions{display:flex;gap:28px}.cta-actions a{display:inline-flex;gap:10px;padding-bottom:5px;color:var(--ty-surface);font-size:11px;font-weight:700;border-bottom:1px solid rgba(255,255,255,.45)}@media(max-width:980px){.about-hero-grid{grid-template-columns:1fr;gap:46px}.statement-row{grid-template-columns:48px 1fr}.statement-row p{grid-column:2}.system-heading{grid-template-columns:1fr}.system-heading h2{grid-column:1}.system-list{grid-template-columns:repeat(2,minmax(0,1fr))}.cta-inner{grid-template-columns:1fr}}@media(max-width:650px){.about-hero{padding-top:48px;padding-bottom:82px}.about-hero-grid{padding-top:42px}.about-hero h1{font-size:clamp(32px,9vw,40px)}.statement-row{grid-template-columns:1fr;gap:12px;padding:26px 0}.statement-row p{grid-column:auto}.about-statement,.about-system{padding-bottom:86px}.system-list{grid-template-columns:1fr}.about-cta{padding:82px 0}.cta-actions{align-items:flex-start;flex-direction:column;gap:14px}}

/* Keep supporting pages focused and readable */
.about-hero h1{font-size:clamp(28px,3vw,36px);letter-spacing:-.025em;line-height:1.15}
.about-copy p{font-size:clamp(16px,1.25vw,20px);line-height:1.78;letter-spacing:-.01em}
.statement-row h2{font-size:clamp(22px,1.9vw,30px);letter-spacing:-.025em;line-height:1.2}
.system-heading h2{font-size:clamp(24px,2.2vw,32px);letter-spacing:-.02em;line-height:1.15}
.about-cta h2{font-size:clamp(26px,2.5vw,34px);letter-spacing:-.02em;line-height:1.2}
.about-page.is-zh .about-hero h1,.about-page.is-zh .about-copy p,.about-page.is-zh .statement-row h2,.about-page.is-zh .system-heading h2,.about-page.is-zh .about-cta h2{letter-spacing:0;word-break:keep-all;font-kerning:normal}
.about-page.is-zh .about-copy p{line-height:1.85}
</style>