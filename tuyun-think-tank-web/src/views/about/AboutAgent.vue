<template>
  <section id="agent" class="ab-agent" data-reveal>
    <div class="ty-container">
      <div class="ab-section__marker">
        <span class="ab-kicker ab-kicker--light"><i></i>04 / AGENT</span>
        <span class="ab-mono">REACT / TOOL TRACE</span>
      </div>

      <div class="ab-agent__layout">
        <div class="ab-agent__copy">
          <h2>{{ localeStore.ll('A request, with its work in view.', '一次请求，过程清楚可见。') }}</h2>
          <p>
            {{ localeStore.ll('The image assistant understands the request, chooses a tool, reads the evidence and explains the answer. It can stop safely when a request is outside its scope.', '图片助手会理解请求、选择工具、读取证据并解释答案。遇到能力范围外的请求时，也会明确说明并安全停下。') }}
          </p>
          <router-link class="ab-text-link ab-text-link--light" to="/agent">{{ localeStore.ll('Open the image assistant', '打开图片助手') }} <span>↗</span></router-link>
        </div>

        <div class="ab-agent__console">
          <div class="ab-agent__console-head">
            <span class="ab-mono">TUYUN / ASSISTANT TRACE</span>
            <span class="ab-agent__console-status"><i></i>{{ localeStore.ll('LIVE SESSION', '实时会话') }}</span>
          </div>
          <div class="ab-agent__console-body">
            <div class="ab-agent__line ab-agent__line--user">
              <span>01 / USER</span>
              <p>{{ localeStore.ll('Find two frames for a night-city cover.', '找两张适合城市夜游封面的画面。') }}</p>
            </div>
            <div class="ab-agent__line ab-agent__line--plan">
              <span>02 / PLAN</span>
              <p>{{ localeStore.ll('Search, compare, then explain the choice.', '先检索，再比较，最后说明选择。') }}</p>
            </div>
            <div class="ab-agent__trace">
              <div class="ab-agent__tool">
                <span class="ab-agent__tool-status">✓</span>
                <code>search_pictures</code>
                <span>4 {{ localeStore.ll('matches', '个匹配') }}</span>
                <i></i>
              </div>
              <div class="ab-agent__tool">
                <span class="ab-agent__tool-status">✓</span>
                <code>read_pictures</code>
                <span>{{ localeStore.ll('visual evidence read', '已读取视觉证据') }}</span>
                <i></i>
              </div>
            </div>
            <div class="ab-agent__line ab-agent__line--answer">
              <span>03 / ANSWER</span>
              <p>{{ localeStore.ll('Use Dusk Facade for the lead, with City After Dark as the supporting frame.', '建议用《暮色立面》做主画面，用《城市夜色》做辅助画面。') }}</p>
            </div>
          </div>
          <div class="ab-agent__console-foot">
            <span>{{ localeStore.ll('Tool calls are labeled for the user.', '工具调用会明确展示给用户。') }}</span>
            <span class="ab-agent__cursor" aria-hidden="true"></span>
          </div>
        </div>
      </div>

      <div class="ab-agent__metrics">
        <div><strong>04</strong><span>{{ localeStore.ll('typed tools', '强类型工具') }}</span></div>
        <div><strong>01</strong><span>{{ localeStore.ll('visible plan', '可见计划') }}</span></div>
        <div><strong>∞</strong><span>{{ localeStore.ll('context carried', '上下文延续') }}</span></div>
        <div><strong>0</strong><span>{{ localeStore.ll('silent permissions', '静默越权') }}</span></div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { useLocaleStore } from '@/stores/useLocaleStore'

const localeStore = useLocaleStore()
</script>
