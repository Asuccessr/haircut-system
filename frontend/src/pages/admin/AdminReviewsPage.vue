<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'

import { getAdminReviews, hideAdminReview, showAdminReview } from '@/api'
import DataTableShell from '@/components/common/DataTableShell.vue'
import type { ReviewItem } from '@/types/models'

const rows = ref<ReviewItem[]>([])
const loading = ref(false)
const errorMessage = ref('')
const pagination = reactive({ page: 1, pageSize: 10, total: 0 })
const filters = reactive({
  keyword: '',
  serviceId: '',
  merchantId: '',
  userId: '',
  score: '',
  status: '',
  hasMedia: '',
  hasReply: '',
})

const totalPages = computed(() => Math.max(1, Math.ceil(pagination.total / pagination.pageSize)))

const columns = [
  { key: 'reviewId', label: '评价ID' },
  { key: 'serviceName', label: '服务' },
  { key: 'merchantId', label: '商家ID' },
  { key: 'userId', label: '用户ID' },
  { key: 'scoreText', label: '评分' },
  { key: 'statusText', label: '状态' },
  { key: 'createdAtText', label: '时间' },
]

function errorMessageOf(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function formatDateTime(value?: string) {
  if (!value) return '--'
  const parsed = new Date(value)
  if (Number.isNaN(parsed.getTime())) return value
  return parsed.toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}

const tableRows = computed(() =>
  rows.value.map((item) => ({
    ...item,
    serviceName: item.serviceName || `服务 #${item.serviceId}`,
    scoreText: `${item.overallScore} 星`,
    statusText: item.status === 'HIDDEN' ? '已隐藏' : '可见',
    createdAtText: formatDateTime(item.createdAt),
  })),
)

async function loadReviews(page = pagination.page) {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getAdminReviews({
      pageNum: page,
      pageSize: pagination.pageSize,
      keyword: filters.keyword || undefined,
      serviceId: filters.serviceId || undefined,
      merchantId: filters.merchantId || undefined,
      userId: filters.userId || undefined,
      score: filters.score || undefined,
      status: filters.status || undefined,
      hasMedia: filters.hasMedia === '' ? undefined : filters.hasMedia === '1',
      hasReply: filters.hasReply === '' ? undefined : filters.hasReply === 'true',
    })
    rows.value = result.items
    pagination.page = result.page
    pagination.pageSize = result.pageSize
    pagination.total = result.total
  } catch (error) {
    rows.value = []
    errorMessage.value = errorMessageOf(error, '加载评价列表失败，请稍后重试。')
    ElMessage.error(errorMessage.value)
  } finally {
    loading.value = false
  }
}

async function toggleReview(row: Record<string, unknown>, hidden: boolean) {
  const reviewId = String(row.reviewId || '')
  try {
    await ElMessageBox.confirm(
      hidden ? '确认恢复这条评价展示吗？' : '确认隐藏这条评价吗？隐藏后用户端不可见。',
      hidden ? '恢复评价' : '隐藏评价',
      {
        confirmButtonText: hidden ? '确认恢复' : '确认隐藏',
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
    if (hidden) {
      await showAdminReview(reviewId)
      ElMessage.success('评价已恢复展示')
    } else {
      await hideAdminReview(reviewId)
      ElMessage.success('评价已隐藏')
    }
    await loadReviews()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(errorMessageOf(error, '评价状态更新失败，请稍后重试。'))
  }
}

function resetFilters() {
  filters.keyword = ''
  filters.serviceId = ''
  filters.merchantId = ''
  filters.userId = ''
  filters.score = ''
  filters.status = ''
  filters.hasMedia = ''
  filters.hasReply = ''
  loadReviews(1)
}

onMounted(() => loadReviews(1))
</script>

<template>
  <section class="space-y-5">
    <article class="surface-card p-5">
      <div>
        <h2 class="text-xl font-semibold text-[color:var(--ink)]">评价治理</h2>
        <p class="mt-1 text-sm text-[color:var(--copy)]">查询全平台评价，支持隐藏违规内容或恢复展示。</p>
      </div>
      <div class="mt-4 grid gap-4 md:grid-cols-4">
        <label>
          <span class="app-label">关键词</span>
          <input v-model="filters.keyword" class="app-input" placeholder="评价内容 / 服务名">
        </label>
        <label>
          <span class="app-label">服务 ID</span>
          <input v-model="filters.serviceId" class="app-input" placeholder="服务 ID">
        </label>
        <label>
          <span class="app-label">商家 ID</span>
          <input v-model="filters.merchantId" class="app-input" placeholder="商家 ID">
        </label>
        <label>
          <span class="app-label">用户 ID</span>
          <input v-model="filters.userId" class="app-input" placeholder="用户 ID">
        </label>
        <label>
          <span class="app-label">评分</span>
          <select v-model="filters.score" class="app-select">
            <option value="">全部</option>
            <option v-for="score in [5,4,3,2,1]" :key="score" :value="String(score)">{{ score }} 星</option>
          </select>
        </label>
        <label>
          <span class="app-label">状态</span>
          <select v-model="filters.status" class="app-select">
            <option value="">全部</option>
            <option value="VISIBLE">可见</option>
            <option value="HIDDEN">已隐藏</option>
          </select>
        </label>
        <label>
          <span class="app-label">是否有图</span>
          <select v-model="filters.hasMedia" class="app-select">
            <option value="">全部</option>
            <option value="1">有图</option>
            <option value="0">无图</option>
          </select>
        </label>
        <label>
          <span class="app-label">是否回复</span>
          <select v-model="filters.hasReply" class="app-select">
            <option value="">全部</option>
            <option value="true">已回复</option>
            <option value="false">未回复</option>
          </select>
        </label>
      </div>
      <div class="mt-4 flex flex-wrap gap-3">
        <button class="primary-button" type="button" @click="loadReviews(1)">查询</button>
        <button class="secondary-button" type="button" @click="resetFilters">重置</button>
      </div>
      <p v-if="errorMessage" class="mt-3 text-sm text-[color:var(--danger)]">{{ errorMessage }}</p>
    </article>

    <DataTableShell
      title="平台评价列表"
      description="已接入 `/api/admin/reviews`、`hide`、`show`。"
      :columns="columns"
      :rows="tableRows as unknown as Array<Record<string, unknown>>"
      row-key="reviewId"
    >
      <template #actions="{ row }">
        <div class="min-w-[240px] space-y-2">
          <p class="line-clamp-3 text-sm leading-6 text-[color:var(--copy)]">{{ row.content || '暂无文字评价' }}</p>
          <div class="flex flex-wrap gap-2">
            <button
              v-if="row.status !== 'HIDDEN'"
              class="secondary-button px-3 py-2 text-xs"
              type="button"
              @click="toggleReview(row, false)"
            >
              隐藏
            </button>
            <button
              v-else
              class="primary-button px-3 py-2 text-xs"
              type="button"
              @click="toggleReview(row, true)"
            >
              恢复
            </button>
          </div>
        </div>
      </template>
      <template #toolbar>
        <div class="flex items-center gap-2 text-sm text-[color:var(--copy)]">
          <span>{{ loading ? '加载中...' : `第 ${pagination.page} / ${totalPages} 页` }}</span>
          <button class="secondary-button px-3 py-2 text-xs" type="button" :disabled="pagination.page <= 1" @click="loadReviews(pagination.page - 1)">上一页</button>
          <button class="secondary-button px-3 py-2 text-xs" type="button" :disabled="pagination.page >= totalPages" @click="loadReviews(pagination.page + 1)">下一页</button>
        </div>
      </template>
    </DataTableShell>
  </section>
</template>
