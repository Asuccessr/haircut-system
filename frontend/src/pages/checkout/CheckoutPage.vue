<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import BackendPendingState from '@/components/common/BackendPendingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { useBookingStore } from '@/stores/booking'
import { useServicesStore } from '@/stores/services'
import type { AppointmentDetail } from '@/types/models'
import { formatCurrency, formatDuration } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const servicesStore = useServicesStore()
const bookingStore = useBookingStore()

const successPayload = ref<AppointmentDetail | null>(null)
const activeService = computed(() => bookingStore.activeService)

function timeLabel(value?: string) {
  if (!value) return '--'
  const timePart = value.includes('T') ? (value.split('T')[1] ?? '') : value
  return timePart.slice(0, 5)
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

onMounted(async () => {
  const serviceId = route.query.serviceId as string | undefined
  const queryDate = route.query.date as string | undefined
  const queryTime = route.query.time as string | undefined
  if (serviceId && !bookingStore.activeService?.id) {
    await servicesStore.loadServiceDetail(serviceId)
    if (servicesStore.detail) {
      await bookingStore.initializeForService(servicesStore.detail, {
        date: queryDate || bookingStore.draft.date,
        time: queryTime || bookingStore.draft.time,
      })
    }
  } else if (serviceId && bookingStore.activeService?.id === serviceId) {
    if (queryDate && queryDate !== bookingStore.draft.date) {
      await bookingStore.loadSlots(serviceId, queryDate)
    }
    if (queryTime) {
      bookingStore.setField('time', queryTime)
    }
  }
})

async function submitAppointment() {
  if (!bookingStore.canSubmit) {
    ElMessage.warning(bookingStore.validationMessage || '请先补全预约信息')
    return
  }
  const appointment = await bookingStore.submitOrder()
  if (appointment) {
    successPayload.value = appointment
    ElMessage.success('预约已提交，等待商家确认')
  } else if (bookingStore.errorMessage) {
    ElMessage.error(bookingStore.errorMessage)
  }
}
</script>

<template>
  <section class="section-block">
    <div class="page-shell">
      <EmptyState
        v-if="!activeService"
        title="还没有待确认的服务"
        description="可以先从服务详情页选择日期和时段，再进入这里提交预约。"
        action-label="去浏览服务"
        @action="router.push('/services')"
      />

      <BackendPendingState
        v-else-if="bookingStore.pendingReason || servicesStore.pendingReason"
        :description="bookingStore.pendingReason || servicesStore.pendingReason || ''"
        feature-key="appointment.flow"
      />

      <div v-else-if="successPayload" class="surface-card mx-auto max-w-2xl p-8 text-center">
        <p class="eyebrow">预约已提交</p>
        <h1 class="mt-5 text-4xl font-semibold text-[color:var(--ink)]">等待商家确认你的预约</h1>
        <p class="mt-4 text-base leading-8 text-[color:var(--copy)]">
          预约号 {{ successPayload.appointmentNo || successPayload.appointmentId }}，
          状态 {{ statusLabel(successPayload.status) }}。
        </p>
        <div class="mt-5 rounded-[24px] bg-[color:var(--surface-muted)] p-5 text-left text-sm leading-7 text-[color:var(--copy)]">
          <p>预约日期：{{ successPayload.appointmentDate }}</p>
          <p>预约时间：{{ timeLabel(successPayload.startTime) }} - {{ timeLabel(successPayload.endTime) }}</p>
          <p>服务方式：{{ successPayload.isHomeService ? '上门服务' : '到店服务' }}</p>
        </div>
        <div class="mt-6 flex flex-wrap justify-center gap-3">
          <button class="primary-button" type="button" @click="router.push('/profile')">查看我的预约</button>
          <button class="secondary-button" type="button" @click="router.push(`/services/${successPayload?.serviceId}`)">返回服务详情</button>
        </div>
      </div>

      <div v-else class="grid gap-6 lg:grid-cols-[1.15fr_0.85fr]">
        <div class="space-y-6">
          <article class="surface-card p-6">
            <h1 class="text-3xl font-semibold text-[color:var(--ink)]">确认预约</h1>
            <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">
              本页直接提交预约申请，商家确认后状态会同步到个人中心。
            </p>

            <div class="mt-6 rounded-[28px] border border-[color:var(--line)] bg-[color:var(--surface-muted)] p-5">
              <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                <div>
                  <p class="text-xs font-semibold uppercase tracking-[0.2em] text-[color:var(--brand-deep)]">{{ activeService.categoryName }}</p>
                  <h2 class="mt-2 text-2xl font-semibold text-[color:var(--ink)]">{{ activeService.name }}</h2>
                </div>
                <div class="text-right">
                  <p class="text-2xl font-semibold text-[color:var(--ink)]">{{ formatCurrency(activeService.price) }}</p>
                  <p class="text-sm text-[color:var(--copy)]">{{ formatDuration(activeService.durationMinutes) }}</p>
                </div>
              </div>
            </div>
          </article>

          <article class="surface-card p-6">
            <h2 class="text-xl font-semibold text-[color:var(--ink)]">预约信息</h2>
            <div class="mt-6 grid gap-5 md:grid-cols-2">
              <label>
                <span class="app-label">预约日期</span>
                <input
                  :value="bookingStore.draft.date"
                  class="app-input"
                  type="date"
                  @input="bookingStore.loadSlots(activeService.id, ($event.target as HTMLInputElement).value)"
                >
              </label>
              <label>
                <span class="app-label">预约时段</span>
                <select
                  :value="bookingStore.draft.time"
                  class="app-select"
                  @change="bookingStore.setField('time', ($event.target as HTMLSelectElement).value)"
                >
                  <option value="">请选择时段</option>
                  <option v-for="slot in bookingStore.availableSlots" :key="slot.startTime || slot.label" :value="slot.label" :disabled="!slot.available">
                    {{ slot.label }}
                  </option>
                </select>
              </label>
            </div>
            <p
              v-if="!bookingStore.availableSlots.length && !bookingStore.pendingReason && !bookingStore.errorMessage"
              class="mt-3 rounded-2xl bg-amber-50 px-4 py-3 text-sm leading-6 text-[color:var(--warning)]"
            >
              当前日期暂无可预约时段。请更换日期；如果你是商家，请先在商家端「排班管理」配置当天营业时间。
            </p>

            <div class="mt-5">
              <span class="app-label">服务方式</span>
              <div class="grid gap-2 md:grid-cols-2">
                <button
                  type="button"
                  class="rounded-2xl border px-4 py-3 text-sm font-semibold"
                  :class="bookingStore.draft.deliveryMode === 'in_store' ? 'border-[color:var(--brand)] text-[color:var(--brand-deep)]' : 'border-[color:var(--line)] text-[color:var(--ink)]'"
                  @click="bookingStore.setField('deliveryMode', 'in_store')"
                >
                  到店
                </button>
                <button
                  type="button"
                  class="rounded-2xl border px-4 py-3 text-sm font-semibold"
                  :disabled="!activeService.supportsHomeService"
                  :class="bookingStore.draft.deliveryMode === 'home' ? 'border-[color:var(--brand)] text-[color:var(--brand-deep)]' : 'border-[color:var(--line)] text-[color:var(--ink)]'"
                  @click="bookingStore.setField('deliveryMode', 'home')"
                >
                  上门
                </button>
              </div>
            </div>

            <div v-if="bookingStore.draft.deliveryMode === 'home'" class="mt-5 grid gap-5 md:grid-cols-2">
              <label class="md:col-span-2">
                <span class="app-label">上门地址 *</span>
                <input
                  :value="bookingStore.draft.address"
                  class="app-input"
                  type="text"
                  placeholder="请输入详细地址"
                  @input="bookingStore.setField('address', ($event.target as HTMLInputElement).value)"
                >
              </label>
              <label>
                <span class="app-label">联系人 *</span>
                <input
                  :value="bookingStore.draft.contactName"
                  class="app-input"
                  type="text"
                  placeholder="请输入联系人"
                  @input="bookingStore.setField('contactName', ($event.target as HTMLInputElement).value)"
                >
              </label>
              <label>
                <span class="app-label">联系电话 *</span>
                <input
                  :value="bookingStore.draft.contactPhone"
                  class="app-input"
                  type="tel"
                  placeholder="请输入 11 位手机号"
                  @input="bookingStore.setField('contactPhone', ($event.target as HTMLInputElement).value)"
                >
              </label>
            </div>

            <label class="mt-5 block">
              <span class="app-label">备注</span>
              <textarea
                :value="bookingStore.draft.note"
                class="app-textarea"
                maxlength="255"
                placeholder="例如：偏爱自然层次，刘海不要太厚。"
                @input="bookingStore.setField('note', ($event.target as HTMLTextAreaElement).value)"
              />
            </label>
          </article>
        </div>

        <aside class="surface-card h-fit space-y-5 p-6">
          <div>
            <h2 class="text-xl font-semibold text-[color:var(--ink)]">提交前确认</h2>
            <p class="mt-2 text-sm text-[color:var(--copy)]">当前不会发起支付，只会创建预约记录。</p>
          </div>

          <div class="rounded-[24px] bg-[color:var(--surface-muted)] p-5 text-sm leading-7 text-[color:var(--copy)]">
            <p>日期：{{ bookingStore.draft.date || '--' }}</p>
            <p>时段：{{ bookingStore.draft.time || '--' }}</p>
            <p>方式：{{ bookingStore.draft.deliveryMode === 'home' ? '上门服务' : '到店服务' }}</p>
            <p v-if="bookingStore.draft.deliveryMode === 'home'">地址：{{ bookingStore.draft.address || '--' }}</p>
          </div>

          <p v-if="bookingStore.errorMessage" class="rounded-2xl bg-red-50 px-4 py-3 text-sm text-[color:var(--danger)]">
            {{ bookingStore.errorMessage }}
          </p>
          <p v-else-if="bookingStore.validationMessage" class="rounded-2xl bg-[color:var(--surface-muted)] px-4 py-3 text-sm text-[color:var(--copy)]">
            {{ bookingStore.validationMessage }}
          </p>

          <button class="primary-button w-full" type="button" :disabled="bookingStore.submitting" @click="submitAppointment">
            {{ bookingStore.submitting ? '提交中...' : '提交预约' }}
          </button>
        </aside>
      </div>
    </div>
  </section>
</template>
