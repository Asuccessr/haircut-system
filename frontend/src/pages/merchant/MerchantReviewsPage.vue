<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'

import { getMerchantReviews, replyMerchantReview } from '@/api'
import DataTableShell from '@/components/common/DataTableShell.vue'
import type { ReviewItem } from '@/types/models'

const rows = ref<ReviewItem[]>([])
const loading = ref(false)
const errorMessage = ref('')
const pagination = reactive({ page: 1, pageSize: 10, total: 0 })
const filters = reactive({
  serviceId: '',
  score: '',
  hasReply: '',
})

const totalPages = computed(() => Math.max(1, Math.ceil(pagination.total / pagination.pageSize)))

const columns = [
  { key: 'serviceName', label: '服务' },
  { key: 'nickname', label: '用户' },
  { key: 'scoreText', label: '评分' },
  { key: 'content', label: '评价内容' },
  { key: 'replyText', label: '回复状态' },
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
    replyText: item.reply?.content ? '已回复' : '待回复',
    createdAtText: formatDateTime(item.createdAt),
  })),
)

async function loadReviews(page = pagination.page) {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getMerchantReviews({
      pageNum: page,
      pageSize: pagination.pageSize,
      serviceId: filters.serviceId || undefined,
      score: filters.score || undefined,
      hasReply: filters.hasReply === '' ? undefined : filters.hasReply === 'true',
    })
    rows.value = result.items
    pagination.page = result.page
    pagination.pageSize = result.pageSize
    pagination.total = result.total
  } catch (error) {
    rows.value = []
    errorMessage.value = errorMessageOf(error, '加载商家评价失败，请稍后重试。')
    ElMessage.error(errorMessage.value)
  } finally {
    loading.value = false
  }
}

async function submitReply(row: Record<string, unknown>) {
  const reviewId = String(row.reviewId || '')
  try {
    const { value } = await ElMessageBox.prompt('请输入回复内容', '回复评价', {
      confirmButtonText: '提交回复',
      cancelButtonText: '取消',
      inputType: 'textarea',
      inputPlaceholder: '感谢你的反馈，我们会继续优化服务体验。',
      inputValidator: (value) => {
        if (!value.trim()) return '回复内容不能为空'
        if (value.length > 500) return '回复内容不能超过 500 个字'
        return true
      },
    })
    await replyMerchantReview(reviewId, value)
    ElMessage.success('回复已提交')
    await loadReviews()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(errorMessageOf(error, '回复评价失败，请稍后重试。'))
  }
}

function resetFilters() {
  filters.serviceId = ''
  filters.score = ''
  filters.hasReply = ''
  loadReviews(1)
}

onMounted(() => loadReviews(1))
</script>

<template>
  <section class="space-y-5">
    <article class="surface-card p-5">
      <div>
        <h2 class="text-xl font-semibold text-[color:var(--ink)]">评价管理</h2>
        <p class="mt-1 text-sm text-[color:var(--copy)]">查看用户真实评价，并对未回复评价进行一次性回复。</p>
      </div>
      <div class="mt-4 grid gap-4 md:grid-cols-4">
        <label>
          <span class="app-label">服务 ID</span>
          <input v-model="filters.serviceId" class="app-input" placeholder="例如：1001">
        </label>
        <label>
          <span class="app-label">评分</span>
          <select v-model="filters.score" class="app-select">
            <option value="">全部</option>
            <option v-for="score in [5,4,3,2,1]" :key="score" :value="String(score)">{{ score }} 星</option>
          </select>
        </label>
        <label>
          <span class="app-label">回复状态</span>
          <select v-model="filters.hasReply" class="app-select">
            <option value="">全部</option>
            <option value="false">待回复</option>
            <option value="true">已回复</option>
          </select>
        </label>
        <div class="flex items-end gap-3">
          <button class="primary-button flex-1" type="button" @click="loadReviews(1)">查询</button>
          <button class="secondary-button flex-1" type="button" @click="resetFilters">重置</button>
        </div>
      </div>
      <p v-if="errorMessage" class="mt-3 text-sm text-[color:var(--danger)]">{{ errorMessage }}</p>
    </article>

    <DataTableShell
      title="评价列表"
      description="已接入 `/api/merchant/reviews` 与 `/api/merchant/reviews/{id}/reply`。"
      :columns="columns"
      :rows="tableRows as unknown as Array<Record<string, unknown>>"
      row-key="reviewId"
    >
      <template #actions="{ row }">
        <div class="flex flex-col gap-2">
          <span v-if="row.reply?.content" class="max-w-[260px] text-sm leading-6 text-[color:var(--copy)]">
            {{ row.reply.content }}
          </span>
          <button
            v-else
            class="primary-button px-3 py-2 text-xs"
            type="button"
            @click="submitReply(row)"
          >
            回复
          </button>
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
