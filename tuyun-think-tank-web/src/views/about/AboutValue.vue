<template>
  <section id="value" class="ab-section ab-value" data-reveal>
    <div class="ty-container">
      <div class="ab-section__marker">
        <span class="ab-kicker"><i></i>01 / VALUE</span>
        <span class="ab-mono">{{ localeStore.ll('WHAT CHANGES', '产品价值') }}</span>
      </div>

      <div class="ab-value__intro">
        <h2>{{ localeStore.ll('Good images deserve to be treated with care.', '好素材，值得被认真对待。') }}</h2>
        <p>
          {{ localeStore.ll('I built TUYUN around a simple belief: visual work becomes more valuable when the image, its context and the reason it was chosen stay together. This is a personal tool for keeping that thread.', '我做图云的出发点很简单：一张图片的价值，不只在于画面本身，还在于它为什么被选中、被放在哪里，以及后来怎样继续被使用。这是一个帮助我保留这条线索的个人工具。') }}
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
          <h3>{{ localeStore.ll('Find the image you meant.', '找到真正想表达的那一张。') }}</h3>
          <p>{{ localeStore.ll('Search with a few words, a remembered scene or a reference image. The result should feel like recognition, not a pile of files.', '用几个词、一段记忆里的画面，或者一张参考图去找。结果应该让你觉得“就是它”，而不是又得到一堆文件。') }}</p>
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
          <h3>{{ localeStore.ll('Keep the reason behind a choice.', '让每次选择留下理由。') }}</h3>
          <p>{{ localeStore.ll('An image carries its author, permissions, review notes and the conversation around it. Context should not disappear when the file moves into a new project.', '一张图片也带着作者、权限、审核意见和围绕它的沟通过程。文件进入新项目时，这些背景不应该消失。') }}</p>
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
          <h3>{{ localeStore.ll('Build on what already works.', '让一次选择，成为下一次开始。') }}</h3>
          <p>{{ localeStore.ll('An image saved today may become the starting point of a future project. Keeping it findable is a way of respecting the work that came before.', '今天保存的一张图片，也许会成为下一次创作的起点。让它一直被找到，是对过去工作的尊重。') }}</p>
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
