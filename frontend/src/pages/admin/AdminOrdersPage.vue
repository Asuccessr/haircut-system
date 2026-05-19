<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'

import { approveAdminTradeRefund, cancelAdminTradeOrder, getAdminTradeOrders } from '@/api'
import DataTableShell from '@/components/common/DataTableShell.vue'
import type { TradeOrderDetail, TradeOrderStatus } from '@/types/models'
import { formatCurrency } from '@/utils/format'

const rows = ref<TradeOrderDetail[]>([])
const loading = ref(false)
const errorMessage = ref('')
const pagination = reactive({ page: 1, pageSize: 10, total: 0 })
const filters = reactive({
  userId: '',
  merchantId: '',
  orderNo: '',
  status: '',
})

const totalPages = computed(() => Math.max(1, Math.ceil(pagination.total / pagination.pageSize)))

const columns = [
  { key: 'orderNo', label: '订单号' },
  { key: 'userId', label: '用户' },
  { key: 'merchantId', label: '商家' },
  { key: 'serviceName', label: '服务' },
  { key: 'timeRange', label: '预约时间' },
  { key: 'payableText', label: '应付' },
  { key: 'paidText', label: '实付' },
  { key: 'statusLabel', label: '状态' },
]

function errorMessageOf(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function statusLabel(status: TradeOrderStatus | string) {
  const labels: Record<string, string> = {
    PENDING_PAYMENT: '待支付',
    PAID: '已支付',
    CONFIRMED: '商家已确认',
    SERVING: '服务中',
    COMPLETED: '已完成',
    CANCELLED: '已取消',
    REFUNDING: '退款中',
    REFUNDED: '已退款',
    CLOSED: '已关闭',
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
    serviceName: item.serviceName || `服务 #${item.serviceId}`,
    timeRange: `${item.appointmentDate || dateLabel(item.startTime)} ${timeLabel(item.startTime)}-${timeLabel(item.endTime)}`,
    payableText: formatCurrency(item.payableAmount),
    paidText: formatCurrency(item.paidAmount),
    statusLabel: statusLabel(item.status),
  })),
)

async function loadOrders(page = pagination.page) {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getAdminTradeOrders({
      pageNum: page,
      pageSize: pagination.pageSize,
      userId: filters.userId || undefined,
      merchantId: filters.merchantId || undefined,
      orderNo: filters.orderNo || undefined,
      status: filters.status || undefined,
    })
    rows.value = result.items
    pagination.page = result.page
    pagination.pageSize = result.pageSize
    pagination.total = result.total
  } catch (error) {
    rows.value = []
    errorMessage.value = errorMessageOf(error, '加载管理端订单失败，请稍后重试。')
    ElMessage.error(errorMessage.value)
  } finally {
    loading.value = false
  }
}

async function cancelOrder(row: Record<string, unknown>) {
  try {
    const { value } = await ElMessageBox.prompt('请输入管理员取消原因（可选）', '强制取消订单', {
      confirmButtonText: '确认取消',
      cancelButtonText: '返回',
      inputType: 'textarea',
      inputPlaceholder: '例如：平台风控或商家无法履约',
      inputValidator: (value) => (value.length <= 255 ? true : '取消原因不能超过 255 个字'),
    })
    await cancelAdminTradeOrder(String(row.orderId), value || '')
    await loadOrders()
    ElMessage.success('订单已强制取消')
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(errorMessageOf(error, '强制取消订单失败，请稍后重试。'))
  }
}

async function approveRefund(row: Record<string, unknown>) {
  try {
    const { value } = await ElMessageBox.prompt('请输入退款审核备注（可选）', '审核退款', {
      confirmButtonText: '确认退款',
      cancelButtonText: '取消',
      inputType: 'textarea',
      inputPlaceholder: '例如：同意用户退款申请',
      inputValidator: (value) => (value.length <= 255 ? true : '审核备注不能超过 255 个字'),
    })
    await approveAdminTradeRefund(String(row.orderId), value || '')
    await loadOrders()
    ElMessage.success('退款审核已通过')
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(errorMessageOf(error, '审核退款失败，请稍后重试。'))
  }
}

onMounted(() => loadOrders(1))
</script>

<template>
  <section class="space-y-5">
    <article class="surface-card p-5">
      <div class="grid gap-4 md:grid-cols-5">
        <input v-model="filters.userId" class="app-input" type="text" placeholder="用户 ID">
        <input v-model="filters.merchantId" class="app-input" type="text" placeholder="商家 ID">
        <input v-model="filters.orderNo" class="app-input" type="text" placeholder="订单号">
        <select v-model="filters.status" class="app-select">
          <option value="">全部状态</option>
          <option value="PENDING_PAYMENT">待支付</option>
          <option value="PAID">已支付</option>
          <option value="CONFIRMED">商家已确认</option>
          <option value="SERVING">服务中</option>
          <option value="COMPLETED">已完成</option>
          <option value="CANCELLED">已取消</option>
          <option value="REFUNDING">退款中</option>
          <option value="REFUNDED">已退款</option>
        </select>
        <button class="primary-button" type="button" @click="loadOrders(1)">筛选</button>
      </div>
      <p v-if="errorMessage" class="mt-3 text-sm text-[color:var(--danger)]">{{ errorMessage }}</p>
    </article>

    <DataTableShell
      title="交易订单"
      description="管理端查询全平台交易订单，支持强制取消和退款审核。"
      :columns="columns"
      :rows="tableRows as unknown as Array<Record<string, unknown>>"
      row-key="orderId"
    >
      <template #actions="{ row }">
        <div class="flex flex-wrap gap-2">
          <button
            v-if="row.status !== 'COMPLETED' && row.status !== 'CANCELLED' && row.status !== 'REFUNDED' && row.status !== 'CLOSED'"
            class="text-sm font-semibold text-[color:var(--danger)]"
            type="button"
            @click="cancelOrder(row)"
          >
            强制取消
          </button>
          <button
            v-if="row.status === 'REFUNDING'"
            class="text-sm font-semibold text-emerald-700"
            type="button"
            @click="approveRefund(row)"
          >
            通过退款
          </button>
        </div>
      </template>
      <template #toolbar>
        <div class="flex items-center gap-2 text-sm text-[color:var(--copy)]">
          <span>{{ loading ? '加载中...' : `第 ${pagination.page} / ${totalPages} 页` }}</span>
          <button class="secondary-button px-3 py-2 text-xs" type="button" :disabled="pagination.page <= 1" @click="loadOrders(pagination.page - 1)">上一页</button>
          <button class="secondary-button px-3 py-2 text-xs" type="button" :disabled="pagination.page >= totalPages" @click="loadOrders(pagination.page + 1)">下一页</button>
        </div>
      </template>
    </DataTableShell>
  </section>
</template>
