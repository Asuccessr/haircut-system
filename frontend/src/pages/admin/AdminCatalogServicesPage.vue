<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { onMounted, reactive, ref, watch } from 'vue'

import DataTableShell from '@/components/common/DataTableShell.vue'
import { useDashboardStore } from '@/stores/dashboard'

const dashboardStore = useDashboardStore()

const filters = reactive({
  keyword: '',
  auditStatus: '',
  publishStatus: '',
  merchantId: '',
})

const remarkDrafts = ref<Record<string, string>>({})
const submittingId = ref('')

const columns = [
  { key: 'serviceName', label: '服务名称' },
  { key: 'merchantId', label: '商户ID' },
  { key: 'categoryName', label: '分类' },
  { key: 'price', label: '价格', formatter: (row: Record<string, unknown>) => `¥${row.price}` },
  { key: 'duration', label: '时长', formatter: (row: Record<string, unknown>) => `${row.duration} 分钟` },
  { key: 'auditStatus', label: '审核状态', formatter: (row: Record<string, unknown>) => mapAuditStatus(String(row.auditStatus || '')) },
  { key: 'publishStatus', label: '发布状态', formatter: (row: Record<string, unknown>) => mapPublishStatus(String(row.publishStatus || '')) },
]

function errorMessageOf(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function mapAuditStatus(status: string) {
  if (status === 'APPROVED') {
    return '审核通过'
  }
  if (status === 'REJECTED') {
    return '审核驳回'
  }
  return '待审核'
}

function mapPublishStatus(status: string) {
  if (status === 'PUBLISHED') {
    return '已上架'
  }
  if (status === 'OFFLINE') {
    return '已下架'
  }
  return '草稿'
}

async function loadList(pageNum = 1) {
  try {
    await dashboardStore.loadAdminCatalogServiceList({
      pageNum,
      pageSize: dashboardStore.adminCatalogPagination.pageSize,
      keyword: filters.keyword,
      auditStatus: filters.auditStatus,
      publishStatus: filters.publishStatus,
      merchantId: filters.merchantId,
    })
  } catch (error) {
    ElMessage.error(errorMessageOf(error, '加载服务审核列表失败，请稍后重试。'))
  }
}

async function submitApprove(row: Record<string, unknown>) {
  const serviceId = String(row.serviceId || '')
  const remark = remarkDrafts.value[serviceId]?.trim() || ''
  if (!remark) {
    dashboardStore.clearFeedback()
    ElMessage.warning('请输入审核备注后再通过')
    return
  }
  submittingId.value = serviceId
  try {
    await ElMessageBox.confirm('确认通过该服务审核吗？', '审核通过', {
      confirmButtonText: '确认通过',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await dashboardStore.approveAdminService(serviceId, remark)
    remarkDrafts.value[serviceId] = ''
    ElMessage.success('服务审核已通过')
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(errorMessageOf(error, '审核通过失败，请稍后重试。'))
  } finally {
    submittingId.value = ''
  }
}

async function submitReject(row: Record<string, unknown>) {
  const serviceId = String(row.serviceId || '')
  const remark = remarkDrafts.value[serviceId]?.trim() || ''
  if (!remark) {
    dashboardStore.clearFeedback()
    ElMessage.warning('请输入审核备注后再驳回')
    return
  }
  submittingId.value = serviceId
  try {
    await ElMessageBox.confirm('确认驳回该服务吗？', '审核驳回', {
      confirmButtonText: '确认驳回',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await dashboardStore.rejectAdminService(serviceId, remark)
    remarkDrafts.value[serviceId] = ''
    ElMessage.success('服务审核已驳回')
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(errorMessageOf(error, '审核驳回失败，请稍后重试。'))
  } finally {
    submittingId.value = ''
  }
}

async function goPrevPage() {
  const page = dashboardStore.adminCatalogPagination.page
  if (page <= 1) {
    return
  }
  await loadList(page - 1)
}

async function goNextPage() {
  const { page, pageSize, total } = dashboardStore.adminCatalogPagination
  const totalPages = Math.max(1, Math.ceil(total / pageSize))
  if (page >= totalPages) {
    return
  }
  await loadList(page + 1)
}

onMounted(async () => {
  await loadList(1)
})

watch(
  () => dashboardStore.adminCatalogServices,
  (services) => {
    for (const item of services) {
      if (!(item.serviceId in remarkDrafts.value)) {
        remarkDrafts.value[item.serviceId] = item.auditRemark || ''
      }
    }
  },
  { deep: true },
)
</script>

<template>
  <section class="space-y-6">
    <article class="surface-card p-5">
      <h2 class="text-xl font-semibold text-[color:var(--ink)]">服务审核筛选</h2>
      <div class="mt-4 grid gap-4 md:grid-cols-2 lg:grid-cols-4">
        <label>
          <span class="app-label">关键词</span>
          <input v-model="filters.keyword" class="app-input" placeholder="服务名称关键词">
        </label>
        <label>
          <span class="app-label">审核状态</span>
          <select v-model="filters.auditStatus" class="app-select">
            <option value="">全部</option>
            <option value="PENDING">待审核</option>
            <option value="APPROVED">审核通过</option>
            <option value="REJECTED">审核驳回</option>
          </select>
        </label>
        <label>
          <span class="app-label">发布状态</span>
          <select v-model="filters.publishStatus" class="app-select">
            <option value="">全部</option>
            <option value="DRAFT">草稿</option>
            <option value="PUBLISHED">已上架</option>
            <option value="OFFLINE">已下架</option>
          </select>
        </label>
        <label>
          <span class="app-label">商户ID</span>
          <input v-model="filters.merchantId" class="app-input" placeholder="例如：1001">
        </label>
      </div>
      <div class="mt-4 flex flex-wrap gap-3">
        <button class="primary-button" type="button" @click="loadList(1)">查询</button>
        <button class="secondary-button" type="button" @click="filters.keyword='';filters.auditStatus='';filters.publishStatus='';filters.merchantId='';loadList(1)">
          重置
        </button>
      </div>
    </article>

    <DataTableShell
      title="服务审核工作台"
      description="已接入 `/api/admin/catalogServices`、`approve`、`reject`，审核备注必填。"
      :columns="columns"
      :rows="dashboardStore.adminCatalogServices as unknown as Array<Record<string, unknown>>"
    >
      <template #actions="{ row }">
        <div class="min-w-[260px] space-y-2">
          <textarea
            v-model="remarkDrafts[String(row.serviceId)]"
            class="app-textarea min-h-[72px]"
            placeholder="请输入审核备注（必填）"
          />
          <div class="flex flex-wrap gap-2">
            <button
              class="primary-button px-3 py-2 text-xs"
              type="button"
              :disabled="submittingId === String(row.serviceId)"
              @click="submitApprove(row)"
            >
              通过
            </button>
            <button
              class="secondary-button px-3 py-2 text-xs"
              type="button"
              :disabled="submittingId === String(row.serviceId)"
              @click="submitReject(row)"
            >
              驳回
            </button>
          </div>
        </div>
      </template>
      <template #toolbar>
        <div class="flex items-center gap-2 text-sm text-[color:var(--copy)]">
          <span>
            第 {{ dashboardStore.adminCatalogPagination.page }} 页，共
            {{ Math.max(1, Math.ceil(dashboardStore.adminCatalogPagination.total / dashboardStore.adminCatalogPagination.pageSize)) }} 页
          </span>
          <button class="secondary-button px-3 py-2 text-xs" type="button" @click="goPrevPage">上一页</button>
          <button class="secondary-button px-3 py-2 text-xs" type="button" @click="goNextPage">下一页</button>
        </div>
      </template>
    </DataTableShell>

    <p v-if="dashboardStore.errorMessage" class="text-sm text-[color:var(--danger)]">
      {{ dashboardStore.errorMessage }}
    </p>
  </section>
</template>
