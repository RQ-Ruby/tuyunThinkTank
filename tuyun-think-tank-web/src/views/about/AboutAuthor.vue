<template>
  <section id="author" class="ab-author" data-reveal>
    <div class="ty-container">
      <div class="ab-section__marker">
        <span class="ab-kicker"><i></i>03 / AUTHOR</span>
        <span class="ab-mono">OPEN SOURCE / GITHUB</span>
      </div>

      <div class="ab-author__layout">
        <div class="ab-author__copy">
          <h2>{{ localeStore.ll('The project is still going.', '这个项目还在继续。') }}</h2>
          <p>
            {{ localeStore.ll('I am Ruby, a designer and builder. TUYUN is a personal project I keep returning to: a way to make visual collecting feel more thoughtful, personal and lasting.', '我是 Ruby，一名设计师与开发者。图云是我反复回来打磨的个人项目，也是我试着让视觉素材的收集更有思考、更贴近个人、更能经得起时间的一种方式。') }}
          </p>
          <div class="ab-author__signature">
            <span class="ab-author__avatar">R</span>
            <div>
              <strong>Ruby</strong>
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

