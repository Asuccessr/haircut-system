<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'

import { cancelAdminAppointment, getAdminAppointments } from '@/api'
import DataTableShell from '@/components/common/DataTableShell.vue'
import type { AppointmentDetail } from '@/types/models'

const rows = ref<AppointmentDetail[]>([])
const loading = ref(false)
const errorMessage = ref('')
const pagination = reactive({ page: 1, pageSize: 10, total: 0 })
const filters = reactive({
  userId: '',
  merchantId: '',
  serviceId: '',
  status: '',
  startDate: '',
  endDate: '',
})

const totalPages = computed(() => Math.max(1, Math.ceil(pagination.total / pagination.pageSize)))

const columns = [
  { key: 'appointmentNo', label: '预约号' },
  { key: 'userId', label: '用户' },
  { key: 'merchantId', label: '商家' },
  { key: 'serviceId', label: '服务' },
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
    const result = await getAdminAppointments({
      pageNum: page,
      pageSize: pagination.pageSize,
      userId: filters.userId || undefined,
      merchantId: filters.merchantId || undefined,
      serviceId: filters.serviceId || undefined,
      status: filters.status || undefined,
      startDate: filters.startDate || undefined,
      endDate: filters.endDate || undefined,
    })
    rows.value = result.items
    pagination.page = result.page
    pagination.pageSize = result.pageSize
    pagination.total = result.total
  } catch (error) {
    rows.value = []
    errorMessage.value = errorMessageOf(error, '加载管理端预约失败，请稍后重试。')
    ElMessage.error(errorMessage.value)
  } finally {
    loading.value = false
  }
}

async function cancelAppointment(row: Record<string, unknown>) {
  try {
    const { value } = await ElMessageBox.prompt('请输入管理员取消原因（可选）', '强制取消预约', {
      confirmButtonText: '确认取消',
      cancelButtonText: '返回',
      inputType: 'textarea',
      inputPlaceholder: '例如：平台风控或商家无法履约',
      inputValidator: (value) => (value.length <= 255 ? true : '取消原因不能超过 255 个字'),
    })
    await cancelAdminAppointment(String(row.appointmentId), value || '')
    await loadAppointments()
    ElMessage.success('预约已强制取消')
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(errorMessageOf(error, '强制取消预约失败，请稍后重试。'))
  }
}

onMounted(() => loadAppointments(1))
</script>

<template>
  <section class="space-y-5">
    <article class="surface-card p-5">
      <div class="grid gap-4 md:grid-cols-7">
        <input v-model="filters.userId" class="app-input" type="text" placeholder="用户 ID">
        <input v-model="filters.merchantId" class="app-input" type="text" placeholder="商家 ID">
        <input v-model="filters.serviceId" class="app-input" type="text" placeholder="服务 ID">
        <select v-model="filters.status" class="app-select">
          <option value="">全部状态</option>
          <option value="PENDING_CONFIRM">待确认</option>
          <option value="CONFIRMED">已确认</option>
          <option value="REJECTED">已拒绝</option>
          <option value="CANCELLED">已取消</option>
          <option value="COMPLETED">已完成</option>
          <option value="NO_SHOW">爽约</option>
        </select>
        <input v-model="filters.startDate" class="app-input" type="date">
        <input v-model="filters.endDate" class="app-input" type="date">
        <button class="primary-button" type="button" @click="loadAppointments(1)">筛选</button>
      </div>
      <p v-if="errorMessage" class="mt-3 text-sm text-[color:var(--danger)]">{{ errorMessage }}</p>
    </article>

    <DataTableShell
      title="预约管理"
      description="管理端可查询全平台预约并强制取消。"
      :columns="columns"
      :rows="tableRows as unknown as Array<Record<string, unknown>>"
      row-key="appointmentId"
    >
      <template #actions="{ row }">
        <button
          v-if="row.status === 'PENDING_CONFIRM' || row.status === 'CONFIRMED'"
          class="text-sm font-semibold text-[color:var(--danger)]"
          type="button"
          @click="cancelAppointment(row)"
        >
          强制取消
        </button>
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
