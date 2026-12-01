<template>
  <div class="home-page" :class="{ 'intro-ready': introReady, 'hero-ready': heroImagesReady, 'is-zh': !localeStore.isEnglish }">
    <section class="hero">
      <div class="hero-grid">
        <div class="hero-copy">
          <div class="hero-meta">
            <span class="ty-kicker">TUYUN / Visual Asset Library</span>
            <span class="hero-code">TY / 001</span>
          </div>
          <h1>
            <span>{{ localeStore.ll('Every image,', '每张图片') }}</span>
            <span class="hero-last-line">{{ localeStore.ll('ready to use', '都能找到、用上') }}<span class="hero-dot">{{ localeStore.isEnglish ? '.' : '。' }}</span></span>
          </h1>
          <p class="hero-description">
            {{ localeStore.ll('Find related images by keyword or reference, keep team assets organized, and give every release a clear record. Source and usage stay with each image.', '按关键词或参考图找到相近图片，把团队素材放进清晰的空间，并让每次发布都有记录。来源与使用情况，始终和图片放在一起。') }}
          </p>
          <div class="hero-actions">
            <button class="text-action primary-text-action" @click="goExplore">
              {{ localeStore.ll('Browse public library', '浏览公共图库') }} <span>↘</span>
            </button>
            <button class="text-action" @click="goUpload">{{ localeStore.ll('Upload an image', '上传图片') }} <span>↗</span></button>
          </div>
          <div class="hero-foot">
            <span>{{ localeStore.ll('Scroll to explore', '向下了解') }}</span>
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
          <div class="stage-label label-a">SEARCH / ORGANIZE / PUBLISH</div>
          <div class="stage-label label-b">CURATED FOR VISUAL TEAMS · 2026</div>
          <div class="stage-index">01 / VISUAL ASSET LIBRARY</div>
        </div>
      </div>

      <div class="hero-marquee">
        <div>
          <span>Image library</span><i></i>
          <span>Keyword search</span><i></i>
          <span>Search by image</span><i></i>
          <span>Team spaces</span><i></i>
          <span>Review and publish</span><i></i>
          <span>Image library</span><i></i>
          <span>Keyword search</span><i></i>
          <span>Search by image</span><i></i>
        </div>
      </div>
    </section>

    <section class="intro-section ty-container">
      <div class="intro-number">01</div>
      <div class="intro-copy ty-reveal">
        <span class="ty-kicker">{{ localeStore.ll('From search to use', '从找到到使用') }}</span>
        <h2>{{ localeStore.ll('One visual library,', '一套视觉图库，') }}<br />{{ localeStore.ll('from search to publishing.', '从检索到发布。') }}</h2>
      </div>
      <div class="intro-side ty-reveal">
        <p>
          {{ localeStore.ll('Brand, marketing and content teams use TUYUN to find approved images quickly, keep project files together and track every change.', '品牌、市场与内容团队可以用图云快速找到已审核的图片，集中管理项目素材，并追踪每一次变更。') }}
          {{ localeStore.ll('Everything is organized around how the image will be used.', '所有内容都围绕图片的实际用途来组织。') }}
        </p>
        <router-link to="/about">{{ localeStore.ll('See what TUYUN can do', '查看图云的完整功能') }} <span>↗</span></router-link>
      </div>
    </section>

    <section class="selected-section ty-container">
      <TySectionHeader
        kicker="Featured images"
        :title="localeStore.ll('Featured images', '精选图片')"
        :description="localeStore.ll('A current selection for brand, editorial and campaign work.', '为品牌、编辑与传播项目挑选的近期图片。')"
      >
        <router-link class="section-link" to="/explore">{{ localeStore.ll('View all', '查看全部') }} <span>↗</span></router-link>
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
          kicker="What you can do"
          :title="localeStore.ll('Built for daily image work', '为日常图片工作而设计')"
          :description="localeStore.ll('From finding the right image to getting it approved and published.', '从找到合适的图片，到审核和发布。')"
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

    <section class="archive-gateway ty-container">
      <TySectionHeader
        kicker="Search the public library"
        :title="localeStore.ll('Choose how to search', '选择搜索方式')"
        :description="localeStore.ll('Search public images by text, describe the scene you need, or use an existing image as a reference.', '按文字查找公共图片，描述需要的画面，或用现有图片作为参考。')"
      >
        <router-link class="section-link" to="/explore">{{ localeStore.ll('Open public library', '进入公共图库') }} <span>↗</span></router-link>
      </TySectionHeader>
      <div class="archive-mode-grid">
        <router-link v-for="(mode, index) in archiveModes" :key="mode.to" :to="mode.to" class="archive-mode-card ty-reveal">
          <span class="archive-mode-index">{{ String(index + 1).padStart(2, '0') }}</span>
          <component :is="mode.icon" class="archive-mode-icon" />
          <div>
            <h3>{{ mode.title }}</h3>
            <p>{{ mode.description }}</p>
          </div>
          <span class="archive-mode-arrow">↗</span>
        </router-link>
      </div>
    </section>

    <section class="workflow-section">
      <div class="ty-container workflow-inner">
        <div class="workflow-copy ty-reveal">
          <span class="ty-kicker">{{ localeStore.ll('Review and publishing', '审核与发布') }}</span>
          <h2>{{ localeStore.ll('From upload to publish,', '从上传到发布，') }}<br />{{ localeStore.ll('every step stays visible.', '每一步都清楚可查。') }}</h2>
          <p>
            {{ localeStore.ll('Upload a new image, send it for review, handle requested changes, then publish. Authors and reviewers see the same status and history.', '上传新图片，提交审核，按意见修改，然后发布。作者与审核人看到相同的状态和完整记录。') }}
            {{ localeStore.ll('Every action stays on the same record.', '所有操作都留在同一条记录中。') }}
          </p>
          <router-link to="/my_uploads">{{ localeStore.ll('View my review tasks', '查看我的审核任务') }} <span>↗</span></router-link>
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
        <span class="ty-kicker">{{ localeStore.ll('Start here', '从这里开始') }}</span>
        <h2>{{ localeStore.ll('Start your visual library', '从一张图片开始，') }}<br />{{ localeStore.ll('with one image.', '整理你的视觉图库。') }}</h2>
      </div>
      <div class="closing-actions ty-reveal">
        <button class="text-action primary-text-action" @click="goUpload">{{ localeStore.ll('Upload an image', '上传图片') }} <span>↗</span></button>
        <button class="text-action" @click="openAgent">{{ localeStore.ll('Open image assistant', '打开图片助手') }} <span>↘</span></button>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { AppstoreOutlined, PictureOutlined, RobotOutlined, SafetyCertificateOutlined, SearchOutlined, TeamOutlined } from '@ant-design/icons-vue'
import { searchKeywordUsingPost } from '@/api/pictureController'
import GalleryCard from '@/components/gallery/GalleryCard.vue'
import TySectionHeader from '@/components/common/TySectionHeader.vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { useLoginUserStore } from '@/stores/useLoginUserStore'

const router = useRouter()
const loginUserStore = useLoginUserStore()
const localeStore = useLocaleStore()

const introReady = ref(false)
const heroImagesReady = ref(false)
const featuredPictures = ref<API.PictureVO[]>([])
let revealObserver: IntersectionObserver | undefined

const HERO_IMAGE_COUNT = 13
const HERO_BACK_IMAGE_COUNT = 10
const HERO_IMAGE_STAGGER_WINDOW_SECONDS = 2

const heroFallbackPictures = Array.from({ length: HERO_IMAGE_COUNT }, (_, index) => ({
  id: 'hero-' + (index + 1),
  url: '/gallery/' + String(index + 1).padStart(2, '0') + '.jpg',
  thumbnailUrl: '/gallery/' + String(index + 1).padStart(2, '0') + '.jpg',
})) as API.PictureVO[]
const heroPictures = ref<API.PictureVO[]>(heroFallbackPictures)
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

const archiveModes = computed(() => [
  {
    title: localeStore.ll('Keyword search', '关键词搜索'),
    description: localeStore.ll('Search by title, topic, category or a short use-case note.', '按标题、主题、分类或用途说明查找图片。'),
    icon: SearchOutlined,
    to: '/explore?mode=keyword',
  },
  {
    title: localeStore.ll('Describe a scene', '描述画面找图'),
    description: localeStore.ll('Describe what you need and get visually related images.', '描述需要的画面，找到内容与风格相近的图片。'),
    icon: PictureOutlined,
    to: '/explore?mode=semantic',
  },
  {
    title: localeStore.ll('Search with an image', '用图片找图片'),
    description: localeStore.ll('Upload a reference image to find close matches in composition, color and subject.', '上传参考图，查找构图、色彩和主体相近的图片。'),
    icon: AppstoreOutlined,
    to: '/explore?mode=similar',
  },
])

const capabilities = computed(() => [
  {
    title: localeStore.ll('Search and compare', '搜索与比较'),
    description: localeStore.ll('Find related images by keyword, description or a sample image.', '用关键词、画面描述或参考图查找相近图片。'),
    icon: SearchOutlined,
    action: () => router.push('/explore'),
  },
  {
    title: localeStore.ll('Shared workspaces', '团队空间'),
    description: localeStore.ll('Keep personal drafts and team projects separate, with clear access for each member.', '个人草稿与团队项目分开管理，每位成员都有清晰的访问权限。'),
    icon: TeamOutlined,
    action: () => requireLoginAndGo('/my_space'),
  },
  {
    title: localeStore.ll('Image assistant', '图片助手'),
    description: localeStore.ll('Describe the shot you need, compare selected images, and bring results into your workspace.', '描述需要的画面，比较已选图片，并把结果带回你的空间。'),
    icon: RobotOutlined,
    action: () => requireLoginAndGo('/agent'),
  },
  {
    title: localeStore.ll('Review and publishing', '审核与发布'),
    description: localeStore.ll('Submit, review, request changes and publish with the full history kept.', '提交、审核、修改和发布，全过程完整留痕。'),
    icon: SafetyCertificateOutlined,
    action: () => requireLoginAndGo('/my_uploads'),
  },
])

const workflowSteps = computed(() => [
  { title: localeStore.ll('Upload', '上传'), note: localeStore.ll('Keep the original file', '保留原始文件') },
  { title: localeStore.ll('Submit', '提交审核'), note: localeStore.ll('Send it to the review queue', '进入审核队列') },
  { title: localeStore.ll('Review', '内容审核'), note: localeStore.ll('Reviewer sees the full record', '审核人查看完整资料') },
  { title: localeStore.ll('Revise', '修改补充'), note: localeStore.ll('Author can resubmit', '作者修改后可重新提交') },
  { title: localeStore.ll('Publish', '发布'), note: localeStore.ll('Add it to the public library', '进入公共图库') },
  { title: localeStore.ll('History', '记录'), note: localeStore.ll('Every step is saved', '每一步都有记录') },
])

const fetchFeaturedPictures = async () => {
  try {
    const res = await searchKeywordUsingPost({ current: 1, pageSize: 6 })
    if (res.data.code !== 0) return
    const payload: any = res.data.data
    const records = Array.isArray(payload) ? payload : payload?.records ?? payload?.list ?? []
    featuredPictures.value = records
      .map((item: any) => item?.picture ?? item)
      .filter((item: any) => item?.id)
      .slice(0, 3)
  } catch (error) {
    console.error('精选作品加载失败', error)
  }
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

const goExplore = () => router.push('/explore')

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
  await Promise.all([fetchFeaturedPictures(), preloadHeroPictures()])
  await nextTick()
  setupReveal()
})

onBeforeUnmount(() => revealObserver?.disconnect())
</script>

<style scoped>
.home-page{overflow:hidden}.hero{position:relative;min-height:100vh;padding:calc(var(--ty-header-height) + 30px) 0 0;background:var(--ty-paper)}.hero-grid{display:grid;grid-template-columns:minmax(360px,.82fr) minmax(520px,1.18fr);gap:40px;width:min(100% - var(--ty-page-x) * 2,1500px);min-height:calc(100vh - var(--ty-header-height) - 60px);margin-inline:auto}.hero-copy{display:flex;flex-direction:column;justify-content:center;padding:54px 0 34px}.hero-meta{display:flex;align-items:center;justify-content:space-between;margin-bottom:clamp(40px,7vh,88px)}.hero-code{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:11px;font-style:italic}.hero-copy h1{margin:0;font-size:clamp(48px,6vw,96px);font-weight:500;letter-spacing:-.065em;line-height:.95}.hero-copy h1 span{display:block;opacity:0;transform:translateY(45px);transition:opacity .9s cubic-bezier(.2,.7,.2,1),transform .9s cubic-bezier(.2,.7,.2,1)}.hero-copy h1 span:nth-child(1){transition-delay:.12s}.hero-copy h1 span:nth-child(2){transition-delay:.22s}.hero-copy h1 span:nth-child(3){transition-delay:.32s}.intro-ready .hero-copy h1 span{opacity:1;transform:translateY(0)}.hero-last-line{white-space:nowrap}.hero-dot{display:inline-block!important;color:var(--ty-muted)}.hero-description{max-width:600px;margin:34px 0 0;color:var(--ty-muted);font-size:14px;line-height:1.95}.hero-actions{display:flex;gap:34px;align-items:center;margin-top:38px}.text-action{display:inline-flex;align-items:center;gap:14px;padding:0 0 7px;color:var(--ty-muted);font-size:12px;font-weight:700;letter-spacing:.05em;border:0;border-bottom:1px solid var(--ty-line-strong);background:transparent;cursor:pointer;transition:color .25s ease,border-color .25s ease}.text-action span{font-size:16px;font-weight:400}.text-action:hover{color:var(--ty-ink);border-color:var(--ty-ink)}.primary-text-action{color:var(--ty-ink)}.hero-foot{display:flex;align-items:center;gap:16px;margin-top:auto;padding-top:50px;color:var(--ty-muted-light);font-size:9px;font-weight:700;letter-spacing:.16em;text-transform:uppercase}.hero-scroll-line{width:82px;height:1px;background:var(--ty-line-strong)}.hero-stage{position:relative;min-height:650px;margin:28px 0 34px;overflow:hidden;background:transparent}.hero-stage::after{position:absolute;inset:0;background:none;content:'';opacity:0}.hero-stage-word{position:absolute;z-index:1;top:46%;left:50%;color:rgba(17,17,15,.09);font-size:clamp(90px,12vw,178px);font-weight:800;letter-spacing:-.09em;line-height:.8;transform:translate(-50%,-50%);white-space:nowrap}.hero-image{position:absolute;z-index:3;overflow:hidden;background-color:#d1d1d1;background-position:center;background-size:cover;border-radius:3px;box-shadow:none;clip-path:inset(0 100% 0 0);opacity:0;transform:translateY(18px) scale(.985);filter:grayscale(1) blur(8px);transition:clip-path 1.1s cubic-bezier(.2,.7,.2,1),opacity .75s ease,transform 1.1s cubic-bezier(.2,.7,.2,1),filter .9s ease}.hero-image::after{position:absolute;inset:0;background:linear-gradient(180deg,rgba(17,17,15,.08),transparent 45%,rgba(17,17,15,.2));content:''}.hero-image span{position:absolute;z-index:1;right:9px;bottom:8px;color:rgba(255,255,255,.8);font-size:8px;letter-spacing:.12em}.hero-image-1{top:11%;left:7%;width:34%;height:38%;transition-delay:.2s}.hero-image-2{top:8%;right:8%;width:28%;height:26%;transition-delay:.34s}.hero-image-3{right:6%;bottom:13%;width:39%;height:34%;transition-delay:.46s}.hero-image-4{left:9%;bottom:9%;width:25%;height:27%;transition-delay:.58s}.hero-image-5{top:39%;left:31%;width:25%;height:22%;transition-delay:.7s}.intro-ready .hero-image{clip-path:inset(0);opacity:1;transform:translateY(0) scale(1);filter:grayscale(1) blur(0)}.stage-frame{display:none}.frame-a{top:20%;left:20%;width:48%;height:38%}.frame-b{right:16%;bottom:18%;width:42%;height:32%;border-style:dashed}.stage-cross{display:none}.stage-cross::before,.stage-cross::after{position:absolute;background:rgba(17,17,15,.42);content:''}.stage-cross::before{top:21px;left:0;width:44px;height:1px}.stage-cross::after{top:0;left:21px;width:1px;height:44px}.cross-a{top:10%;right:24%}.cross-b{bottom:9%;left:18%}.stage-label{position:absolute;z-index:4;color:var(--ty-muted);font-size:8px;font-weight:700;letter-spacing:.15em;text-transform:uppercase;opacity:0;transition:opacity .8s ease 1.1s}.intro-ready .stage-label{opacity:1}.label-a{top:20px;left:22px}.label-b{right:22px;bottom:20px}.stage-index{position:absolute;z-index:4;bottom:24px;left:24px;color:var(--ty-muted);font-family:var(--ty-font-serif);font-size:10px;font-style:italic;letter-spacing:.08em}.stage-illustration{position:absolute;z-index:2;right:-20px;bottom:-14px;width:56%;color:rgba(17,17,15,.42);opacity:0;transform:translateY(18px);transition:opacity 1s ease 1s,transform 1s ease 1s}.intro-ready .stage-illustration{opacity:1;transform:translateY(0)}.hero-marquee{overflow:hidden;margin-top:8px;border-top:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line)}.hero-marquee>div{display:flex;align-items:center;gap:34px;width:max-content;padding:15px 0;color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.15em;text-transform:uppercase;animation:marquee 28s linear infinite}.hero-marquee i{width:4px;height:4px;border-radius:50%;background:var(--ty-muted-light)}@keyframes marquee{to{transform:translateX(-50%)}}.intro-section{display:grid;grid-template-columns:minmax(0,1.25fr) minmax(300px,.75fr);gap:clamp(54px,9vw,150px);padding-top:var(--ty-section-y);padding-bottom:var(--ty-section-y)}.intro-number{display:none}.intro-copy h2{max-width:900px;margin:22px 0 0;font-size:clamp(32px,4.3vw,66px);font-weight:400;letter-spacing:-.055em;line-height:1.05}.intro-side{align-self:end;padding-bottom:8px}.intro-side p{margin:0;color:var(--ty-muted);font-size:13px;line-height:1.9}.intro-side a{display:inline-block;margin-top:20px;padding-bottom:5px;color:var(--ty-ink);font-size:11px;font-weight:700;border-bottom:1px solid var(--ty-ink)}.selected-section{padding-bottom:var(--ty-section-y)}.section-link{display:inline-flex;gap:8px;align-items:center;padding:0 0 5px;color:var(--ty-ink);font-size:11px;font-weight:700;border:0;border-bottom:1px solid var(--ty-ink);background:transparent;cursor:pointer}.selected-grid{display:grid;grid-template-columns:1.35fr .8fr .8fr;gap:28px;padding-top:38px}.selected-card-1{margin-top:58px}.selected-card-2{margin-top:120px}.selected-card-3{margin-top:18px}.selected-placeholder{height:440px;margin-top:38px;background:linear-gradient(110deg,var(--ty-paper-deep),var(--ty-surface),var(--ty-paper-deep))}.capability-section{padding:var(--ty-section-y) 0;color:var(--ty-surface);background:var(--ty-ink)}.capability-section :deep(.ty-kicker),.capability-section :deep(.ty-section-header p){color:rgba(242,240,235,.5)}.capability-section :deep(.ty-section-header h2){color:var(--ty-surface)}.capability-section :deep(.ty-section-header){border-bottom-color:rgba(242,240,235,.2)}.capability-list{margin-top:46px}.capability-item{display:grid;grid-template-columns:56px 46px minmax(0,1fr) 28px;align-items:center;gap:22px;padding:28px 0;border-bottom:1px solid rgba(242,240,235,.16);cursor:pointer;transition:padding .3s ease,background .3s ease}.capability-item:hover{padding-right:18px;padding-left:18px;background:rgba(242,240,235,.045)}.capability-index{color:rgba(242,240,235,.32);font-family:var(--ty-font-serif);font-size:12px;font-style:italic}.capability-icon{display:grid;width:42px;height:42px;color:rgba(242,240,235,.72);font-size:18px;border:1px solid rgba(242,240,235,.25);place-items:center}.capability-copy h3{margin:0;color:var(--ty-surface);font-size:19px;font-weight:500}.capability-copy p{max-width:720px;margin:7px 0 0;color:rgba(242,240,235,.52);font-size:12px;line-height:1.8}.capability-arrow{color:rgba(242,240,235,.48);font-size:20px}.discover-section{padding-top:var(--ty-section-y);padding-bottom:var(--ty-section-y)}.discover-anchor{position:relative;top:-140px}.result-count{align-self:end;color:var(--ty-ink);font-size:36px;font-weight:400;letter-spacing:-.05em;line-height:1}.result-count small{display:block;margin-top:5px;color:var(--ty-muted);font-size:8px;font-weight:700;letter-spacing:.15em;text-align:right}.search-panel{padding:34px 0 16px}.search-modes{display:flex;gap:28px;padding-bottom:16px}.search-modes button{padding:0 0 6px;color:var(--ty-muted);font-size:11px;font-weight:700;letter-spacing:.08em;border:0;border-bottom:1px solid transparent;background:transparent;cursor:pointer}.search-modes button.active{color:var(--ty-ink);border-color:var(--ty-ink)}.search-main{display:grid;grid-template-columns:minmax(0,1fr) auto;border-bottom:1px solid var(--ty-ink)}.search-main input{width:100%;height:64px;padding:0;color:var(--ty-ink);font-size:20px;border:0;background:transparent;outline:0}.search-main input::placeholder{color:var(--ty-muted-light)}.search-main>button{min-width:110px;color:var(--ty-ink);font-size:12px;font-weight:700;border:0;background:transparent;cursor:pointer}.search-main>button:disabled{opacity:.35;cursor:not-allowed}.search-main .similar-picker{text-align:left;border-right:1px solid var(--ty-line)}.hidden-file{display:none}.search-note{display:flex;align-items:center;justify-content:space-between;gap:18px;padding-top:12px;color:var(--ty-muted);font-size:10px}.search-note button{padding:0;color:var(--ty-ink);font-size:10px;border:0;border-bottom:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.filter-strip{display:flex;align-items:center;justify-content:space-between;gap:24px;margin-top:24px;padding:17px 0;border-top:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line)}.category-filter{display:flex;flex-wrap:wrap;gap:20px}.category-filter button{padding:0;color:var(--ty-muted);font-size:11px;border:0;background:transparent;cursor:pointer}.category-filter button.active{color:var(--ty-ink);font-weight:700}.agent-entry{display:inline-flex;align-items:center;gap:8px;padding:0;color:var(--ty-ink);font-size:11px;font-weight:700;border:0;background:transparent;cursor:pointer}.tag-filter{display:flex;flex-wrap:wrap;gap:8px;padding:18px 0}.tag-filter>span{width:50px;padding-top:4px;color:var(--ty-muted-light);font-size:8px;font-weight:700;letter-spacing:.12em}.tag-filter button{padding:4px 10px;color:var(--ty-muted);font-size:10px;border:1px solid var(--ty-line);background:transparent;cursor:pointer}.tag-filter button.active{color:var(--ty-surface);border-color:var(--ty-ink);background:var(--ty-ink)}.result-bar{display:flex;justify-content:space-between;gap:20px;padding:18px 0 26px;color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.12em;text-transform:uppercase}.pagination-row{display:flex;justify-content:flex-end;margin-top:42px}.workflow-section{padding:var(--ty-section-y) 0;background:var(--ty-paper-deep)}.workflow-inner{display:grid;grid-template-columns:minmax(320px,.8fr) minmax(520px,1.2fr);gap:80px}.workflow-copy h2{margin:22px 0 20px;font-size:clamp(38px,5vw,72px);font-weight:500;letter-spacing:-.055em;line-height:1}.workflow-copy p{max-width:470px;margin:0;color:var(--ty-muted);font-size:13px;line-height:1.9}.workflow-copy a{display:inline-block;margin-top:30px;padding-bottom:5px;color:var(--ty-ink);font-size:11px;font-weight:700;border-bottom:1px solid var(--ty-ink)}.workflow-steps{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));border-top:1px solid var(--ty-line-strong);border-left:1px solid var(--ty-line)}.workflow-step{min-height:170px;padding:24px;border-right:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line)}.workflow-step span{display:block;color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:11px;font-style:italic}.workflow-step strong{display:block;margin-top:36px;color:var(--ty-ink);font-size:16px;font-weight:500}.workflow-step small{display:block;margin-top:5px;color:var(--ty-muted);font-size:10px}.closing-section{position:relative;padding-top:var(--ty-section-y);padding-bottom:var(--ty-section-y)}.closing-line{position:absolute;top:0;left:50%;width:1px;height:64px;background:var(--ty-line-strong)}.closing-copy{text-align:center}.closing-copy h2{margin:22px auto 0;font-size:clamp(40px,5vw,76px);font-weight:500;letter-spacing:-.055em;line-height:1.05}.closing-actions{display:flex;justify-content:center;gap:34px;margin-top:36px}.ty-reveal{opacity:0;transform:translateY(28px);transition:opacity .8s cubic-bezier(.2,.7,.2,1),transform .8s cubic-bezier(.2,.7,.2,1)}.ty-reveal.is-visible{opacity:1;transform:translateY(0)}@media(max-width:1150px){.hero-grid{grid-template-columns:minmax(320px,.9fr) minmax(420px,1.1fr)}.hero-copy h1{font-size:clamp(46px,6vw,76px)}.selected-grid{grid-template-columns:1fr 1fr}.selected-card-1{grid-column:1/-1;margin-top:0;max-width:70%}.selected-card-2,.selected-card-3{margin-top:0}.intro-section{grid-template-columns:70px minmax(0,1fr)}.intro-side{grid-column:2;max-width:480px}.workflow-inner{gap:40px}}@media(max-width:900px){.hero-grid{grid-template-columns:1fr;min-height:auto}.hero-copy{padding-top:64px}.hero-stage{min-height:520px;margin-top:10px}.intro-section{grid-template-columns:1fr;gap:24px}.intro-side{grid-column:auto}.selected-card-1{max-width:100%}.workflow-inner{grid-template-columns:1fr}}@media(max-width:700px){.hero{padding-top:var(--ty-header-height)}.hero-grid{width:min(100% - 32px,1500px)}.hero-copy{padding:42px 0 20px}.hero-meta{margin-bottom:56px}.hero-copy h1{font-size:clamp(44px,13vw,68px)}.hero-description{margin-top:26px;font-size:13px}.hero-actions{gap:24px}.hero-foot{padding-top:38px}.hero-stage{min-height:400px}.hero-stage-word{font-size:100px}.hero-image-1{width:42%;height:34%}.hero-image-2{width:35%;height:23%}.hero-image-3{width:44%;height:31%}.hero-image-4{width:31%;height:23%}.hero-image-5{width:31%;height:20%}.selected-grid{grid-template-columns:1fr}.selected-card-1{max-width:100%}.capability-item{grid-template-columns:34px 38px minmax(0,1fr);gap:14px}.capability-arrow{display:none}.search-main input{font-size:16px}.filter-strip{align-items:flex-start;flex-direction:column}.tag-filter>span{width:100%}.workflow-steps{grid-template-columns:1fr}.closing-actions{align-items:center;flex-direction:column}.result-bar{flex-direction:column;gap:4px}.intro-section,.selected-section,.discover-section,.workflow-section,.closing-section{padding-top:86px;padding-bottom:86px}}
.intro-section{gap:clamp(36px,5vw,80px);align-items:end;padding-top:clamp(64px,7vw,96px);padding-bottom:clamp(46px,5vw,72px)}.intro-copy h2{max-width:800px}.intro-side{max-width:390px;margin-left:auto}.selected-section{padding-bottom:clamp(64px,7vw,108px)}.selected-grid{gap:24px;padding-top:30px}.selected-card-1{margin-top:24px}.selected-card-2{margin-top:54px}.selected-card-3{margin-top:0}.capability-section{padding:clamp(70px,8vw,112px) 0}.capability-list{margin-top:34px}.capability-item{padding:24px 0}.discover-section{padding-top:clamp(70px,7vw,104px)}.search-panel{padding-top:26px}.workflow-section{padding:clamp(64px,7vw,104px) 0}.workflow-steps{box-shadow:0 20px 50px rgba(17,17,15,.035)}.workflow-step{transition:background .3s ease,transform .3s ease}.workflow-step:hover{background:rgba(255,255,255,.46);transform:translateY(-2px)}.capability-item:focus-visible{outline:1px solid var(--ty-surface);outline-offset:-1px;background:rgba(242,240,235,.055)}.tag-filter button,.category-filter button,.search-modes button{transition:color .2s ease,border-color .2s ease,background .2s ease,transform .2s ease}.tag-filter button:hover,.category-filter button:hover,.search-modes button:hover{color:var(--ty-ink);transform:translateY(-1px)}.search-main{transition:border-color .25s ease}.search-main:focus-within{border-color:var(--ty-ink)}@media(max-width:1150px){.selected-card-1{max-width:78%}.selected-card-2{margin-top:34px}.intro-section{gap:48px}}@media(max-width:900px){.intro-side{max-width:580px;margin-left:0}.selected-card-1{max-width:100%}.selected-card-2{margin-top:0}}@media(max-width:700px){.intro-section,.selected-section,.discover-section,.workflow-section,.closing-section{padding-top:64px;padding-bottom:64px}.selected-grid{padding-top:24px}.capability-item{padding:20px 0}}
:global(html[lang='zh-CN'] .hero-copy h1){font-size:clamp(42px,5vw,78px);letter-spacing:-.04em}:global(html[lang='zh-CN'] .hero-copy h1 span){white-space:nowrap}

.hero-stage{aspect-ratio:16/10;min-height:0;align-self:center;container-type:inline-size;margin:54px 0 34px;background:transparent}
.hero-stage-word{top:50%;left:50%;z-index:10;color:rgba(17,17,15,.12);font-family:var(--ty-font-display);font-size:18cqw;font-weight:600;letter-spacing:-.1em;line-height:.72;transform:translate(-50%,-50%);opacity:0;transition:opacity .8s ease .08s}
.hero-stage-word span{display:block;margin-top:1.7cqw;color:rgba(17,17,15,.3);font-family:var(--ty-font-ui);font-size:3.1cqw;font-weight:600;letter-spacing:.22em;line-height:1.2;text-align:center}
.intro-ready .hero-stage-word{opacity:1}
.hero-image{z-index:1;opacity:0;transform:translateY(12px) scale(.97);clip-path:inset(0 100% 0 0);transition:clip-path 1.1s cubic-bezier(.2,.65,.2,1),opacity .8s cubic-bezier(.2,.65,.2,1),transform .9s cubic-bezier(.2,.65,.2,1),filter .45s ease;transition-delay:var(--image-delay,0s);will-change:clip-path,opacity,transform,filter;border:0;box-shadow:none;filter:grayscale(1) blur(8px)}
.hero-image-back{z-index:1}.hero-image-front{z-index:1}.hero-ready .hero-image{clip-path:inset(0);opacity:1;transform:translateY(0) scale(1);filter:grayscale(1) blur(0)}
.hero-image{border-radius:1px}.stage-label,.stage-index{z-index:12}.stage-label{padding:4px 6px;color:var(--ty-ink-soft);background:rgba(247,247,247,.72)}.stage-index{padding:4px 6px;background:rgba(247,247,247,.72)}
@media(max-width:900px){.hero-stage{aspect-ratio:16/11;margin-top:20px}}


.hero-stage-word{color:rgba(17,17,15,.82);font-size:18.5cqw;text-shadow:0 1px 0 rgba(255,255,255,.42);transition-delay:0s}
.hero-stage-word span{color:rgba(17,17,15,.48)}
.hero-image-back-1{top:5%;left:4%;width:15%;height:24%}.hero-image-back-2{top:4%;left:39%;width:13%;height:18%}.hero-image-back-3{top:7%;right:4%;width:14%;height:16%}.hero-image-back-4{top:36%;left:1%;width:13%;height:23%}.hero-image-back-5{top:36%;right:1%;width:13%;height:23%}.hero-image-back-6{bottom:4%;left:5%;width:16%;height:17%}.hero-image-back-7{bottom:3%;left:35%;width:17%;height:18%}.hero-image-back-8{bottom:4%;right:4%;width:16%;height:20%}.hero-image-back-9{bottom:5%;left:24%;width:13%;height:18%}.hero-image-back-10{bottom:8%;right:23%;width:11%;height:15%}.hero-image-front-1{top:27%;left:24%;width:11%;height:12%}.hero-image-front-2{top:53%;left:55%;width:10%;height:12%}.hero-image-front-3{top:35%;right:12%;width:8%;height:14%}
@media(max-width:700px){.hero-stage-word{font-size:20cqw}.hero-image-back-1,.hero-image-back-2,.hero-image-back-3,.hero-image-back-4,.hero-image-back-5,.hero-image-back-6,.hero-image-back-7,.hero-image-back-8,.hero-image-back-9,.hero-image-back-10,.hero-image-front-1,.hero-image-front-2,.hero-image-front-3{width:17%;height:18%}}


.archive-gateway{padding-top:clamp(70px,7vw,104px);padding-bottom:clamp(70px,7vw,108px)}.archive-mode-grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));margin-top:28px;border-top:1px solid var(--ty-line-strong);border-left:1px solid var(--ty-line)}.archive-mode-card{position:relative;display:grid;grid-template-columns:38px minmax(0,1fr);gap:7px 16px;min-height:210px;padding:22px;border-right:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line);transition:background .25s ease,transform .25s ease}.archive-mode-card:hover{background:var(--ty-surface);transform:translateY(-2px)}.archive-mode-index{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:10px;font-style:italic}.archive-mode-icon{width:18px;height:18px;color:var(--ty-muted)}.archive-mode-card>div{grid-column:2;min-width:0}.archive-mode-card h3{margin:34px 0 8px;font-size:24px;font-weight:500;letter-spacing:-.04em}.archive-mode-card p{max-width:250px;margin:0;color:var(--ty-muted);font-size:11px;line-height:1.75}.archive-mode-arrow{position:absolute;right:18px;bottom:16px;color:var(--ty-muted);font-size:18px}@media(max-width:900px){.archive-mode-grid{grid-template-columns:1fr}.archive-mode-card{min-height:150px}.archive-mode-card h3{margin-top:20px}.archive-gateway{padding-top:62px;padding-bottom:72px}}
.home-page.is-zh .hero-copy h1{font-size:clamp(38px,4.2vw,56px);font-weight:400;letter-spacing:.01em;line-height:1.18}
.home-page.is-zh .hero-copy h1 span{padding-bottom:.04em}
.home-page.is-zh .hero-last-line{white-space:nowrap}
.home-page.is-zh .hero-description{max-width:590px;font-size:13px;line-height:1.95;letter-spacing:.01em}
.home-page.is-zh .hero-meta{margin-bottom:clamp(32px,6vh,72px)}

/* Production typography and layout guards */
.home-page .hero-copy h1{font-size:clamp(42px,5vw,78px);line-height:1;letter-spacing:-.05em}
.home-page .hero-copy h1>span{white-space:nowrap}
.home-page .hero-meta{margin-bottom:clamp(28px,4.5vh,56px)}
.home-page .hero-description{margin-top:24px;line-height:1.85;text-wrap:pretty}
.home-page .hero-actions{margin-top:28px}
.home-page.is-zh .hero-copy h1{font-family:var(--ty-font-ui);font-size:clamp(38px,4.2vw,56px);font-weight:400;letter-spacing:.01em;line-height:1.18;font-kerning:normal}
.home-page.is-zh .hero-copy h1>span{display:block;padding-bottom:.06em;white-space:nowrap}
.home-page.is-zh .hero-copy h1 .hero-dot{display:inline-block!important;padding:0}
.home-page.is-zh .hero-description,.home-page.is-zh :deep(.ty-section-header p),.home-page.is-zh .intro-side p,.home-page.is-zh .workflow-copy p{word-break:keep-all;text-wrap:pretty}
.home-page :deep(.ty-section-header h2){font-size:clamp(28px,3.3vw,46px);letter-spacing:-.035em;line-height:1.1;text-wrap:balance}
.home-page.is-zh :deep(.ty-section-header h2){font-size:clamp(26px,3vw,40px);letter-spacing:0;line-height:1.2;word-break:keep-all}
.home-page .intro-copy h2{font-size:clamp(30px,3.8vw,56px);letter-spacing:-.045em;line-height:1.08}
.home-page .workflow-copy h2,.home-page .closing-copy h2{font-size:clamp(32px,4vw,56px);letter-spacing:-.045em;line-height:1.08}
.home-page.is-zh .intro-copy h2,.home-page.is-zh .workflow-copy h2,.home-page.is-zh .closing-copy h2{font-size:clamp(28px,3.4vw,46px);letter-spacing:0;line-height:1.2;word-break:keep-all}
.home-page.is-zh .intro-side a,.home-page.is-zh .workflow-copy a{letter-spacing:0}
.home-page .stage-index,.home-page .label-b{bottom:8px}
@media(max-width:1150px){
  .home-page.is-zh .hero-copy h1{font-size:clamp(36px,4.5vw,52px)}
}
@media(max-width:700px){
  .home-page .hero-copy h1{font-size:clamp(40px,11.5vw,58px)}
  .home-page.is-zh .hero-copy h1{font-size:clamp(34px,10vw,46px)}
  .home-page .hero-meta{margin-bottom:34px}
  .home-page .hero-actions{margin-top:24px;gap:22px;flex-wrap:wrap}
}
</style>
