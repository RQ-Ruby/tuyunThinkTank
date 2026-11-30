<template>
  <div class="batch-page ty-page ty-container">
    <TyPageHeader
      kicker="Batch ingest"
      :title="localeStore.ll('Batch Ingest', '批量采集')"
      :description="localeStore.ll('Collect images by keyword, create a consistent draft prefix and review every item before publishing.', '按关键词从外部图片源抓取素材，生成统一前缀的图片草稿。批量采集适合管理员整理公共精选库。')"
      aside="Administrator tool"
    >
      <template #aside><router-link class="back-link" to="/admin/pictureManage">{{ localeStore.ll('Back to content', '返回内容管理') }} ↗</router-link></template>
    </TyPageHeader>

    <div class="batch-layout">
      <section class="batch-brief">
        <span class="big-index">01</span>
        <div><span class="ty-kicker">{{ localeStore.ll('Before you start', '开始之前') }}</span><h2>{{ localeStore.ll('Start with a clear subject.', '先确定清晰的主题。') }}</h2><p>{{ localeStore.ll('Set a precise keyword and a small batch size. Every imported image still needs metadata and review.', '先确定清晰的主题词与数量。系统会按关键词抓取图片并创建草稿，后续仍需补充元数据、审核与发布。') }}</p></div>
        <div class="batch-process">
          <div><span>01</span><strong>{{ localeStore.ll('Set the subject', '设置主题') }}</strong><small>{{ localeStore.ll('Use a precise image keyword', '输入明确的图片搜索词') }}</small></div>
          <div><span>02</span><strong>{{ localeStore.ll('Limit the batch', '限定数量') }}</strong><small>{{ localeStore.ll('Avoid a large low-quality batch', '避免一次创建过多低质量素材') }}</small></div>
          <div><span>03</span><strong>{{ localeStore.ll('Review later', '进入审核') }}</strong><small>{{ localeStore.ll('Complete metadata before submitting', '草稿补充信息后再提交') }}</small></div>
        </div>
      </section>

      <section class="batch-form-panel">
        <div class="panel-head"><div><span class="ty-kicker">Batch parameters</span><h2>{{ localeStore.ll('Batch Parameters', '采集参数') }}</h2></div><span>02</span></div>
        <a-form layout="vertical" :model="pictureFBatchData" @finish="handleSubmit">
          <a-form-item :label="localeStore.ll('Subject keyword', '主题关键词')" name="searchText" :rules="[{ required: true, message: localeStore.ll('Enter a subject keyword', '请输入主题关键词') }]">
            <a-input v-model:value="pictureFBatchData.searchText" size="large" :placeholder="localeStore.ll('e.g. autumn forest, city at night, brand negative space', '例如：秋天森林、城市夜景、品牌留白')" />
          </a-form-item>
          <a-form-item :label="localeStore.ll('Batch size', '抓取数量')" name="count">
            <a-input-number v-model:value="pictureFBatchData.count" :min="1" :max="30" size="large" style="width:100%" />
            <template #extra>{{ localeStore.ll('Start with 5–10 images and check quality before expanding.', '建议先抓取 5–10 张，确认来源质量后再扩大范围。') }}</template>
          </a-form-item>
          <a-form-item :label="localeStore.ll('Name prefix', '统一名称前缀')" name="picName">
            <a-input v-model:value="pictureFBatchData.picName" size="large" :placeholder="localeStore.ll('e.g. Autumn Forest', '例如：秋日森林')" />
          </a-form-item>
          <div class="batch-submit-row">
            <span>{{ localeStore.ll('Up to 30 images per batch', '最多 30 张 / 次') }}</span>
            <button type="submit" :disabled="loading">{{ loading ? localeStore.ll('Collecting…', '采集中…') : localeStore.ll('Start batch ingest', '开始批量采集') }} <b>→</b></button>
          </div>
        </a-form>
        <div class="batch-warning"><span>QUALITY NOTE</span><p>{{ localeStore.ll('Duplicate subjects, missing source information and low-resolution images increase review cost. Check each draft afterwards.', '重复主题、无来源信息和低分辨率图片会增加后续审核成本。批量完成后请在内容管理页逐项检查。') }}</p></div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { doPictureBatchUsingPost } from '@/api/pictureController'

const router = useRouter()
const localeStore = useLocaleStore()
const pictureFBatchData = reactive<API.PictureByBatchRequest>({ searchText: '', count: 10, picName: '' })
const loading = ref(false)

const handleSubmit = async () => {
  loading.value = true
  try {
    const res = await doPictureBatchUsingPost({ ...pictureFBatchData })
    if (res.data.code === 0) {
      message.success(localeStore.ll('Created ', '已创建 ') + (res.data.data || 0) + localeStore.ll(' draft images', ' 张图片草稿'))
      await router.push('/admin/pictureManage')
    } else message.error(res.data.message)
  } catch (error: any) {
    message.error(localeStore.ll('Batch ingest failed: ', '批量采集失败：') + (error?.message || localeStore.ll('Please try again later', '请稍后重试')))
  } finally { loading.value = false }
}
</script>

<style scoped>
.back-link{display:inline-flex;padding-bottom:5px;color:var(--ty-ink);font-size:10px;font-weight:700;border-bottom:1px solid var(--ty-ink)}.batch-layout{display:grid;grid-template-columns:minmax(0,1fr) minmax(360px,.7fr);gap:90px;padding-top:54px}.batch-brief{display:grid;grid-template-columns:48px minmax(0,1fr);gap:18px;align-content:start}.big-index{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:11px;font-style:italic}.batch-brief h2{max-width:620px;margin:14px 0 12px;font-size:clamp(38px,4vw,64px);font-weight:500;letter-spacing:-.055em;line-height:1.02}.batch-brief p{max-width:620px;margin:0;color:var(--ty-muted);font-size:12px;line-height:1.9}.batch-process{grid-column:2;display:grid;grid-template-columns:repeat(3,minmax(0,1fr));margin-top:42px;border-top:1px solid var(--ty-line);border-left:1px solid var(--ty-line)}.batch-process>div{min-height:138px;padding:18px;border-right:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line)}.batch-process span{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:9px;font-style:italic}.batch-process strong{display:block;margin-top:28px;font-size:12px;font-weight:600}.batch-process small{display:block;margin-top:5px;color:var(--ty-muted);font-size:9px;line-height:1.6}.batch-form-panel{padding:26px;border:1px solid var(--ty-line);background:var(--ty-surface)}.panel-head{display:flex;justify-content:space-between;gap:20px;padding-bottom:20px;border-bottom:1px solid var(--ty-line-strong)}.panel-head h2{margin:12px 0 0;font-size:34px;font-weight:500;letter-spacing:-.05em}.panel-head>span{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:10px;font-style:italic}.batch-form-panel :deep(.ant-form){margin-top:26px}.batch-form-panel :deep(.ant-input),.batch-form-panel :deep(.ant-input-number){border:0!important;border-bottom:1px solid var(--ty-line-strong)!important;border-radius:0!important;background:transparent!important}.batch-submit-row{display:flex;align-items:center;justify-content:space-between;gap:20px;margin-top:30px;padding-top:18px;border-top:1px solid var(--ty-line)}.batch-submit-row span{color:var(--ty-muted);font-size:9px}.batch-submit-row button{display:flex;align-items:center;gap:14px;height:46px;padding:0 16px;color:var(--ty-surface);font-size:10px;font-weight:700;border:1px solid var(--ty-ink);background:var(--ty-ink);cursor:pointer}.batch-submit-row button:disabled{opacity:.6}.batch-submit-row b{font-size:18px;font-weight:400}.batch-warning{margin-top:24px;padding-top:17px;border-top:1px solid var(--ty-line)}.batch-warning span{color:var(--ty-muted-light);font-size:8px;font-weight:700;letter-spacing:.12em}.batch-warning p{margin:8px 0 0;color:var(--ty-muted);font-size:9px;line-height:1.7}@media(max-width:950px){.batch-layout{grid-template-columns:1fr;gap:48px}}@media(max-width:600px){.batch-process{grid-template-columns:1fr}.batch-brief{grid-template-columns:1fr}.batch-process{grid-column:auto}}
</style>
