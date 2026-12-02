<template>
  <section id="author" class="ab-author" data-reveal>
    <div class="ty-container">
      <div class="ab-section__marker">
        <span class="ab-kicker"><i></i>05 / AUTHOR</span>
        <span class="ab-mono">OPEN SOURCE / GITHUB</span>
      </div>

      <div class="ab-author__layout">
        <div class="ab-author__copy">
          <h2>{{ localeStore.ll('A working archive, made to evolve.', '一套可以持续生长的视觉工作系统。') }}</h2>
          <p>
            {{ localeStore.ll('TUYUN is designed and built by Richdu / RQ as an open project around visual assets, retrieval and the records that make creative work dependable.', '图云由 Richdu / RQ 设计与开发，是一个围绕视觉素材、检索与可信记录持续生长的开源项目。') }}
          </p>
          <div class="ab-author__signature">
            <span class="ab-author__avatar">RQ</span>
            <div>
              <strong>Richdu / RQ</strong>
              <span>{{ localeStore.ll('Designer & builder', '设计与开发者') }}</span>
            </div>
          </div>
        </div>

        <div class="ab-author__links">
          <a href="https://github.com/RQ-Ruby" target="_blank" rel="noopener noreferrer">
            <span><small>01 / AUTHOR</small><strong>github.com/RQ-Ruby</strong></span>
            <i>↗</i>
          </a>
          <a href="https://github.com/RQ-Ruby/tuyunThinkTank" target="_blank" rel="noopener noreferrer">
            <span><small>02 / SOURCE</small><strong>github.com/RQ-Ruby/tuyunThinkTank</strong></span>
            <i>↗</i>
          </a>
          <div class="ab-author__links-note">
            <span>{{ localeStore.ll('Built for the long run.', '为长期使用而建。') }}</span>
            <span>2026 —</span>
          </div>
        </div>
      </div>

      <div class="ab-author__footer">
        <router-link to="/" class="ab-text-link">{{ localeStore.ll('Return to the library', '返回图库') }} <span>↗</span></router-link>
        <span class="ab-mono">TUYUN / VISUAL ASSET SYSTEM</span>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { useLocaleStore } from '@/stores/useLocaleStore'

const localeStore = useLocaleStore()
</script>
