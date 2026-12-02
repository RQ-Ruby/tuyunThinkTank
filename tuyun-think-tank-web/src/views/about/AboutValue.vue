<template>
  <section id="value" class="ab-section ab-value" data-reveal>
    <div class="ty-container">
      <div class="ab-section__marker">
        <span class="ab-kicker"><i></i>01 / VALUE</span>
        <span class="ab-mono">{{ localeStore.ll('WHAT CHANGES', '产品价值') }}</span>
      </div>

      <div class="ab-value__intro">
        <h2>{{ localeStore.ll('Less searching. More confident work.', '少一点寻找，多一点确定。') }}</h2>
        <p>
          {{ localeStore.ll('TUYUN gives a visual team a shared way to find the right image, understand why it belongs, and carry it through review without losing the story behind it.', '图云为视觉团队提供一套共同的工作方式：找到合适的图片，理解它为什么合适，并在不丢失来龙去脉的情况下完成审核与使用。') }}
        </p>
      </div>

      <div class="ab-value__grid">
        <article class="ab-value__card">
          <div class="ab-value__card-head"><span>01</span><span>FIND</span></div>
          <div class="ab-value__symbol" aria-hidden="true">
            <svg viewBox="0 0 160 110" fill="none">
              <circle cx="68" cy="53" r="29" />
              <path d="M89 74L116 101" />
              <path d="M50 53h36M68 35v36" />
            </svg>
          </div>
          <h3>{{ localeStore.ll('Find the image you meant.', '找到你真正想要的图片。') }}</h3>
          <p>{{ localeStore.ll('Search by words, a scene description, or a reference image. Pixel-level similarity stays in the lead; tags and relationships add context.', '按文字、画面描述或参考图查找。像素相似度负责排序，标签与关系补充解释。') }}</p>
          <router-link to="/explore" class="ab-card-link">{{ localeStore.ll('Search the archive', '进入图库检索') }} <span>↗</span></router-link>
        </article>

        <article class="ab-value__card">
          <div class="ab-value__card-head"><span>02</span><span>TRUST</span></div>
          <div class="ab-value__symbol ab-value__symbol--rings" aria-hidden="true">
            <svg viewBox="0 0 160 110" fill="none">
              <circle cx="80" cy="55" r="34" />
              <circle cx="80" cy="55" r="20" />
              <path d="M80 13v18M80 79v18M38 55h18M104 55h18" />
              <circle cx="80" cy="55" r="3" />
            </svg>
          </div>
          <h3>{{ localeStore.ll('Know what you can use.', '清楚知道能不能用。') }}</h3>
          <p>{{ localeStore.ll('Version, author, permissions and review notes sit with the asset. The context is visible before a file reaches a project.', '版本、作者、权限与审核意见都跟随素材保留。文件进入项目之前，背景已经清楚可见。') }}</p>
          <router-link to="/my_uploads" class="ab-card-link">{{ localeStore.ll('See review records', '查看审核记录') }} <span>↗</span></router-link>
        </article>

        <article class="ab-value__card">
          <div class="ab-value__card-head"><span>03</span><span>REUSE</span></div>
          <div class="ab-value__symbol ab-value__symbol--stack" aria-hidden="true">
            <svg viewBox="0 0 160 110" fill="none">
              <path d="M34 38l46-21 46 21-46 22-46-22Z" />
              <path d="M34 55l46 22 46-22M34 72l46 22 46-22" />
            </svg>
          </div>
          <h3>{{ localeStore.ll('Build on what already works.', '让已经有效的素材继续生长。') }}</h3>
          <p>{{ localeStore.ll('Move from public discovery to a team space, through approval, and into the next campaign. Reuse becomes a traceable decision.', '从公共发现进入团队空间，经过审核后带到下一次创作。复用成为有记录的决定。') }}</p>
          <router-link to="/my_space" class="ab-card-link">{{ localeStore.ll('Open team spaces', '打开团队空间') }} <span>↗</span></router-link>
        </article>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { useLocaleStore } from '@/stores/useLocaleStore'

const localeStore = useLocaleStore()
</script>
