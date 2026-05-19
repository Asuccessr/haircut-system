<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'

import {
  completeMerchantAppointment,
  confirmMerchantAppointment,
  getMerchantAppointments,
  noShowMerchantAppointment,
  rejectMerchantAppointment,
} from '@/api'
import DataTableShell from '@/components/common/DataTableShell.vue'
import type { MerchantAppointmentItem } from '@/types/models'

const rows = ref<MerchantAppointmentItem[]>([])
const loading = ref(false)
const errorMessage = ref('')
const pagination = reactive({ page: 1, pageSize: 10, total: 0 })
const filters = reactive({
  status: '',
  serviceId: '',
  startDate: '',
  endDate: '',
})

const totalPages = computed(() => Math.max(1, Math.ceil(pagination.total / pagination.pageSize)))

const columns = [
  { key: 'appointmentNo', label: '预约号' },
  { key: 'serviceId', label: '服务' },
  { key: 'contactName', label: '联系人' },
  { key: 'contactPhone', label: '电话' },
  { key: 'timeRange', label: '预约时间' },
  { key: 'statusLabel', label: '状态' },
  { key: 'serviceMode', label: '方式' },
]

function errorMessageOf(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function statusLabel(status: string) {
  const labels: Record<string, string> = {
    PENDING_CONFIRM: '待商家确认',
    CONFIRMED: '已确认',
    REJECTED: '已拒绝',
    CANCELLED: '已取消',
    COMPLETED: '已完成',
    NO_SHOW: '爽约',
  }
  return labels[status] || status
}

function timeLabel(value?: string) {
  if (!value) return '--'
  const timePart = value.includes('T') ? (value.split('T')[1] ?? '') : value
  return timePart.slice(0, 5)
}

function dateLabel(value?: string) {
  if (!value) return '--'
  return value.includes('T') ? (value.split('T')[0] ?? '') : value.slice(0, 10)
}

const tableRows = computed(() =>
  rows.value.map((item) => ({
    ...item,
    timeRange: `${dateLabel(item.startTime)} ${timeLabel(item.startTime)}-${timeLabel(item.endTime)}`,
    statusLabel: statusLabel(item.status),
    serviceMode: item.isHomeService ? '上门' : '到店',
  })),
)

async function loadAppointments(page = pagination.page) {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getMerchantAppointments({
      pageNum: page,
      pageSize: pagination.pageSize,
      status: filters.status || undefined,
      serviceId: filters.serviceId || undefined,
      startDate: filters.startDate || undefined,
      endDate: filters.endDate || undefined,
    })
    rows.value = result.items
    pagination.page = result.page
    pagination.pageSize = result.pageSize
    pagination.total = result.total
  } catch (error) {
    rows.value = []
    errorMessage.value = errorMessageOf(error, '加载商家预约失败，请稍后重试。')
    ElMessage.error(errorMessage.value)
  } finally {
    loading.value = false
  }
}

async function runAction(action: () => Promise<void>, successMessage: string) {
  try {
    await action()
    await loadAppointments()
    ElMessage.success(successMessage)
  } catch (error) {
    ElMessage.error(errorMessageOf(error, '操作失败，请稍后重试。'))
  }
}

async function runConfirmedAction(action: () => Promise<void>, title: string, message: string, successMessage: string) {
  try {
    await ElMessageBox.confirm(message, title, {
      confirmButtonText: '确认',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await runAction(action, successMessage)
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(errorMessageOf(error, '操作失败，请稍后重试。'))
  }
}

async function reject(row: Record<string, unknown>) {
  try {
    const { value } = await ElMessageBox.prompt('请输入拒绝原因（可选）', '拒绝预约', {
      confirmButtonText: '确认拒绝',
      cancelButtonText: '取消',
      inputType: 'textarea',
      inputPlaceholder: '例如：该时间段无法提供服务',
      inputValidator: (value) => (value.length <= 255 ? true : '拒绝原因不能超过 255 个字'),
    })
    await runAction(() => rejectMerchantAppointment(String(row.appointmentId), value || ''), '已拒绝该预约')
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(errorMessageOf(error, '拒绝预约失败，请稍后重试。'))
  }
}

onMounted(() => loadAppointments(1))
</script>

<template>
  <section class="space-y-5">
    <article class="surface-card p-5">
      <div class="grid gap-4 md:grid-cols-5">
        <label>
          <span class="app-label">状态</span>
          <select v-model="filters.status" class="app-select">
            <option value="">全部</option>
            <option value="PENDING_CONFIRM">待确认</option>
            <option value="CONFIRMED">已确认</option>
            <option value="REJECTED">已拒绝</option>
            <option value="CANCELLED">已取消</option>
            <option value="COMPLETED">已完成</option>
            <option value="NO_SHOW">爽约</option>
          </select>
        </label>
        <label>
          <span class="app-label">服务 ID</span>
          <input v-model="filters.serviceId" class="app-input" type="text">
        </label>
        <label>
          <span class="app-label">开始日期</span>
          <input v-model="filters.startDate" class="app-input" type="date">
        </label>
        <label>
          <span class="app-label">结束日期</span>
          <input v-model="filters.endDate" class="app-input" type="date">
        </label>
        <div class="flex items-end">
          <button class="primary-button w-full" type="button" @click="loadAppointments(1)">筛选</button>
        </div>
      </div>
      <p v-if="errorMessage" class="mt-3 text-sm text-[color:var(--danger)]">{{ errorMessage }}</p>
    </article>

    <DataTableShell
      title="预约管理"
      description="查询并处理当前商家名下预约。确认预约后，用户可在个人中心创建订单并支付。"
      :columns="columns"
      :rows="tableRows as unknown as Array<Record<string, unknown>>"
      row-key="appointmentId"
    >
      <template #actions="{ row }">
        <div class="flex flex-wrap gap-2">
          <button v-if="row.status === 'PENDING_CONFIRM'" class="text-sm font-semibold text-emerald-700" type="button" @click="runConfirmedAction(() => confirmMerchantAppointment(String(row.appointmentId)), '确认预约', '确认接受这条预约吗？', '预约已确认')">确认</button>
          <button v-if="row.status === 'PENDING_CONFIRM'" class="text-sm font-semibold text-[color:var(--danger)]" type="button" @click="reject(row)">拒绝</button>
          <button v-if="row.status === 'CONFIRMED'" class="text-sm font-semibold text-[color:var(--brand-deep)]" type="button" @click="runConfirmedAction(() => completeMerchantAppointment(String(row.appointmentId)), '完成预约', '确认该预约已经完成服务吗？', '预约已标记完成')">完成</button>
          <button v-if="row.status === 'CONFIRMED'" class="text-sm font-semibold text-amber-700" type="button" @click="runConfirmedAction(() => noShowMerchantAppointment(String(row.appointmentId)), '标记爽约', '确认用户未到店或未履约吗？', '预约已标记为爽约')">爽约</button>
        </div>
      </template>
      <template #toolbar>
        <div class="flex items-center gap-2 text-sm text-[color:var(--copy)]">
          <span>{{ loading ? '加载中...' : `第 ${pagination.page} / ${totalPages} 页` }}</span>
          <button class="secondary-button px-3 py-2 text-xs" type="button" :disabled="pagination.page <= 1" @click="loadAppointments(pagination.page - 1)">上一页</button>
          <button class="secondary-button px-3 py-2 text-xs" type="button" :disabled="pagination.page >= totalPages" @click="loadAppointments(pagination.page + 1)">下一页</button>
        </div>
      </template>
    </DataTableShell>
  </section>
</template>
