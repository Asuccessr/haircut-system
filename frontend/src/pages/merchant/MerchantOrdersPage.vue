<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'

import {
  completeMerchantTradeOrder,
  confirmMerchantTradeOrder,
  getMerchantTradeOrders,
  serveMerchantTradeOrder,
} from '@/api'
import DataTableShell from '@/components/common/DataTableShell.vue'
import type { MerchantTradeOrderItem, TradeOrderStatus } from '@/types/models'
import { formatCurrency } from '@/utils/format'

const rows = ref<MerchantTradeOrderItem[]>([])
const loading = ref(false)
const errorMessage = ref('')
const pagination = reactive({ page: 1, pageSize: 10, total: 0 })
const filters = reactive({
  status: '',
  orderNo: '',
  appointmentDate: '',
})

const totalPages = computed(() => Math.max(1, Math.ceil(pagination.total / pagination.pageSize)))

const columns = [
  { key: 'orderNo', label: '订单号' },
  { key: 'userId', label: '用户' },
  { key: 'appointmentId', label: '预约' },
  { key: 'timeRange', label: '预约时间' },
  { key: 'payableText', label: '应付金额' },
  { key: 'paidText', label: '实付金额' },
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
    const result = await getMerchantTradeOrders({
      pageNum: page,
      pageSize: pagination.pageSize,
      status: filters.status || undefined,
      orderNo: filters.orderNo || undefined,
      appointmentDate: filters.appointmentDate || undefined,
    })
    rows.value = result.items
    pagination.page = result.page
    pagination.pageSize = result.pageSize
    pagination.total = result.total
  } catch (error) {
    rows.value = []
    errorMessage.value = errorMessageOf(error, '加载商家订单失败，请稍后重试。')
    ElMessage.error(errorMessage.value)
  } finally {
    loading.value = false
  }
}

async function promptRemark(title: string, placeholder: string) {
  const { value } = await ElMessageBox.prompt('请输入备注（可选）', title, {
    confirmButtonText: '确认',
    cancelButtonText: '取消',
    inputType: 'textarea',
    inputPlaceholder: placeholder,
    inputValidator: (value) => (value.length <= 255 ? true : '备注不能超过 255 个字'),
  })
  return value || ''
}

async function runOrderAction(action: (remark: string) => Promise<void>, title: string, placeholder: string, successMessage: string) {
  try {
    const remark = await promptRemark(title, placeholder)
    await action(remark)
    await loadOrders()
    ElMessage.success(successMessage)
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(errorMessageOf(error, '订单操作失败，请稍后重试。'))
  }
}

onMounted(() => loadOrders(1))
</script>

<template>
  <section class="space-y-5">
    <article class="surface-card p-5">
      <div class="grid gap-4 md:grid-cols-4">
        <label>
          <span class="app-label">订单状态</span>
          <select v-model="filters.status" class="app-select">
            <option value="">全部</option>
            <option value="PENDING_PAYMENT">待支付</option>
            <option value="PAID">已支付</option>
            <option value="CONFIRMED">商家已确认</option>
            <option value="SERVING">服务中</option>
            <option value="COMPLETED">已完成</option>
            <option value="CANCELLED">已取消</option>
            <option value="REFUNDING">退款中</option>
            <option value="REFUNDED">已退款</option>
          </select>
        </label>
        <label>
          <span class="app-label">订单号</span>
          <input v-model="filters.orderNo" class="app-input" type="text" placeholder="输入订单号">
        </label>
        <label>
          <span class="app-label">预约日期</span>
          <input v-model="filters.appointmentDate" class="app-input" type="date">
        </label>
        <div class="flex items-end">
          <button class="primary-button w-full" type="button" @click="loadOrders(1)">筛选</button>
        </div>
      </div>
      <p v-if="errorMessage" class="mt-3 text-sm text-[color:var(--danger)]">{{ errorMessage }}</p>
    </article>

    <DataTableShell
      title="交易订单"
      description="来自 hs-trade 的真实订单。用户完成 MOCK 支付后，商家可确认、开始服务并完成订单。"
      :columns="columns"
      :rows="tableRows as unknown as Array<Record<string, unknown>>"
      row-key="orderId"
    >
      <template #actions="{ row }">
        <div class="flex flex-wrap gap-2">
          <button
            v-if="row.status === 'PAID'"
            class="text-sm font-semibold text-emerald-700"
            type="button"
            @click="runOrderAction((remark) => confirmMerchantTradeOrder(String(row.orderId), remark), '确认订单', '例如：已确认服务时间', '订单已确认')"
          >
            确认
          </button>
          <button
            v-if="row.status === 'CONFIRMED'"
            class="text-sm font-semibold text-[color:var(--brand-deep)]"
            type="button"
            @click="runOrderAction((remark) => serveMerchantTradeOrder(String(row.orderId), remark), '开始服务', '例如：顾客已到店，开始服务', '订单已进入服务中')"
          >
            开始服务
          </button>
          <button
            v-if="row.status === 'SERVING'"
            class="text-sm font-semibold text-amber-700"
            type="button"
            @click="runOrderAction((remark) => completeMerchantTradeOrder(String(row.orderId), remark), '完成订单', '例如：服务已完成', '订单已完成')"
          >
            完成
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
