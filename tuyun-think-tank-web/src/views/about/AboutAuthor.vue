<template>
  <section id="author" class="ab-author" data-reveal>
    <div class="ty-container">
      <div class="ab-section__marker">
        <span class="ab-kicker"><i></i>03 / AUTHOR</span>
        <span class="ab-mono">OPEN SOURCE / GITHUB</span>
      </div>

      <div class="ab-author__layout">
        <div class="ab-author__copy">
          <h2>{{ localeStore.ll('One person can make something whole.', '一个人，也能长期做一件完整的事。') }}</h2>
          <p>
            {{ localeStore.ll('I am Richdu / RQ, a designer and builder. TUYUN is my independent project: an attempt to make visual collecting feel more thoughtful, more personal and more lasting.', '我是 Richdu / RQ，一名设计师与开发者。图云是我的个人项目，也是一次尝试：让收集视觉素材这件事更有思考、更贴近个人，也更经得起时间。') }}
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
            <span>{{ localeStore.ll('Independent project / open source', '个人项目 / 开源共建') }}</span>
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
