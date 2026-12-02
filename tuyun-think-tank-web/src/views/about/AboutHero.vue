<template>
  <section class="ab-hero" :class="{ 'is-ready': ready }">
    <div class="ab-hero__grain" aria-hidden="true"></div>
    <div class="ty-container ab-hero__inner">
      <div class="ab-hero__topline">
        <span class="ab-kicker ab-kicker--light"><i></i>TUYUN / ABOUT</span>
        <span class="ab-mono">VISUAL ASSET SYSTEM / 2026</span>
      </div>

      <div class="ab-hero__layout">
        <div class="ab-hero__copy">
          <p class="ab-hero__eyebrow">{{ localeStore.ll('A visual intelligence layer for real work', '为真实工作而生的视觉智能层') }}</p>
          <h1>
            <span>{{ localeStore.ll('Images,', '让图片，') }}</span>
            <span class="ab-hero__line">{{ localeStore.ll('understood.', '真正被理解。') }}</span>
          </h1>
          <p class="ab-hero__lead">
            {{ localeStore.ll('TUYUN connects pixel-level search, visual relationships, review workflows and an operational assistant in one calm place. Every asset stays findable, explainable and ready to use.', '图云把像素级检索、视觉关系、审核流程与可执行助手放在同一个安静的工作空间。每份素材都能被找到、解释并继续使用。') }}
          </p>
          <div class="ab-hero__actions">
            <router-link class="ab-text-link ab-text-link--light" to="/explore">{{ localeStore.ll('Browse the library', '浏览公共图库') }} <span>↘</span></router-link>
            <a class="ab-text-link" href="#architecture">{{ localeStore.ll('See the system', '查看系统能力') }} <span>↗</span></a>
          </div>
        </div>

        <div class="ab-hero__visual" aria-label="TUYUN system visual">
          <div class="ab-hero__word" aria-hidden="true">TUYUN</div>
          <svg class="ab-hero__drawing" viewBox="0 0 720 650" fill="none" aria-hidden="true">
            <g class="ab-hero__drawing-lines">
              <path d="M40 140C186 140 238 42 382 42C526 42 568 132 690 132" />
              <path d="M28 272C146 272 208 196 334 196C468 196 516 282 690 282" />
              <path d="M70 500C188 500 248 430 368 430C500 430 546 508 694 508" />
              <path d="M96 590C214 590 278 526 388 526C520 526 560 588 674 588" />
            </g>
            <g class="ab-hero__flow">
              <path d="M40 140C186 140 238 42 382 42C526 42 568 132 690 132" />
              <path d="M28 272C146 272 208 196 334 196C468 196 516 282 690 282" />
              <path d="M70 500C188 500 248 430 368 430C500 430 546 508 694 508" />
            </g>
            <g class="ab-hero__points">
              <circle cx="382" cy="42" r="4" />
              <circle cx="334" cy="196" r="3" />
              <circle cx="368" cy="430" r="4" />
              <circle cx="388" cy="526" r="3" />
            </g>
            <g class="ab-hero__crosses">
              <path d="M30 76v18M21 85h18" />
              <path d="M668 350v18M659 359h18" />
              <path d="M604 570v18M595 579h18" />
            </g>
          </svg>

          <figure class="ab-hero__card ab-hero__card--a">
            <img src="/gallery/09.jpg" alt="" loading="eager" />
            <figcaption><span>01</span><span>PIXEL / 1536</span></figcaption>
          </figure>
          <figure class="ab-hero__card ab-hero__card--b">
            <img src="/gallery/25.jpg" alt="" loading="eager" />
            <figcaption><span>02</span><span>RELATION</span></figcaption>
          </figure>
          <figure class="ab-hero__card ab-hero__card--c">
            <img src="/gallery/44.jpg" alt="" loading="eager" />
            <figcaption><span>03</span><span>USE / READY</span></figcaption>
          </figure>
          <span class="ab-hero__label ab-hero__label--a">TEXT → PIXEL</span>
          <span class="ab-hero__label ab-hero__label--b">GRAPH / FLOW</span>
          <span class="ab-hero__label ab-hero__label--c">AGENT / TOOLS</span>
        </div>
      </div>

      <div class="ab-hero__footer">
        <span>SCROLL TO EXPLORE</span>
        <i></i>
        <span>PRODUCT / SYSTEM / AUTHOR</span>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useLocaleStore } from '@/stores/useLocaleStore'

const localeStore = useLocaleStore()
const ready = ref(false)
onMounted(() => {
  window.setTimeout(() => {
    ready.value = true
  }, 120)
})
</script>
