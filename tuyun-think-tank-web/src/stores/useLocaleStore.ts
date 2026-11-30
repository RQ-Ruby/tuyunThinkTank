import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

export type SiteLocale = 'en' | 'zh'

const STORAGE_KEY = 'tuyun-locale'

const entityTranslations: Record<string, string> = {
  '潮汐的边界': 'Tidal Edge',
  '荒原静水': 'Still Water',
  '城市穹顶': 'Civic Dome',
  '极简地平线': 'Quiet Horizon',
  '林间河谷': 'Forest River',
  '秋日光斑': 'Autumn Light',
  '海岸弧线': 'Coastal Arc',
  '林间晨光': 'Forest Morning',
  '山谷纵深': 'Valley Depth',
  '学院旧影': 'Old College',
  '结构之线': 'Structural Lines',
  '天空留白': 'Open Sky',
  '林间小鹿': 'Young Deer',
  '庄园与橄榄树': 'Villa & Olive',
  '海边骑行': 'Coastal Ride',
  '雪线之上': 'Above the Snowline',
  '安静的阅读': 'A Quiet Read',
  '几何秩序': 'Geometric Order',
  '山河远景': 'Long View',
  '城市夜色': 'City After Dark',
  '桥的秩序': 'Bridge Study',
  '深海蓝': 'Deep Blue',
  '创作工具': 'Working Tools',
  '湖畔暮色': 'Lakeside Dusk',
  '自然': 'Nature',
  '建筑': 'Architecture',
  '人文': 'Culture',
  '城市': 'City',
  '极简': 'Minimal',
  '静物': 'Still Life',
  '海岸': 'Coast',
  '森林': 'Forest',
  '山谷': 'Valley',
  '桥梁': 'Bridge',
  '河流': 'River',
  '留白': 'Negative Space',
  '结构': 'Structure',
  '静谧': 'Stillness',
  '交通': 'Transit',
  '光斑': 'Light',
  '公共空间': 'Public Space',
  '几何': 'Geometry',
  '动物': 'Wildlife',
  '海洋': 'Ocean',
  '微观': 'Macro',
  '摄影': 'Photography',
  '工具': 'Tools',
  '庄园': 'Villa',
  '花园': 'Garden',
  '骑行': 'Cycling',
  '雪山': 'Snow Mountain',
  '远景': 'Distance',
  '阅读': 'Reading',
  '室内': 'Interior',
  '湖泊': 'Lake',
  '暮色': 'Dusk',
  '夜色': 'Night',
  '秋季': 'Autumn',
  '晨光': 'Morning',
  '黑白': 'Monochrome',
  '历史': 'History',
  '荒野': 'Wilderness',
  '湖面': 'Lake',
  '航拍': 'Aerial',
  '学院': 'College',
  '公共图库': 'Public Archive',
  '个人空间': 'Personal Space',
  '团队空间': 'Team Space',
  '私有空间': 'Private Space',
  '管理员': 'Administrator',
  '普通用户': 'Member',
  '编辑者': 'Editor',
  '浏览者': 'Viewer',
  '已发布': 'Published',
  '待审核': 'In Review',
  '退回修改': 'Returned',
  '审核未通过': 'Rejected',
  '已同步': 'Synced',
  '同步中': 'Syncing',
  '待同步': 'Pending',
  '处理中': 'Processing',
  '失败': 'Failed',
  '待处理': 'Pending',
  '已拒绝': 'Rejected',
  '审核中': 'In Review',
  '草稿': 'Draft',
  '已通过': 'Approved',
  '主题索引': 'Theme Index',
  '运行概览': 'Overview',
  '助手治理': 'Agent Operations',
  '知识图谱': 'Knowledge Graph',
  '内容与审核': 'Content & Review',
  '空间治理': 'Workspace Governance',
  '用户与权限': 'Users & Access',
  '向量索引': 'Vector Index',
  '批量采集': 'Batch Ingest',
  '编辑素材': 'Edit Asset',
  '素材创作台': 'Asset Studio',
  '我的空间': 'My Spaces',
  '空间成员': 'Space Members',
  '我的收藏': 'Saved',
  '上传与审批': 'Uploads & Review',
  '账户概览': 'Account Overview',
  '从标签关系进入视觉主题。连续选择标签会逐步收窄范围，所有结果都会重新校验当前账号的可见权限。': 'Explore visual themes through tag relationships. Each selection narrows the result and re-checks visibility.',
  '把需要处理的审核、索引、图谱与助手异常放在同一个视角里。这里只展示真实状态与可执行入口。': 'Review queues, indexes, graph sync and assistant issues in one operational view.',
  '管理 ReAct 助手可调用的工具、权限边界与确认要求，并追踪真实执行结果。': 'Manage assistant tools, permission boundaries, confirmations and execution history.',
  '检查图片、标签与分类关系是否已同步到 Neo4j，并按单张或范围重新补齐。': 'Check whether image, tag and category relationships are synced to Neo4j.',
  '审核公共与空间素材，维护元数据，并追踪每一次 Flowable 审批流程。': 'Review public and workspace assets, maintain metadata and trace every Flowable approval.',
  '查看私有空间与团队空间的资产规模、容量上限和所有者，并在必要时代为维护。': 'Inspect private and team workspaces, capacity limits and ownership.',
  '维护账号身份、公开资料与管理员权限。角色变更会影响后台治理和空间协作范围。': 'Maintain account identity, public profiles and administrator access.',
  '检查图片的像素多模态向量状态，按单张、勾选或失败范围触发补算与重算。': 'Check multimodal vector status and reindex one image or a failed range.',
  '按关键词从外部图片源抓取素材，生成统一前缀的图片草稿。批量采集适合管理员整理公共精选库。': 'Collect external images by keyword and create a batch of draft assets.',
  '更新素材元数据、画面版本与发布状态。提交后会进入审批流程。': 'Update asset metadata, visual revision and publishing state.',
  '上传一张视觉素材，补充可检索的元数据，再决定保存为草稿或提交审核。': 'Upload an asset, add searchable metadata, then save a draft or submit for review.',
  '个人素材与团队项目被组织在同一套空间系统中。进入空间查看资产、成员、容量与最近活动。': 'Personal files and team projects share one workspace system.',
  '角色决定成员能查看、上传、编辑或管理哪些内容。成员调整会影响整个空间的协作权限。': 'Roles determine who can view, upload, edit or manage a workspace.',
  '收藏用于保留值得再次使用的素材。你可以在这里重新找到主题、作者和相似作品。': 'Keep assets worth returning to, with their themes, authors and related works.',
  '查看你上传的素材、审核状态和每一次提交版本。退回后可直接修改并重新提交。': 'Track uploaded assets, review states and every submitted version.',
  '管理公开资料，查看最近上传、收藏与所属空间。所有个人工作内容都从同一个账户入口进入。': 'Manage your public profile, recent uploads, saved assets and workspace membership.',
  '图库精选': 'Curated',
  '关键词命中': 'Keyword match',
  '新的图库对话': 'New archive conversation',
  '灵感海报工坊': 'Poster Ideas Studio',
  '轻盈插画灵感集': 'Light Illustration Archive',
  '生活美学编辑部': 'Life Aesthetics Editorial',
  '图云精选策展所': 'TUYUN Curatorial Studio',
  '图云官方素材库': 'TUYUN Official Archive',
  '山海自然图鉴': 'Mountain & Sea Field Guide',
  '现代空间灵感库': 'Modern Space Reference',
  '东方美学品牌实验室': 'Eastern Aesthetics Lab',
  '旅行者的视觉日记': 'Traveller Visual Journal',
  '星光与夜色': 'Starlight & Night',
  '植物生活志': 'Plant Life Journal',
  '城市光影档案馆': 'City Light Archive',
  '总素材': 'Total assets',
  '个人全部上传': 'All personal uploads',
  '等待人工复核': 'Waiting for review',
  '需处理': 'Needs attention',
  '退回或拒绝': 'Returned or rejected',
  '上传素材': 'Uploaded assets',
  '收藏素材': 'Saved assets',
  '已保存参考': 'Saved references',

  '账户角色': 'Account role',
  '访问范围': 'Access scope',
  '私有资产容器': 'Private asset workspace',
  '可访问管理控制台': 'Can access the admin console',
  '成员总数': 'Total members',
  '可编辑': 'Editable',
  '空间管理员': 'Workspace admins',
  '当前审核队列': 'Current review queue',
  '已登记索引记录': 'Indexed records',
  '图谱版本记录': 'Graph records',
  '成员 / 空间': 'Members / Spaces',
  '组织资产规模': 'Organisation scale',
}

function readLocale(): SiteLocale {
  if (typeof window === 'undefined') return 'en'
  return window.localStorage.getItem(STORAGE_KEY) === 'zh' ? 'zh' : 'en'
}

export const useLocaleStore = defineStore('locale', () => {
  const locale = ref<SiteLocale>(readLocale())
  const isEnglish = computed(() => locale.value === 'en')

  const syncDocumentLang = () => {
    if (typeof document !== 'undefined') document.documentElement.lang = locale.value === 'en' ? 'en' : 'zh-CN'
  }

  const setLocale = (next: SiteLocale) => {
    locale.value = next
    if (typeof window !== 'undefined') window.localStorage.setItem(STORAGE_KEY, next)
    syncDocumentLang()
  }

  const toggle = () => setLocale(locale.value === 'en' ? 'zh' : 'en')
  const ll = (english: string, chinese: string) => (locale.value === 'en' ? english : chinese)
  const entity = (value?: string | null) => {
    if (!value) return value ?? ''
    return locale.value === 'en' ? entityTranslations[value] || value : value
  }

  syncDocumentLang()

  return { locale, isEnglish, setLocale, toggle, ll, entity }
})