<template>
  <section id="architecture" class="ab-section ab-system" data-reveal>
    <div class="ty-container">
      <div class="ab-section__marker">
        <span class="ab-kicker"><i></i>02 / SYSTEM</span>
        <span class="ab-mono">{{ localeStore.ll('ONE CONNECTED LAYER', '一套连接的系统') }}</span>
      </div>

      <div class="ab-system__heading">
        <h2>{{ localeStore.ll('Built as a connected system.', '让能力彼此连接。') }}</h2>
        <p>
          {{ localeStore.ll('Each layer has a clear job. Together they move an image from a first search to a trusted, reusable asset.', '每一层只做清楚的事情。它们一起把图片从第一次搜索，带到可信、可复用的素材。') }}
        </p>
      </div>

      <div class="ab-system__shell" @mouseenter="pause" @mouseleave="resume" @focusin="pause" @focusout="resume">
        <div ref="tabsRef" class="ab-system__tabs" role="tablist" :aria-label="localeStore.ll('Technology modules', '技术模块')">
          <button
            v-for="(item, index) in modules"
            :key="item.id"
            type="button"
            class="ab-system__tab"
            :class="{ 'is-active': index === activeIndex }"
            role="tab"
            :aria-selected="index === activeIndex"
            :aria-controls="`system-panel-${item.id}`"
            @click="selectModule(index)"
            @keydown.right.prevent="moveModule(1)"
            @keydown.left.prevent="moveModule(-1)"
          >
            <span class="ab-system__tab-index">{{ item.index }}</span>
            <span class="ab-system__tab-name">{{ item.label }}</span>
            <span class="ab-system__tab-arrow" aria-hidden="true">↗</span>
          </button>
          <div class="ab-system__tab-foot">
            <span>{{ localeStore.ll('Hover to pause', '悬停暂停') }}</span>
            <div class="ab-system__progress"><i :key="activeIndex" :class="{ 'is-paused': paused }"></i></div>
          </div>
        </div>

        <div class="ab-system__stage">
          <div class="ab-system__stage-top">
            <span class="ab-mono">TUYUN / SYSTEM VIEW</span>
            <span class="ab-system__live"><i></i>{{ localeStore.ll('LIVE MAP', '实时映射') }}</span>
          </div>

          <Transition name="module-swap" mode="out-in">
            <div :id="`system-panel-${activeModule.id}`" :key="activeModule.id" class="ab-system__panel" role="tabpanel">
              <div class="ab-system__panel-copy">
                <span class="ab-system__eyebrow">{{ activeModule.index }} / {{ activeModule.eyebrow }}</span>
                <h3>{{ activeModule.title }}</h3>
                <p>{{ activeModule.copy }}</p>
                <div class="ab-system__metric">
                  <strong>{{ activeModule.metric }}</strong>
                  <span>{{ activeModule.metricLabel }}</span>
                </div>
              </div>

              <div class="ab-system__drawing">
                <svg viewBox="0 0 680 350" fill="none" aria-hidden="true">
                  <g class="sys-grid">
                    <path d="M40 42h600M40 112h600M40 182h600M40 252h600M40 322h600" />
                    <path d="M100 18v314M240 18v314M380 18v314M520 18v314M660 18v314" />
                  </g>

                  <g v-if="activeModule.id === 'pixel'" class="sys-pixel">
                    <circle cx="340" cy="174" r="116" class="sys-soft-line" />
                    <circle cx="340" cy="174" r="82" class="sys-soft-line sys-dash" />
                    <path d="M76 174h154M450 174h154" class="sys-line" />
                    <path d="M340 37v50M340 261v50" class="sys-line" />
                    <path d="M194 88l72 55M486 88l-72 55M194 260l72-55M486 260l-72-55" class="sys-line" />
                    <circle cx="340" cy="174" r="8" class="sys-node sys-node--solid" />
                    <circle cx="340" cy="174" r="25" class="sys-orbit" />
                    <rect x="72" y="154" width="44" height="40" rx="3" class="sys-frame" />
                    <rect x="564" y="154" width="44" height="40" rx="3" class="sys-frame" />
                    <text x="74" y="225" class="sys-label">PIXEL</text>
                    <text x="562" y="225" class="sys-label">1536-D</text>
                    <text x="280" y="305" class="sys-label">COSINE DISTANCE</text>
                    <path d="M116 174h76M488 174h76" class="sys-flow-line" />
                  </g>

                  <g v-else-if="activeModule.id === 'search'" class="sys-search">
                    <path d="M148 72h145v210H148zM387 72h145v210H387z" class="sys-frame" />
                    <path d="M180 112h82M180 132h58M419 112h82M419 132h58" class="sys-line" />
                    <path d="M293 177h94" class="sys-flow-line" />
                    <path d="M293 177l17-11M293 177l17 11M387 177l-17-11M387 177l-17 11" class="sys-line" />
                    <circle cx="340" cy="177" r="8" class="sys-node sys-node--solid" />
                    <text x="166" y="258" class="sys-label">REFERENCE</text>
                    <text x="405" y="258" class="sys-label">MATCH</text>
                    <text x="305" y="305" class="sys-label">NEAREST</text>
                  </g>

                  <g v-else-if="activeModule.id === 'graph'" class="sys-graph">
                    <path d="M160 96l126 50M286 146l128-52M414 94l110 78M286 146l52 112M338 258l186-86M160 96l-18 135M142 231l144 27" class="sys-line" />
                    <circle cx="160" cy="96" r="28" class="sys-node" />
                    <circle cx="286" cy="146" r="42" class="sys-node sys-node--solid" />
                    <circle cx="414" cy="94" r="22" class="sys-node" />
                    <circle cx="524" cy="172" r="34" class="sys-node" />
                    <circle cx="338" cy="258" r="26" class="sys-node" />
                    <circle cx="142" cy="231" r="18" class="sys-node" />
                    <text x="124" y="62" class="sys-label">IMAGE</text>
                    <text x="252" y="210" class="sys-label">TAG</text>
                    <text x="396" y="55" class="sys-label">CATEGORY</text>
                    <text x="501" y="226" class="sys-label">RELATION</text>
                  </g>

                  <g v-else-if="activeModule.id === 'workflow'" class="sys-workflow">
                    <path d="M75 160h128M260 160h128M413 160h128" class="sys-flow-line" />
                    <path d="M388 160v82c0 20-16 36-36 36H260" class="sys-line sys-dash" />
                    <circle cx="75" cy="160" r="17" class="sys-node sys-node--solid" />
                    <circle cx="260" cy="160" r="17" class="sys-node" />
                    <circle cx="413" cy="160" r="17" class="sys-node" />
                    <circle cx="605" cy="160" r="17" class="sys-node" />
                    <path d="M67 212h112M225 212h70M378 212h70M564 212h82" class="sys-tick" />
                    <text x="47" y="230" class="sys-label">SUBMIT</text>
                    <text x="225" y="230" class="sys-label">CHECK</text>
                    <text x="376" y="230" class="sys-label">DECIDE</text>
                    <text x="564" y="230" class="sys-label">PUBLISH</text>
                    <text x="286" y="292" class="sys-label">RETURN / RESUBMIT</text>
                  </g>

                  <g v-else-if="activeModule.id === 'agent'" class="sys-agent">
                    <circle cx="340" cy="174" r="108" class="sys-soft-line sys-dash" />
                    <circle cx="340" cy="174" r="66" class="sys-soft-line" />
                    <path d="M340 66v38M340 244v38M232 174h38M410 174h38" class="sys-line" />
                    <path d="M244 78l27 27M436 78l-27 27M244 270l27-27M436 270l-27-27" class="sys-line" />
                    <circle cx="340" cy="174" r="8" class="sys-node sys-node--solid" />
                    <circle cx="340" cy="66" r="5" class="sys-node" />
                    <circle cx="340" cy="282" r="5" class="sys-node" />
                    <circle cx="232" cy="174" r="5" class="sys-node" />
                    <circle cx="448" cy="174" r="5" class="sys-node" />
                    <path d="M294 174h92M340 128v92" class="sys-flow-line" />
                    <text x="280" y="310" class="sys-label">INTENT → TOOL → ANSWER</text>
                  </g>

                  <g v-else class="sys-asset">
                    <path d="M180 104l160-46 160 46-160 46-160-46Z" class="sys-frame" />
                    <path d="M180 150l160 46 160-46M180 196l160 46 160-46M180 242l160 46 160-46" class="sys-line" />
                    <path d="M180 104v138M500 104v138" class="sys-line sys-dash" />
                    <circle cx="340" cy="104" r="8" class="sys-node sys-node--solid" />
                    <text x="225" y="314" class="sys-label">COS / MYSQL / REDIS</text>
                  </g>
                </svg>
                <div class="sys-caption">
                  <span>{{ activeModule.caption }}</span>
                  <span class="sys-caption__line"></span>
                  <span>{{ String(activeIndex + 1).padStart(2, '0') }} / 06</span>
                </div>
              </div>

              <div class="ab-system__steps">
                <div v-for="(step, index) in activeModule.steps" :key="step" class="ab-system__step">
                  <span>{{ String(index + 1).padStart(2, '0') }}</span>
                  <p>{{ step }}</p>
                </div>
              </div>
            </div>
          </Transition>
        </div>
      </div>

      <div class="ab-system__rail" data-reveal>
        <span v-for="(item, index) in railItems" :key="item" class="ab-system__rail-item">
          <i v-if="index" aria-hidden="true"></i>{{ item }}
        </span>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useLocaleStore } from '@/stores/useLocaleStore'

const localeStore = useLocaleStore()
const activeIndex = ref(0)
const paused = ref(false)
const tabsRef = ref<HTMLElement | null>(null)
let timer: number | undefined

const modules = computed(() => [
  {
    id: 'pixel',
    index: '01',
    label: localeStore.ll('Pixel semantics', '像素语义'),
    eyebrow: localeStore.ll('MULTIMODAL', '多模态'),
    title: localeStore.ll('Meaning, measured in pixels.', '意义，以像素衡量。'),
    copy: localeStore.ll('The same visual encoder places image pixels and a Chinese scene description in one shared space. Ranking follows pixel-vector distance; words only establish the direction.', '同一个视觉编码器把图片像素与中文画面描述放进同一空间。排序依据是像素向量距离，文字负责确定检索方向。'),
    metric: '1536-D',
    metricLabel: localeStore.ll('visual vector / pgvector cosine', '视觉向量 / pgvector 余弦距离'),
    caption: localeStore.ll('PIXEL → VECTOR → NEAREST', '像素 → 向量 → 近邻'),
    steps: [localeStore.ll('Encode visual content', '编码图片像素'), localeStore.ll('Compare in pgvector', '在 pgvector 中比较'), localeStore.ll('Verify in MySQL', '回到 MySQL 校验权限')],
  },
  {
    id: 'search',
    index: '02',
    label: localeStore.ll('Search by image', '以图搜图'),
    eyebrow: localeStore.ll('REFERENCE MATCH', '参考图匹配'),
    title: localeStore.ll('Start with what you can see.', '从眼前的一张图开始。'),
    copy: localeStore.ll('A reference image is encoded as a pixel vector, compared with the archive, then checked for publish state and access before it is returned. The reference itself stays temporary.', '参考图会被编码为像素向量，与图库比较后再校验发布状态与访问权限。参考图本身只作为临时输入。'),
    metric: '1 : N',
    metricLabel: localeStore.ll('reference image / archive candidates', '参考图 / 图库候选'),
    caption: localeStore.ll('REFERENCE → MATCH → VERIFY', '参考 → 匹配 → 校验'),
    steps: [localeStore.ll('Read the reference pixels', '读取参考图像素'), localeStore.ll('Exclude the source image', '排除原图'), localeStore.ll('Return a usable set', '返回可用结果')],
  },
  {
    id: 'graph',
    index: '03',
    label: localeStore.ll('Visual relationships', '图关系'),
    eyebrow: localeStore.ll('NEO4J', '图数据库'),
    title: localeStore.ll('See how images belong together.', '看清图片之间的关联。'),
    copy: localeStore.ll('Images, tags and categories become nodes in Neo4j. Shared tags create explainable paths; category is a supporting signal, so a broad label never becomes the only reason for a recommendation.', '图片、标签与分类成为 Neo4j 节点。共同标签形成可解释路径；分类只做辅助信号，宽泛标签不会成为唯一的推荐理由。'),
    metric: 'NODES + EDGES',
    metricLabel: localeStore.ll('image / tag / category relationships', '图片 / 标签 / 分类关系'),
    caption: localeStore.ll('NODE → PATH → CONTEXT', '节点 → 路径 → 上下文'),
    steps: [localeStore.ll('Collect relationship candidates', '收集关系候选'), localeStore.ll('Explain the shared signal', '解释共同信号'), localeStore.ll('Re-check the source record', '回源校验记录')],
  },
  {
    id: 'workflow',
    index: '04',
    label: localeStore.ll('Approval workflow', '审批流程'),
    eyebrow: localeStore.ll('FLOWABLE / BPMN', 'Flowable / BPMN'),
    title: localeStore.ll('A decision you can follow.', '每一步决定都有路径。'),
    copy: localeStore.ll('Submit, automated check, human decision and publish become a visible process. Conditions, return paths and a bounded resubmit loop keep the work moving without losing accountability.', '提交、自动检查、人工决定与发布组成可见流程。条件分支、退回路径与有上限的重提循环，让工作继续前进，也保留责任记录。'),
    metric: 'BPMN 2.0',
    metricLabel: localeStore.ll('conditional / sequential / loop', '条件 / 顺序 / 循环'),
    caption: localeStore.ll('SUBMIT → CHECK → DECIDE → PUBLISH', '提交 → 检查 → 决定 → 发布'),
    steps: [localeStore.ll('Route by condition', '按条件分流'), localeStore.ll('Record reviewer action', '记录审核动作'), localeStore.ll('Publish the version', '发布对应版本')],
  },
  {
    id: 'agent',
    index: '05',
    label: localeStore.ll('Image assistant', '图片助手'),
    eyebrow: localeStore.ll('REACT / TOOLS', 'ReAct / 工具'),
    title: localeStore.ll('An assistant that shows its work.', '把工作过程摆到台面上。'),
    copy: localeStore.ll('The ReAct loop turns intent into a plan, calls typed archive tools, reads the evidence, and returns an answer. Tool traces stay visible; permissions are enforced on the server before any action runs.', 'ReAct 循环把意图变成计划，调用强类型图库工具，读取证据后给出回答。工具轨迹保持可见，任何动作执行前都由服务端校验权限。'),
    metric: 'TRACEABLE',
    metricLabel: localeStore.ll('search / read / preview / follow-up', '检索 / 读取 / 预览 / 后续'),
    caption: localeStore.ll('INTENT → PLAN → TOOL → ANSWER', '意图 → 计划 → 工具 → 回答'),
    steps: [localeStore.ll('Plan with the current context', '结合上下文制定计划'), localeStore.ll('Call a bounded tool', '调用边界清楚的工具'), localeStore.ll('Explain the result', '解释结果与依据')],
  },
  {
    id: 'asset',
    index: '06',
    label: localeStore.ll('Asset record', '资产主档'),
    eyebrow: localeStore.ll('COS / MYSQL / REDIS', 'COS / MySQL / Redis'),
    title: localeStore.ll('One record. Every useful fact.', '一条记录，保留有用的事实。'),
    copy: localeStore.ll('Object storage keeps the file, MySQL keeps metadata, versions, state and permissions, and Redis supports live reads. Every revision remains attached to the asset instead of disappearing into a folder.', '对象存储保存文件，MySQL 保存元数据、版本、状态与权限，Redis 支持实时读取。每次修订都留在素材记录上，不会消失在文件夹里。'),
    metric: '3 LAYERS',
    metricLabel: localeStore.ll('file / record / live access', '文件 / 记录 / 实时访问'),
    caption: localeStore.ll('FILE → RECORD → ACCESS', '文件 → 记录 → 访问'),
    steps: [localeStore.ll('Store the source file', '保存源文件'), localeStore.ll('Keep the revision trace', '保留修订轨迹'), localeStore.ll('Serve the right access', '提供正确访问')],
  },
])

const activeModule = computed(() => modules.value[activeIndex.value] ?? modules.value[0])
const railItems = computed(() => [
  'QWEN3-VL-EMBEDDING',
  'PGVECTOR',
  'NEO4J',
  'FLOWABLE',
  'REACT',
  'MYSQL',
])

function advance() {
  if (!paused.value) activeIndex.value = (activeIndex.value + 1) % modules.value.length
}

function selectModule(index: number) {
  activeIndex.value = index
}

function centerActiveTab() {
  const tabs = tabsRef.value
  const activeTab = tabs?.querySelector<HTMLElement>('.ab-system__tab.is-active')
  if (!tabs || !activeTab) return
  const target = activeTab.offsetLeft - (tabs.clientWidth - activeTab.offsetWidth) / 2
  tabs.scrollTo({ left: target, behavior: 'smooth' })
}

function moveModule(direction: number) {
  activeIndex.value = (activeIndex.value + direction + modules.value.length) % modules.value.length
}

function pause() {
  paused.value = true
}

function resume() {
  paused.value = false
}

watch(activeIndex, () => {
  void nextTick(centerActiveTab)
})

onMounted(() => {
  if (!window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
    timer = window.setInterval(advance, 6200)
  }
})

onBeforeUnmount(() => {
  if (timer) window.clearInterval(timer)
})
</script>
