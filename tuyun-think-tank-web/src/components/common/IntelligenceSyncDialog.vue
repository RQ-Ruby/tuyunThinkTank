<template>
  <Teleport to="body">
    <Transition name="sync-dialog">
      <div v-if="open" class="sync-dialog-mask" @click.self="close">
        <section class="sync-dialog" :class="[mode, status]" role="dialog" aria-modal="true" :aria-label="title">
          <header class="sync-dialog-head">
            <span class="sync-dialog-kicker">{{ mode === 'graph' ? 'KNOWLEDGE GRAPH' : 'VECTOR INDEX' }}</span>
            <button v-if="status !== 'running'" type="button" class="sync-close" aria-label="关闭" @click="close">×</button>
          </header>
          <div class="sync-visual" aria-hidden="true">
            <svg v-if="mode === 'graph'" viewBox="0 0 320 150">
              <path class="graph-line line-a" d="M160 74 L76 42 L42 91 L160 74 L242 38 L276 91 L160 74 L202 124 L118 124 L160 74" />
              <path class="graph-line line-b" d="M76 42 L118 124 M242 38 L202 124 M42 91 L276 91" />
              <circle class="graph-node node-center" cx="160" cy="74" r="9" />
              <circle class="graph-node" cx="76" cy="42" r="5" />
              <circle class="graph-node" cx="42" cy="91" r="4" />
              <circle class="graph-node" cx="242" cy="38" r="5" />
              <circle class="graph-node" cx="276" cy="91" r="4" />
              <circle class="graph-node" cx="202" cy="124" r="4" />
              <circle class="graph-node" cx="118" cy="124" r="4" />
            </svg>
            <svg v-else viewBox="0 0 320 150">
              <path class="vector-line line-a" d="M22 104 C86 30 150 132 298 51" />
              <path class="vector-line line-b" d="M22 51 C94 118 186 22 298 98" />
              <path class="vector-line line-c" d="M22 77 C112 58 204 95 298 74" />
              <circle class="vector-dot dot-a" cx="22" cy="104" r="4" />
              <circle class="vector-dot dot-b" cx="22" cy="51" r="4" />
              <circle class="vector-dot dot-c" cx="22" cy="77" r="4" />
              <circle class="vector-end end-a" cx="298" cy="51" r="5" />
              <circle class="vector-end end-b" cx="298" cy="98" r="5" />
              <circle class="vector-end end-c" cx="298" cy="74" r="5" />
            </svg>
          </div>
          <div class="sync-copy">
            <span class="sync-status"><i></i>{{ statusText }}</span>
            <h2>{{ title }}</h2>
            <p>{{ description }}</p>
            <small v-if="detail">{{ detail }}</small>
          </div>
          <footer class="sync-dialog-actions">
            <button v-if="status === 'error'" type="button" class="sync-secondary" @click="emit('retry')">{{ localeStore.ll('Retry', '重试') }}</button>
            <button v-if="status !== 'running'" type="button" class="sync-primary" @click="close">{{ localeStore.ll('Close', '关闭') }}</button>
            <span v-else class="sync-wait">{{ localeStore.ll('Please keep this window open', '请保持当前窗口开启') }}</span>
          </footer>
        </section>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useLocaleStore } from '@/stores/useLocaleStore'

const props = withDefaults(defineProps<{
  open: boolean
  mode?: 'vector' | 'graph'
  status?: 'running' | 'success' | 'error'
  title?: string
  description?: string
  detail?: string
}>(), {
  mode: 'vector',
  status: 'running',
  title: '',
  description: '',
  detail: '',
})
const emit = defineEmits<{ (event: 'close'): void; (event: 'retry'): void }>()
const localeStore = useLocaleStore()
const statusText = computed(() => props.status === 'success' ? localeStore.ll('Completed', '已完成') : props.status === 'error' ? localeStore.ll('Needs attention', '需要处理') : localeStore.ll('Processing', '处理中'))
const close = () => { if (props.status !== 'running') emit('close') }
</script>

<style scoped>
.sync-dialog-mask{position:fixed;z-index:1200;inset:0;display:grid;place-items:center;padding:20px;background:rgba(17,17,15,.18);backdrop-filter:blur(6px)}.sync-dialog{width:min(460px,calc(100vw - 32px));padding:20px;border:1px solid var(--ty-line-strong);border-radius:16px;background:var(--ty-surface);box-shadow:0 24px 80px rgba(17,17,15,.18)}.sync-dialog-head{display:flex;align-items:center;justify-content:space-between}.sync-dialog-kicker{color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.15em}.sync-close{width:28px;height:28px;color:var(--ty-muted);font-size:20px;line-height:1;border:1px solid var(--ty-line);border-radius:50%;background:transparent;cursor:pointer}.sync-close:hover{color:var(--ty-ink);border-color:var(--ty-line-strong)}.sync-visual{display:grid;height:154px;margin-top:14px;place-items:center;border:1px solid var(--ty-line);border-radius:10px;background:linear-gradient(180deg,var(--ty-surface),var(--ty-paper))}.sync-visual svg{width:100%;max-width:320px;height:150px;overflow:visible}.graph-line,.vector-line{fill:none;stroke:var(--ty-line-strong);stroke-width:1;stroke-dasharray:5 6;stroke-linecap:round;animation:line-flow 2.4s linear infinite}.graph-line.line-b{stroke:var(--ty-line);animation-delay:.35s}.graph-node{fill:var(--ty-surface);stroke:var(--ty-ink-soft);stroke-width:1.5;transform-box:fill-box;transform-origin:center;animation:node-pulse 2s ease-in-out infinite}.graph-node.node-center{fill:var(--ty-ink);stroke:var(--ty-ink);animation-delay:.3s}.graph-node:nth-of-type(3){animation-delay:.6s}.graph-node:nth-of-type(4){animation-delay:.9s}.vector-dot,.vector-end{fill:var(--ty-ink)}.vector-dot{animation:dot-float 2s ease-in-out infinite}.vector-dot.dot-b{animation-delay:.35s}.vector-dot.dot-c{animation-delay:.7s}.vector-end{fill:var(--ty-surface);stroke:var(--ty-ink-soft);stroke-width:1.5}.sync-copy{padding:17px 2px 15px}.sync-status{display:inline-flex;align-items:center;gap:6px;color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.12em;text-transform:uppercase}.sync-status i{width:6px;height:6px;border-radius:50%;background:var(--ty-ink);animation:status-blink 1.2s ease-in-out infinite}.sync-dialog.success .sync-status i{background:var(--ty-success);animation:none}.sync-dialog.error .sync-status i{background:var(--ty-danger);animation:none}.sync-copy h2{margin:9px 0 0;font-size:17px;font-weight:600;letter-spacing:-.02em}.sync-copy p{margin:7px 0 0;color:var(--ty-muted);font-size:11px;line-height:1.7}.sync-copy small{display:block;margin-top:8px;color:var(--ty-muted-light);font-size:9px;line-height:1.6;overflow-wrap:anywhere}.sync-dialog-actions{display:flex;align-items:center;justify-content:flex-end;gap:10px;padding-top:14px;border-top:1px solid var(--ty-line)}.sync-primary,.sync-secondary{height:36px;padding:0 16px;color:var(--ty-surface);font-size:11px;font-weight:700;border:1px solid var(--ty-ink);border-radius:8px;background:var(--ty-ink);cursor:pointer}.sync-secondary{color:var(--ty-ink);border-color:var(--ty-line-strong);background:transparent}.sync-wait{margin-right:auto;color:var(--ty-muted-light);font-size:9px}.sync-dialog.error .sync-visual{border-color:rgba(127,63,56,.3)}.sync-dialog-enter-active,.sync-dialog-leave-active{transition:opacity .22s ease}.sync-dialog-enter-active .sync-dialog,.sync-dialog-leave-active .sync-dialog{transition:transform .22s ease,opacity .22s ease}.sync-dialog-enter-from,.sync-dialog-leave-to{opacity:0}.sync-dialog-enter-from .sync-dialog,.sync-dialog-leave-to .sync-dialog{opacity:0;transform:translateY(8px) scale(.98)}@keyframes line-flow{to{stroke-dashoffset:-44}}@keyframes node-pulse{0%,100%{transform:scale(1);opacity:.75}50%{transform:scale(1.25);opacity:1}}@keyframes dot-float{0%,100%{transform:translateX(0);opacity:.65}50%{transform:translateX(8px);opacity:1}}@keyframes status-blink{50%{opacity:.3}}@media(max-width:480px){.sync-dialog{padding:16px}.sync-visual{height:130px}.sync-visual svg{height:126px}}
</style>
