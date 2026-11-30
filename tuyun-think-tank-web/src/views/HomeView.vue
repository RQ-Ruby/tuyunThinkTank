<template>
  <div class="home-page" :class="{ 'intro-ready': introReady, 'hero-ready': heroImagesReady }">
    <section class="hero">
      <div class="hero-grid">
        <div class="hero-copy">
          <div class="hero-meta">
            <span class="ty-kicker">TUYUN / Visual Asset Studio</span>
            <span class="hero-code">TY / 001</span>
          </div>
          <h1>
            <span>{{ localeStore.ll('A quieter way', '让视觉资产') }}</span>
            <span>{{ localeStore.ll('to manage', '管理回到清晰') }}</span>
            <span class="hero-last-line">{{ localeStore.ll('visual assets', '与秩序') }}<span class="hero-dot">.</span></span>
          </h1>
          <p class="hero-description">
            {{ localeStore.ll('TUYUN brings image discovery, team workspaces, pixel search, knowledge graphs and review workflows into one considered system.', '图云把图片发现、团队空间、像素检索、知识图谱与审核流程组织成一套清晰的工作系统。') }}
            {{ localeStore.ll('Every asset keeps its source, its context and its path to use.', '每一份素材都保留来源、上下文与使用路径。') }}
          </p>
          <div class="hero-actions">
            <button class="text-action primary-text-action" @click="scrollToGallery">
              {{ localeStore.ll('Browse the archive', '浏览视觉资产') }} <span>↘</span>
            </button>
            <button class="text-action" @click="goUpload">{{ localeStore.ll('Upload an asset', '上传素材') }} <span>↗</span></button>
          </div>
          <div class="hero-foot">
            <span>Scroll to discover</span>
            <span class="hero-scroll-line"></span>
          </div>
        </div>

        <div class="hero-stage" aria-hidden="true">
          <div
            v-for="(picture, index) in heroBackPictures"
            :key="'back-' + picture.id"
            class="hero-image hero-image-back"
            :class="'hero-image-back-' + (index + 1)"
            :style="heroImageStyle(picture, index)"
          >
            <span>{{ String(index + 1).padStart(2, '0') }}</span>
          </div>
          <div class="hero-stage-word">TUYUN<span>VISUAL<br />ARCHIVE</span></div>
          <div
            v-for="(picture, index) in heroFrontPictures"
            :key="'front-' + picture.id"
            class="hero-image hero-image-front"
            :class="'hero-image-front-' + (index + 1)"
            :style="heroImageStyle(picture, index + HERO_BACK_IMAGE_COUNT)"
          >
            <span>{{ String(index + 8).padStart(2, '0') }}</span>
          </div>
          <div class="stage-label label-a">PIXEL / SEMANTIC / GRAPH</div>
          <div class="stage-label label-b">CURATED IN CHINA · 2026</div>
          <div class="stage-index">01 / ARCHIVE OF EXPRESSION</div>
        </div>
      </div>

      <div class="hero-marquee">
        <div>
          <span>Visual archive</span><i></i>
          <span>Pixel search</span><i></i>
          <span>Image similarity</span><i></i>
          <span>Team workspaces</span><i></i>
          <span>Knowledge graph</span><i></i>
          <span>Visual archive</span><i></i>
          <span>Pixel search</span><i></i>
          <span>Image similarity</span><i></i>
        </div>
      </div>
    </section>

    <section class="intro-section ty-container">
      <div class="intro-number">01</div>
      <div class="intro-copy ty-reveal">
        <span class="ty-kicker">{{ localeStore.ll('A working archive', '长期使用的视觉档案') }}</span>
        <h2>{{ localeStore.ll('A working archive', '长期使用的视觉档案') }}<br />{{ localeStore.ll('for every image.', '让每一份素材被继续使用。') }}</h2>
      </div>
      <div class="intro-side ty-reveal">
        <p>
          {{ localeStore.ll('Built for brand, editorial, marketing and review teams who need a shared, traceable record of every image.', '面向品牌、编辑、市场与审核团队，共享一套可追踪的素材记录。') }}
          {{ localeStore.ll('Search goes beyond file names. Collaboration goes beyond a shared folder.', '搜索不止于文件名，协作也不止于共享文件夹。') }}
        </p>
        <router-link to="/about">{{ localeStore.ll('How TUYUN works', '了解图云的工作方式') }} <span>↗</span></router-link>
      </div>
    </section>

    <section class="selected-section ty-container">
      <TySectionHeader
        kicker="Selected works"
        :title="localeStore.ll('Selected Works', '精选作品')"
        :description="localeStore.ll('A considered selection for brand, editorial and campaign teams.', '以策展视角选择适合品牌、编辑与传播团队的视觉素材。')"
      >
        <button class="section-link" @click="scrollToGallery">{{ localeStore.ll('View all', '查看全部') }} <span>↗</span></button>
      </TySectionHeader>
      <div v-if="featuredPictures.length" class="selected-grid">
        <GalleryCard
          v-for="(picture, index) in featuredPictures"
          :key="picture.id"
          :picture="picture"
          :index="index + 3"
          :variant="index === 0 ? 'editorial' : 'grid'"
          class="selected-card"
          :class="'selected-card-' + (index + 1)"
        />
      </div>
      <div v-else class="selected-placeholder"></div>
    </section>

    <section class="capability-section">
      <div class="ty-container">
        <TySectionHeader
          kicker="Capabilities"
          :title="localeStore.ll('Capabilities', '核心能力')"
          :description="localeStore.ll('Discovery, collaboration and delivery in one visual system.', '把发现、协作与交付放进同一套视觉系统。')"
        />
        <div class="capability-list">
          <article v-for="(item, index) in capabilities" :key="item.title" class="capability-item ty-reveal" role="button" tabindex="0" @click="item.action" @keydown.enter="item.action" @keydown.space.prevent="item.action">
            <span class="capability-index">{{ String(index + 1).padStart(2, '0') }}</span>
            <div class="capability-icon"><component :is="item.icon" /></div>
            <div class="capability-copy">
              <h3>{{ item.title }}</h3>
              <p>{{ item.description }}</p>
            </div>
            <span class="capability-arrow">↗</span>
          </article>
        </div>
      </div>
    </section>

    <section id="gallery-search" class="discover-section ty-container">
      <div id="discover" class="discover-anchor"></div>
      <TySectionHeader
        kicker="Explore the archive"
        :title="localeStore.ll('Archive', '资产库')"
        :description="localeStore.ll('Keyword, visual prompt and reference-image search share the same permission-aware scope.', '关键词、画面描述与参考图检索共用同一个权限范围。')"
      >
        <span class="result-count">{{ total }} <small>ASSETS</small></span>
      </TySectionHeader>

      <div class="search-panel">
        <div class="search-modes">
          <button :class="{ active: searchMode === 'keyword' }" @click="switchMode('keyword')">{{ localeStore.ll('Keyword', '关键词') }}</button>
          <button :class="{ active: searchMode === 'semantic' }" @click="switchMode('semantic')">{{ localeStore.ll('Visual Prompt', '画面描述') }}</button>
          <button :class="{ active: searchMode === 'similar' }" @click="switchMode('similar')">{{ localeStore.ll('Image Match', '以图搜图') }}</button>
        </div>
        <div class="search-main">
          <template v-if="searchMode === 'keyword'">
            <input v-model="searchParams.searchText" type="search" :placeholder="localeStore.ll('Search title, tag, category or description', '搜索名称、标签、分类或简介')" @keyup.enter="doSearch" />
            <button @click="doSearch">{{ localeStore.ll('Search', '搜索') }}</button>
          </template>
          <template v-else-if="searchMode === 'semantic'">
            <input v-model="semanticQuery" type="search" :placeholder="localeStore.ll('Describe the image in your mind', '描述你脑海中的画面')" @keyup.enter="doSearch" />
            <button @click="doSearch">{{ localeStore.ll('Search', '搜索') }}</button>
          </template>
          <template v-else>
            <button class="similar-picker" @click="chooseReferenceFile">
              {{ referenceFile?.name || localeStore.ll('Choose a reference image', '选择一张参考图') }}
            </button>
            <button :disabled="!referenceFile" @click="doSearch">{{ localeStore.ll('Compare', '开始比对') }}</button>
            <input ref="referenceFileInput" class="hidden-file" type="file" accept="image/*" @change="onReferenceFileChange" />
          </template>
        </div>
        <div class="search-note">
          <span>{{ modeHint }}</span>
          <button v-if="hasActiveFilter" @click="resetFilters">{{ localeStore.ll('Clear filters', '清除筛选') }}</button>
        </div>
      </div>

      <div class="filter-strip">
        <div v-if="searchMode === 'keyword'" class="category-filter">
          <button :class="{ active: selectedCategory === 'all' }" @click="selectCategory('all')">{{ localeStore.ll('All', '全部') }}</button>
          <button v-for="category in categoryList" :key="category" :class="{ active: selectedCategory === category }" @click="selectCategory(category)">
            {{ localeStore.entity(category) }}
          </button>
        </div>
        <button class="agent-entry" @click="openAgent">
          <ThunderboltOutlined /> {{ localeStore.ll('Ask the curator', '把需求交给 AI 策展') }}
        </button>
      </div>

      <div v-if="searchMode === 'keyword'" class="tag-filter">
        <span>INDEX</span>
        <button v-for="tag in tagList" :key="tag" :class="{ active: selectedTags.includes(tag) }" @click="toggleTag(tag)">
          {{ localeStore.entity(tag) }}
        </button>
      </div>

      <div class="result-bar">
        <span>{{ resultNote }}</span>
        <span>{{ total }} results / page {{ searchParams.current }}</span>
      </div>

      <PictureList
        :data-list="dataList"
        :loading="loading"
        :match-map="matchMap"
      />

      <div v-if="total > (searchParams.pageSize ?? 18)" class="pagination-row">
        <a-pagination
          :current="searchParams.current"
          :page-size="searchParams.pageSize"
          :total="total"
          :show-size-changer="false"
          @change="onPageChange"
        />
      </div>
    </section>

    <section class="workflow-section">
      <div class="ty-container workflow-inner">
        <div class="workflow-copy ty-reveal">
          <span class="ty-kicker">Workflow, visible</span>
          <h2>{{ localeStore.ll('Every image has', '每张图片') }}<br />{{ localeStore.ll('a traceable path.', '都有完整的来路。') }}</h2>
          <p>
            {{ localeStore.ll('Draft, automated check, human review, resubmission and publication stay connected to the same record.', '从草稿、机器初审、人工复核、作者补交到最终发布，审批节点与版本记录都可追溯。') }}
            {{ localeStore.ll('A status label becomes a documented working process.', '让状态标签成为一段可查的工作过程。') }}
          </p>
          <router-link to="/my_uploads">{{ localeStore.ll('View review history', '查看我的审批记录') }} <span>↗</span></router-link>
        </div>
        <div class="workflow-steps">
          <div v-for="(step, index) in workflowSteps" :key="step.title" class="workflow-step ty-reveal">
            <span>{{ String(index + 1).padStart(2, '0') }}</span>
            <strong>{{ step.title }}</strong>
            <small>{{ step.note }}</small>
          </div>
        </div>
      </div>
    </section>

    <section class="closing-section ty-container">
      <div class="closing-line"></div>
      <div class="closing-copy ty-reveal">
        <span class="ty-kicker">Visual memory</span>
        <h2>{{ localeStore.ll('Build a visual memory', '建立团队的视觉记忆') }}<br />{{ localeStore.ll('your team can trust.', '让每一次使用都有依据。') }}</h2>
      </div>
      <div class="closing-actions ty-reveal">
        <button class="text-action primary-text-action" @click="goUpload">{{ localeStore.ll('Start with an asset', '开始上传素材') }} <span>↗</span></button>
        <button class="text-action" @click="openAgent">{{ localeStore.ll('Talk to the curator', '和 AI 策展聊聊') }} <span>↘</span></button>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import {
  AppstoreOutlined,
  PictureOutlined,
  RobotOutlined,
  SafetyCertificateOutlined,
  SearchOutlined,
  TeamOutlined,
  ThunderboltOutlined,
  UploadOutlined,
} from '@ant-design/icons-vue'
import {
  listPictureTagCategoryUsingGet,
  searchKeywordUsingPost,
  searchSemanticUsingPost,
  searchSimilarUsingPost,
} from '@/api/pictureController'
import GalleryCard from '@/components/gallery/GalleryCard.vue'
import PictureList from '@/components/PictureList.vue'
import TySectionHeader from '@/components/common/TySectionHeader.vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { useLoginUserStore } from '@/stores/useLoginUserStore'

type SearchMode = 'keyword' | 'semantic' | 'similar'

const route = useRoute()
const router = useRouter()
const loginUserStore = useLoginUserStore()
const localeStore = useLocaleStore()

const introReady = ref(false)
const heroImagesReady = ref(false)
const categoryList = ref<string[]>([])
const tagList = ref<string[]>([])
const selectedCategory = ref('all')
const selectedTags = ref<string[]>([])
const dataList = ref<API.PictureVO[]>([])
const matchMap = ref<Record<string, API.PictureMatchVO>>({})
const total = ref(0)
const loading = ref(true)
const searchMode = ref<SearchMode>('keyword')
const semanticQuery = ref('')
const referenceFile = ref<File>()
const referenceFileInput = ref<HTMLInputElement>()
let revealObserver: IntersectionObserver | undefined

const searchParams = reactive<API.PictureQueryRequest>({
  current: 1,
  pageSize: 18,
  sortField: 'createTime',
  sortOrder: 'descend',
})

const HERO_IMAGE_COUNT = 13
const HERO_BACK_IMAGE_COUNT = 10
const HERO_IMAGE_STAGGER_WINDOW_SECONDS = 2

const heroFallbackPictures = Array.from({ length: HERO_IMAGE_COUNT }, (_, index) => ({
  id: 'hero-' + (index + 1),
  url: '/gallery/' + String(index + 1).padStart(2, '0') + '.jpg',
  thumbnailUrl: '/gallery/' + String(index + 1).padStart(2, '0') + '.jpg',
})) as API.PictureVO[]
const heroPictures = ref<API.PictureVO[]>(heroFallbackPictures)
const featuredPictures = ref<API.PictureVO[]>([])
const hasLoadedFeatured = ref(false)
const heroBackPictures = computed(() => heroPictures.value.slice(0, HERO_BACK_IMAGE_COUNT))
const heroFrontPictures = computed(() => heroPictures.value.slice(HERO_BACK_IMAGE_COUNT, HERO_IMAGE_COUNT))
const heroImageDelay = (index: number) => {
  const heroImageTotal = heroBackPictures.value.length + heroFrontPictures.value.length
  const interval = heroImageTotal > 1 ? HERO_IMAGE_STAGGER_WINDOW_SECONDS / (heroImageTotal - 1) : 0
  return (index * interval).toFixed(3) + 's'
}
const heroImageStyle = (picture: API.PictureVO, index: number): Record<string, string | undefined> => ({
  backgroundImage: picture.url ? 'url(' + (picture.thumbnailUrl || picture.url) + ')' : undefined,
  '--image-delay': heroImageDelay(index),
})
const hasActiveFilter = computed(() => {
  if (searchMode.value === 'keyword') {
    return selectedCategory.value !== 'all' || selectedTags.value.length > 0 || Boolean(searchParams.searchText?.trim())
  }
  if (searchMode.value === 'semantic') return Boolean(semanticQuery.value.trim())
  return Boolean(referenceFile.value)
})
const modeHint = computed(() => {
  if (searchMode.value === 'keyword') return localeStore.ll('Search by title, tag, category or description', '按标题、标签、分类与简介联合检索')
  if (searchMode.value === 'semantic') return localeStore.ll('Describe the image you need', '用自然语言描述画面，匹配视觉语义')
  return localeStore.ll('The reference image is used for this search only', '参考图不会发布到图库，仅用于本次画面相似度检索')
})
const resultNote = computed(() => {
  if (searchMode.value === 'keyword') return localeStore.ll('CURATED ASSETS', '策展资产')
  if (searchMode.value === 'semantic') return localeStore.ll('VISUAL MATCH / PERMISSION FILTERED', '视觉匹配 / 权限过滤')
  return localeStore.ll('IMAGE SIMILARITY / ONE-TIME REFERENCE', '画面相似 / 一次性参考')
})

const capabilities = computed(() => [
  {
    title: localeStore.ll('Image Search', '像素级检索'),
    description: localeStore.ll('Find visually related assets through one multimodal image and text space.', '图片和文字进入同一个多模态空间，找出画面真正相近的素材。'),
    icon: SearchOutlined,
    action: () => scrollToGallery(),
  },
  {
    title: localeStore.ll('Workspaces', '团队空间'),
    description: localeStore.ll('Separate personal files, team projects and review work with clear roles.', '把个人资产、团队协作与审核项目分开管理，并按角色控制查看和编辑。'),
    icon: TeamOutlined,
    action: () => requireLoginAndGo('/my_space'),
  },
  {
    title: localeStore.ll('Curator Assistant', 'AI 策展助手'),
    description: localeStore.ll('Describe a use case, attach a reference or select assets for comparison.', '描述用途、上传参考图或直接选中素材，让助手完成查找、比较与导入。'),
    icon: RobotOutlined,
    action: () => openAgent(),
  },
  {
    title: localeStore.ll('Review Workflow', '可追溯审核'),
    description: localeStore.ll('Automated checks, human review and resubmission stay in one traceable Flowable process.', '机器初审、人工复核与退回重提都保留在可追溯的 Flowable 流程中。'),
    icon: SafetyCertificateOutlined,
    action: () => requireLoginAndGo('/my_uploads'),
  },
])

const workflowSteps = computed(() => [
  { title: localeStore.ll('Submit', '提交'), note: localeStore.ll('Version archived', '版本与修订号归档') },
  { title: localeStore.ll('Auto Check', '机器初审'), note: localeStore.ll('Risk decides the route', '检测结果决定路径') },
  { title: localeStore.ll('Human Review', '人工复核'), note: localeStore.ll('Reviewer handles the task', '审核员处理待办') },
  { title: localeStore.ll('Resubmit', '补交与重提'), note: localeStore.ll('Each round is retained', '循环保留每轮意见') },
  { title: localeStore.ll('Publish', '发布'), note: localeStore.ll('Search and graph sync', '同步检索与图谱') },
  { title: localeStore.ll('Review', '复盘'), note: localeStore.ll('Full history available', '完整流程可追溯') },
])
const normalizeMatchRecords = (payload: any) => {
  const container = payload?.data ?? payload
  const records = Array.isArray(container) ? container : container?.records ?? container?.list ?? []
  return {
    records: (Array.isArray(records) ? records : []).map((item: any) => {
      if (item?.picture) return item as API.PictureMatchVO
      if (item?.id) return { ...item, picture: item } as API.PictureMatchVO
      return item as API.PictureMatchVO
    }),
    total: Number(container?.total ?? (Array.isArray(records) ? records.length : 0)),
  }
}

const applySearchResult = (payload: any) => {
  const normalized = normalizeMatchRecords(payload)
  const nextData: API.PictureVO[] = []
  const nextMap: Record<string, API.PictureMatchVO> = {}
  normalized.records.forEach((item) => {
    if (!item.picture?.id) return
    nextData.push(item.picture)
    nextMap[String(item.picture.id)] = item
  })
  dataList.value = nextData
  matchMap.value = nextMap
  total.value = normalized.total
}

const getTagCategoryOptions = async () => {
  try {
    const res = await listPictureTagCategoryUsingGet()
    if (res.data.code === 0 && res.data.data) {
      tagList.value = res.data.data.tagList ?? []
      categoryList.value = res.data.data.categoryList ?? []
    }
  } catch (error) {
    tagList.value = ['自然', '建筑', '海岸', '极简', '森林', '人文', '城市', '山谷', '桥梁', '河流']
    categoryList.value = ['自然', '建筑', '人文', '城市', '极简', '静物']
  }
}

const fetchData = async () => {
  loading.value = true
  try {
    const current = searchParams.current ?? 1
    const pageSize = searchParams.pageSize ?? 18
    let res: any
    if (searchMode.value === 'semantic') {
      if (!semanticQuery.value.trim()) {
        dataList.value = []
        matchMap.value = {}
        total.value = 0
        loading.value = false
        return
      }
      res = await searchSemanticUsingPost({ query: semanticQuery.value.trim(), current, pageSize })
    } else if (searchMode.value === 'similar') {
      if (!referenceFile.value) {
        dataList.value = []
        matchMap.value = {}
        total.value = 0
        loading.value = false
        return
      }
      res = await searchSimilarUsingPost(referenceFile.value, { current, pageSize, limit: pageSize })
    } else {
      res = await searchKeywordUsingPost({
        searchText: searchParams.searchText?.trim() || undefined,
        category: selectedCategory.value === 'all' ? undefined : selectedCategory.value,
        tags: selectedTags.value.length ? [...selectedTags.value] : undefined,
        current,
        pageSize,
      })
    }
    if (res.data.code === 0) {
      applySearchResult(res.data.data)
      if (!hasLoadedFeatured.value && searchMode.value === 'keyword' && current === 1) {
        featuredPictures.value = dataList.value.slice(14, 17)
        hasLoadedFeatured.value = true
      }
    } else throw new Error(res.data.message || '搜索失败')
  } catch (error) {
    dataList.value = []
    matchMap.value = {}
    total.value = 0
    console.error('首页图库加载失败', error)
    message.error(localeStore.ll('Unable to load the archive: ', '图库加载失败：') + ((error as any)?.response?.data?.message || (error as any)?.message || localeStore.ll('Please try again later', '请稍后重试')))
  } finally {
    loading.value = false
  }
}

const doSearch = () => {
  if (searchMode.value === 'semantic' && !semanticQuery.value.trim()) {
    message.warning(localeStore.ll('Describe the image you need', '请先描述想找的画面'))
    return
  }
  if (searchMode.value === 'similar' && !referenceFile.value) {
    message.warning(localeStore.ll('Choose a reference image first', '请先选择一张参考图'))
    return
  }
  searchParams.current = 1
  void fetchData()
}

const switchMode = (mode: SearchMode) => {
  if (searchMode.value === mode) return
  searchMode.value = mode
  searchParams.current = 1
  selectedCategory.value = 'all'
  selectedTags.value = []
  if (mode === 'keyword') {
    void fetchData()
  } else if (mode === 'semantic') {
    if (semanticQuery.value.trim()) void fetchData()
    else {
      dataList.value = []
      matchMap.value = {}
      total.value = 0
      loading.value = false
    }
  } else if (referenceFile.value) {
    void fetchData()
  } else {
    dataList.value = []
    matchMap.value = {}
    total.value = 0
    loading.value = false
  }
}

const selectCategory = (category: string) => {
  selectedCategory.value = category
  doSearch()
}

const toggleTag = (tag: string) => {
  selectedTags.value = selectedTags.value.includes(tag)
    ? selectedTags.value.filter((item) => item !== tag)
    : [...selectedTags.value, tag]
  doSearch()
}

const chooseReferenceFile = () => referenceFileInput.value?.click()
const onReferenceFileChange = (event: Event) => {
  const input = event.target as HTMLInputElement
  referenceFile.value = input.files?.[0]
  if (referenceFile.value) doSearch()
}

const resetFilters = () => {
  searchMode.value = 'keyword'
  selectedCategory.value = 'all'
  selectedTags.value = []
  searchParams.searchText = ''
  semanticQuery.value = ''
  referenceFile.value = undefined
  if (referenceFileInput.value) referenceFileInput.value.value = ''
  doSearch()
}

const onPageChange = (page: number) => {
  searchParams.current = page
  void fetchData()
}


const preloadHeroPictures = async () => {
  const urls = heroPictures.value.map((picture) => picture.thumbnailUrl || picture.url).filter((url): url is string => Boolean(url))
  if (!urls.length) {
    heroImagesReady.value = true
    return
  }
  const tasks = urls.map((url) => new Promise<void>((resolve) => {
    const image = new Image()
    image.onload = () => resolve()
    image.onerror = () => resolve()
    image.src = url
  }))
  await Promise.race([Promise.all(tasks), new Promise<void>((resolve) => window.setTimeout(resolve, 1800))])
  heroImagesReady.value = true
}

const scrollToGallery = () => {
  document.getElementById('discover')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

const requireLoginAndGo = (path: string) => {
  if (loginUserStore.loginUser.id) {
    router.push(path)
    return
  }
  message.info(localeStore.ll('Sign in to continue', '登录后即可继续'))
  router.push({ path: '/user/login', query: { redirect: path } })
}

const goUpload = () => {
  requireLoginAndGo('/add_picture')
}

const openAgent = () => {
  requireLoginAndGo('/agent')
}

const setupReveal = () => {
  revealObserver = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible')
          revealObserver?.unobserve(entry.target)
        }
      })
    },
    { threshold: 0.12 },
  )
  document.querySelectorAll('.ty-reveal').forEach((element) => revealObserver?.observe(element))
}

onMounted(async () => {
  await nextTick()
  window.setTimeout(() => { introReady.value = true }, 60)
  const heroPreload = preloadHeroPictures()
  await Promise.all([getTagCategoryOptions(), fetchData(), heroPreload])
  await nextTick()
  setupReveal()
})

onBeforeUnmount(() => revealObserver?.disconnect())
</script>

<style scoped>
.home-page{overflow:hidden}.hero{position:relative;min-height:100vh;padding:calc(var(--ty-header-height) + 30px) 0 0;background:var(--ty-paper)}.hero-grid{display:grid;grid-template-columns:minmax(360px,.82fr) minmax(520px,1.18fr);gap:40px;width:min(100% - var(--ty-page-x) * 2,1500px);min-height:calc(100vh - var(--ty-header-height) - 60px);margin-inline:auto}.hero-copy{display:flex;flex-direction:column;justify-content:center;padding:54px 0 34px}.hero-meta{display:flex;align-items:center;justify-content:space-between;margin-bottom:clamp(40px,7vh,88px)}.hero-code{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:11px;font-style:italic}.hero-copy h1{margin:0;font-size:clamp(48px,6vw,96px);font-weight:500;letter-spacing:-.065em;line-height:.95}.hero-copy h1 span{display:block;opacity:0;transform:translateY(45px);transition:opacity .9s cubic-bezier(.2,.7,.2,1),transform .9s cubic-bezier(.2,.7,.2,1)}.hero-copy h1 span:nth-child(1){transition-delay:.12s}.hero-copy h1 span:nth-child(2){transition-delay:.22s}.hero-copy h1 span:nth-child(3){transition-delay:.32s}.intro-ready .hero-copy h1 span{opacity:1;transform:translateY(0)}.hero-last-line{white-space:nowrap}.hero-dot{display:inline-block!important;color:var(--ty-muted)}.hero-description{max-width:600px;margin:34px 0 0;color:var(--ty-muted);font-size:14px;line-height:1.95}.hero-actions{display:flex;gap:34px;align-items:center;margin-top:38px}.text-action{display:inline-flex;align-items:center;gap:14px;padding:0 0 7px;color:var(--ty-muted);font-size:12px;font-weight:700;letter-spacing:.05em;border:0;border-bottom:1px solid var(--ty-line-strong);background:transparent;cursor:pointer;transition:color .25s ease,border-color .25s ease}.text-action span{font-size:16px;font-weight:400}.text-action:hover{color:var(--ty-ink);border-color:var(--ty-ink)}.primary-text-action{color:var(--ty-ink)}.hero-foot{display:flex;align-items:center;gap:16px;margin-top:auto;padding-top:50px;color:var(--ty-muted-light);font-size:9px;font-weight:700;letter-spacing:.16em;text-transform:uppercase}.hero-scroll-line{width:82px;height:1px;background:var(--ty-line-strong)}.hero-stage{position:relative;min-height:650px;margin:28px 0 34px;overflow:hidden;background:linear-gradient(150deg,#e8e8e8 0%,#f4f4f4 54%,#e1e1e1 100%)}.hero-stage::after{position:absolute;inset:0;background:none;content:'';opacity:0}.hero-stage-word{position:absolute;z-index:1;top:46%;left:50%;color:rgba(17,17,15,.09);font-size:clamp(90px,12vw,178px);font-weight:800;letter-spacing:-.09em;line-height:.8;transform:translate(-50%,-50%);white-space:nowrap}.hero-image{position:absolute;z-index:3;overflow:hidden;background-color:#d1d1d1;background-position:center;background-size:cover;box-shadow:0 12px 28px rgba(17,17,15,.10);opacity:0;transform:translateY(44px) scale(.94);filter:grayscale(1) contrast(.95);transition:opacity .9s ease,transform 1.1s cubic-bezier(.2,.7,.2,1),filter .5s ease}.hero-image::after{position:absolute;inset:0;background:linear-gradient(180deg,rgba(17,17,15,.08),transparent 45%,rgba(17,17,15,.2));content:''}.hero-image span{position:absolute;z-index:1;right:9px;bottom:8px;color:rgba(255,255,255,.8);font-size:8px;letter-spacing:.12em}.hero-image-1{top:11%;left:7%;width:34%;height:38%;transition-delay:.2s}.hero-image-2{top:8%;right:8%;width:28%;height:26%;transition-delay:.34s}.hero-image-3{right:6%;bottom:13%;width:39%;height:34%;transition-delay:.46s}.hero-image-4{left:9%;bottom:9%;width:25%;height:27%;transition-delay:.58s}.hero-image-5{top:39%;left:31%;width:25%;height:22%;transition-delay:.7s}.intro-ready .hero-image{opacity:1;transform:translateY(0) scale(1)}.stage-frame{display:none}.frame-a{top:20%;left:20%;width:48%;height:38%}.frame-b{right:16%;bottom:18%;width:42%;height:32%;border-style:dashed}.stage-cross{display:none}.stage-cross::before,.stage-cross::after{position:absolute;background:rgba(17,17,15,.42);content:''}.stage-cross::before{top:21px;left:0;width:44px;height:1px}.stage-cross::after{top:0;left:21px;width:1px;height:44px}.cross-a{top:10%;right:24%}.cross-b{bottom:9%;left:18%}.stage-label{position:absolute;z-index:4;color:var(--ty-muted);font-size:8px;font-weight:700;letter-spacing:.15em;text-transform:uppercase;opacity:0;transition:opacity .8s ease 1.1s}.intro-ready .stage-label{opacity:1}.label-a{top:20px;left:22px}.label-b{right:22px;bottom:20px}.stage-index{position:absolute;z-index:4;bottom:24px;left:24px;color:var(--ty-muted);font-family:var(--ty-font-serif);font-size:10px;font-style:italic;letter-spacing:.08em}.stage-illustration{position:absolute;z-index:2;right:-20px;bottom:-14px;width:56%;color:rgba(17,17,15,.42);opacity:0;transform:translateY(18px);transition:opacity 1s ease 1s,transform 1s ease 1s}.intro-ready .stage-illustration{opacity:1;transform:translateY(0)}.hero-marquee{overflow:hidden;margin-top:8px;border-top:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line)}.hero-marquee>div{display:flex;align-items:center;gap:34px;width:max-content;padding:15px 0;color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.15em;text-transform:uppercase;animation:marquee 28s linear infinite}.hero-marquee i{width:4px;height:4px;border-radius:50%;background:var(--ty-muted-light)}@keyframes marquee{to{transform:translateX(-50%)}}.intro-section{display:grid;grid-template-columns:minmax(0,1.25fr) minmax(300px,.75fr);gap:clamp(54px,9vw,150px);padding-top:var(--ty-section-y);padding-bottom:var(--ty-section-y)}.intro-number{display:none}.intro-copy h2{max-width:900px;margin:22px 0 0;font-size:clamp(32px,4.3vw,66px);font-weight:400;letter-spacing:-.055em;line-height:1.05}.intro-side{align-self:end;padding-bottom:8px}.intro-side p{margin:0;color:var(--ty-muted);font-size:13px;line-height:1.9}.intro-side a{display:inline-block;margin-top:20px;padding-bottom:5px;color:var(--ty-ink);font-size:11px;font-weight:700;border-bottom:1px solid var(--ty-ink)}.selected-section{padding-bottom:var(--ty-section-y)}.section-link{display:inline-flex;gap:8px;align-items:center;padding:0 0 5px;color:var(--ty-ink);font-size:11px;font-weight:700;border:0;border-bottom:1px solid var(--ty-ink);background:transparent;cursor:pointer}.selected-grid{display:grid;grid-template-columns:1.35fr .8fr .8fr;gap:28px;padding-top:38px}.selected-card-1{margin-top:58px}.selected-card-2{margin-top:120px}.selected-card-3{margin-top:18px}.selected-placeholder{height:440px;margin-top:38px;background:linear-gradient(110deg,var(--ty-paper-deep),var(--ty-surface),var(--ty-paper-deep))}.capability-section{padding:var(--ty-section-y) 0;color:var(--ty-surface);background:var(--ty-ink)}.capability-section :deep(.ty-kicker),.capability-section :deep(.ty-section-header p){color:rgba(242,240,235,.5)}.capability-section :deep(.ty-section-header h2){color:var(--ty-surface)}.capability-section :deep(.ty-section-header){border-bottom-color:rgba(242,240,235,.2)}.capability-list{margin-top:46px}.capability-item{display:grid;grid-template-columns:56px 46px minmax(0,1fr) 28px;align-items:center;gap:22px;padding:28px 0;border-bottom:1px solid rgba(242,240,235,.16);cursor:pointer;transition:padding .3s ease,background .3s ease}.capability-item:hover{padding-right:18px;padding-left:18px;background:rgba(242,240,235,.045)}.capability-index{color:rgba(242,240,235,.32);font-family:var(--ty-font-serif);font-size:12px;font-style:italic}.capability-icon{display:grid;width:42px;height:42px;color:rgba(242,240,235,.72);font-size:18px;border:1px solid rgba(242,240,235,.25);place-items:center}.capability-copy h3{margin:0;color:var(--ty-surface);font-size:19px;font-weight:500}.capability-copy p{max-width:720px;margin:7px 0 0;color:rgba(242,240,235,.52);font-size:12px;line-height:1.8}.capability-arrow{color:rgba(242,240,235,.48);font-size:20px}.discover-section{padding-top:var(--ty-section-y);padding-bottom:var(--ty-section-y)}.discover-anchor{position:relative;top:-140px}.result-count{align-self:end;color:var(--ty-ink);font-size:36px;font-weight:400;letter-spacing:-.05em;line-height:1}.result-count small{display:block;margin-top:5px;color:var(--ty-muted);font-size:8px;font-weight:700;letter-spacing:.15em;text-align:right}.search-panel{padding:34px 0 16px}.search-modes{display:flex;gap:28px;padding-bottom:16px}.search-modes button{padding:0 0 6px;color:var(--ty-muted);font-size:11px;font-weight:700;letter-spacing:.08em;border:0;border-bottom:1px solid transparent;background:transparent;cursor:pointer}.search-modes button.active{color:var(--ty-ink);border-color:var(--ty-ink)}.search-main{display:grid;grid-template-columns:minmax(0,1fr) auto;border-bottom:1px solid var(--ty-ink)}.search-main input{width:100%;height:64px;padding:0;color:var(--ty-ink);font-size:20px;border:0;background:transparent;outline:0}.search-main input::placeholder{color:var(--ty-muted-light)}.search-main>button{min-width:110px;color:var(--ty-ink);font-size:12px;font-weight:700;border:0;background:transparent;cursor:pointer}.search-main>button:disabled{opacity:.35;cursor:not-allowed}.search-main .similar-picker{text-align:left;border-right:1px solid var(--ty-line)}.hidden-file{display:none}.search-note{display:flex;align-items:center;justify-content:space-between;gap:18px;padding-top:12px;color:var(--ty-muted);font-size:10px}.search-note button{padding:0;color:var(--ty-ink);font-size:10px;border:0;border-bottom:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.filter-strip{display:flex;align-items:center;justify-content:space-between;gap:24px;margin-top:24px;padding:17px 0;border-top:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line)}.category-filter{display:flex;flex-wrap:wrap;gap:20px}.category-filter button{padding:0;color:var(--ty-muted);font-size:11px;border:0;background:transparent;cursor:pointer}.category-filter button.active{color:var(--ty-ink);font-weight:700}.agent-entry{display:inline-flex;align-items:center;gap:8px;padding:0;color:var(--ty-ink);font-size:11px;font-weight:700;border:0;background:transparent;cursor:pointer}.tag-filter{display:flex;flex-wrap:wrap;gap:8px;padding:18px 0}.tag-filter>span{width:50px;padding-top:4px;color:var(--ty-muted-light);font-size:8px;font-weight:700;letter-spacing:.12em}.tag-filter button{padding:4px 10px;color:var(--ty-muted);font-size:10px;border:1px solid var(--ty-line);background:transparent;cursor:pointer}.tag-filter button.active{color:var(--ty-surface);border-color:var(--ty-ink);background:var(--ty-ink)}.result-bar{display:flex;justify-content:space-between;gap:20px;padding:18px 0 26px;color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.12em;text-transform:uppercase}.pagination-row{display:flex;justify-content:flex-end;margin-top:42px}.workflow-section{padding:var(--ty-section-y) 0;background:var(--ty-paper-deep)}.workflow-inner{display:grid;grid-template-columns:minmax(320px,.8fr) minmax(520px,1.2fr);gap:80px}.workflow-copy h2{margin:22px 0 20px;font-size:clamp(38px,5vw,72px);font-weight:500;letter-spacing:-.055em;line-height:1}.workflow-copy p{max-width:470px;margin:0;color:var(--ty-muted);font-size:13px;line-height:1.9}.workflow-copy a{display:inline-block;margin-top:30px;padding-bottom:5px;color:var(--ty-ink);font-size:11px;font-weight:700;border-bottom:1px solid var(--ty-ink)}.workflow-steps{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));border-top:1px solid var(--ty-line-strong);border-left:1px solid var(--ty-line)}.workflow-step{min-height:170px;padding:24px;border-right:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line)}.workflow-step span{display:block;color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:11px;font-style:italic}.workflow-step strong{display:block;margin-top:36px;color:var(--ty-ink);font-size:16px;font-weight:500}.workflow-step small{display:block;margin-top:5px;color:var(--ty-muted);font-size:10px}.closing-section{position:relative;padding-top:var(--ty-section-y);padding-bottom:var(--ty-section-y)}.closing-line{position:absolute;top:0;left:50%;width:1px;height:64px;background:var(--ty-line-strong)}.closing-copy{text-align:center}.closing-copy h2{margin:22px auto 0;font-size:clamp(40px,5vw,76px);font-weight:500;letter-spacing:-.055em;line-height:1.05}.closing-actions{display:flex;justify-content:center;gap:34px;margin-top:36px}.ty-reveal{opacity:0;transform:translateY(28px);transition:opacity .8s cubic-bezier(.2,.7,.2,1),transform .8s cubic-bezier(.2,.7,.2,1)}.ty-reveal.is-visible{opacity:1;transform:translateY(0)}@media(max-width:1150px){.hero-grid{grid-template-columns:minmax(320px,.9fr) minmax(420px,1.1fr)}.hero-copy h1{font-size:clamp(46px,6vw,76px)}.selected-grid{grid-template-columns:1fr 1fr}.selected-card-1{grid-column:1/-1;margin-top:0;max-width:70%}.selected-card-2,.selected-card-3{margin-top:0}.intro-section{grid-template-columns:70px minmax(0,1fr)}.intro-side{grid-column:2;max-width:480px}.workflow-inner{gap:40px}}@media(max-width:900px){.hero-grid{grid-template-columns:1fr;min-height:auto}.hero-copy{padding-top:64px}.hero-stage{min-height:520px;margin-top:10px}.intro-section{grid-template-columns:1fr;gap:24px}.intro-side{grid-column:auto}.selected-card-1{max-width:100%}.workflow-inner{grid-template-columns:1fr}}@media(max-width:700px){.hero{padding-top:var(--ty-header-height)}.hero-grid{width:min(100% - 32px,1500px)}.hero-copy{padding:42px 0 20px}.hero-meta{margin-bottom:56px}.hero-copy h1{font-size:clamp(44px,13vw,68px)}.hero-description{margin-top:26px;font-size:13px}.hero-actions{gap:24px}.hero-foot{padding-top:38px}.hero-stage{min-height:400px}.hero-stage-word{font-size:100px}.hero-image-1{width:42%;height:34%}.hero-image-2{width:35%;height:23%}.hero-image-3{width:44%;height:31%}.hero-image-4{width:31%;height:23%}.hero-image-5{width:31%;height:20%}.selected-grid{grid-template-columns:1fr}.selected-card-1{max-width:100%}.capability-item{grid-template-columns:34px 38px minmax(0,1fr);gap:14px}.capability-arrow{display:none}.search-main input{font-size:16px}.filter-strip{align-items:flex-start;flex-direction:column}.tag-filter>span{width:100%}.workflow-steps{grid-template-columns:1fr}.closing-actions{align-items:center;flex-direction:column}.result-bar{flex-direction:column;gap:4px}.intro-section,.selected-section,.discover-section,.workflow-section,.closing-section{padding-top:86px;padding-bottom:86px}}
.intro-section{gap:clamp(36px,5vw,80px);align-items:end;padding-top:clamp(64px,7vw,96px);padding-bottom:clamp(46px,5vw,72px)}.intro-copy h2{max-width:800px}.intro-side{max-width:390px;margin-left:auto}.selected-section{padding-bottom:clamp(64px,7vw,108px)}.selected-grid{gap:24px;padding-top:30px}.selected-card-1{margin-top:24px}.selected-card-2{margin-top:54px}.selected-card-3{margin-top:0}.capability-section{padding:clamp(70px,8vw,112px) 0}.capability-list{margin-top:34px}.capability-item{padding:24px 0}.discover-section{padding-top:clamp(70px,7vw,104px)}.search-panel{padding-top:26px}.workflow-section{padding:clamp(64px,7vw,104px) 0}.workflow-steps{box-shadow:0 20px 50px rgba(17,17,15,.035)}.workflow-step{transition:background .3s ease,transform .3s ease}.workflow-step:hover{background:rgba(255,255,255,.46);transform:translateY(-2px)}.capability-item:focus-visible{outline:1px solid var(--ty-surface);outline-offset:-1px;background:rgba(242,240,235,.055)}.tag-filter button,.category-filter button,.search-modes button{transition:color .2s ease,border-color .2s ease,background .2s ease,transform .2s ease}.tag-filter button:hover,.category-filter button:hover,.search-modes button:hover{color:var(--ty-ink);transform:translateY(-1px)}.search-main{transition:border-color .25s ease}.search-main:focus-within{border-color:var(--ty-ink)}@media(max-width:1150px){.selected-card-1{max-width:78%}.selected-card-2{margin-top:34px}.intro-section{gap:48px}}@media(max-width:900px){.intro-side{max-width:580px;margin-left:0}.selected-card-1{max-width:100%}.selected-card-2{margin-top:0}}@media(max-width:700px){.intro-section,.selected-section,.discover-section,.workflow-section,.closing-section{padding-top:64px;padding-bottom:64px}.selected-grid{padding-top:24px}.capability-item{padding:20px 0}}
:global(html[lang='zh-CN']) .hero-copy h1{font-size:clamp(42px,5vw,78px);letter-spacing:-.055em}:global(html[lang='zh-CN']) .hero-copy h1 span{white-space:nowrap}

.hero-stage{aspect-ratio:16/10;min-height:0;align-self:center;container-type:inline-size;margin:54px 0 34px;background:linear-gradient(140deg,#ededed,#f7f7f7 58%,#e4e4e4)}
.hero-stage-word{top:50%;left:50%;z-index:10;color:rgba(17,17,15,.12);font-family:var(--ty-font-display);font-size:18cqw;font-weight:600;letter-spacing:-.1em;line-height:.72;transform:translate(-50%,-50%);opacity:0;transition:opacity .8s ease .08s}
.hero-stage-word span{display:block;margin-top:1.7cqw;color:rgba(17,17,15,.3);font-family:var(--ty-font-ui);font-size:3.1cqw;font-weight:600;letter-spacing:.22em;line-height:1.2;text-align:center}
.intro-ready .hero-stage-word{opacity:1}
.hero-image{z-index:1;opacity:0;transform:translateY(12px) scale(.97);transition:opacity .8s cubic-bezier(.2,.65,.2,1),transform .9s cubic-bezier(.2,.65,.2,1),filter .45s ease;transition-delay:var(--image-delay,0s);will-change:opacity,transform;border:1px solid rgba(17,17,15,.08);box-shadow:0 10px 22px rgba(17,17,15,.06)}
.hero-image-back{z-index:1}.hero-image-front{z-index:1}.hero-ready .hero-image{opacity:1;transform:translateY(0) scale(1)}
.hero-image{border-radius:1px}.stage-label,.stage-index{z-index:12}.stage-label{padding:4px 6px;color:var(--ty-ink-soft);background:rgba(247,247,247,.72)}.stage-index{padding:4px 6px;background:rgba(247,247,247,.72)}
@media(max-width:900px){.hero-stage{aspect-ratio:16/11;margin-top:20px}}


.hero-stage-word{color:rgba(17,17,15,.82);font-size:18.5cqw;text-shadow:0 1px 0 rgba(255,255,255,.42);transition-delay:0s}
.hero-stage-word span{color:rgba(17,17,15,.48)}
.hero-image-back-1{top:5%;left:4%;width:15%;height:24%}.hero-image-back-2{top:4%;left:39%;width:13%;height:18%}.hero-image-back-3{top:7%;right:4%;width:14%;height:16%}.hero-image-back-4{top:36%;left:1%;width:13%;height:23%}.hero-image-back-5{top:36%;right:1%;width:13%;height:23%}.hero-image-back-6{bottom:4%;left:5%;width:16%;height:17%}.hero-image-back-7{bottom:3%;left:35%;width:17%;height:18%}.hero-image-back-8{bottom:4%;right:4%;width:16%;height:20%}.hero-image-back-9{bottom:5%;left:24%;width:13%;height:18%}.hero-image-back-10{bottom:8%;right:23%;width:11%;height:15%}.hero-image-front-1{top:27%;left:24%;width:11%;height:12%}.hero-image-front-2{top:53%;left:55%;width:10%;height:12%}.hero-image-front-3{top:35%;right:12%;width:8%;height:14%}
@media(max-width:700px){.hero-stage-word{font-size:20cqw}.hero-image-back-1,.hero-image-back-2,.hero-image-back-3,.hero-image-back-4,.hero-image-back-5,.hero-image-back-6,.hero-image-back-7,.hero-image-back-8,.hero-image-back-9,.hero-image-back-10,.hero-image-front-1,.hero-image-front-2,.hero-image-front-3{width:17%;height:18%}}

</style>
