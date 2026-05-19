import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

import { createAppointment, getAvailableSlots } from '@/api'
import { NotImplementedApiError } from '@/api/errors'
import type {
  AppointmentDetail,
  AvailableSlot,
  BookingDraft,
  ServiceDetail,
} from '@/types/models'
import { todayIso } from '@/utils/date'

function emptyDraft(): BookingDraft {
  return {
    serviceId: '',
    merchantId: '',
    date: todayIso(),
    time: '',
    deliveryMode: 'in_store',
    address: '',
    contactName: '',
    contactPhone: '',
    note: '',
    paymentMethod: 'mock',
  }
}

function isPhone(value?: string) {
  return /^1[3-9]\d{9}$/.test(value?.trim() || '')
}

export const useBookingStore = defineStore('booking', () => {
  const draft = ref<BookingDraft>(emptyDraft())
  const availableSlots = ref<AvailableSlot[]>([])
  const activeService = ref<ServiceDetail | null>(null)
  const createdAppointment = ref<AppointmentDetail | null>(null)
  const submitting = ref(false)
  const pendingReason = ref<string | null>(null)
  const errorMessage = ref<string | null>(null)

  function resetFeedback() {
    pendingReason.value = null
    errorMessage.value = null
  }

  function applyError(error: unknown, fallbackMessage: string) {
    if (error instanceof NotImplementedApiError) {
      pendingReason.value = error.message
      errorMessage.value = null
      return
    }

    errorMessage.value = error instanceof Error ? error.message : fallbackMessage
  }

  const validationMessage = computed(() => {
    if (!draft.value.serviceId) return '请选择服务'
    if (!draft.value.date) return '请选择预约日期'
    if (!availableSlots.value.length) return '当前日期暂无可预约时段，请更换日期或联系商家配置排班'
    if (!draft.value.time) return '请选择预约时段'
    if (!availableSlots.value.some((slot) => slot.label === draft.value.time && slot.available)) return '请选择可用预约时段'
    if (draft.value.deliveryMode === 'home') {
      if (!draft.value.address.trim()) return '请输入上门地址'
      if (!draft.value.contactName?.trim()) return '请输入联系人'
      if (!isPhone(draft.value.contactPhone)) return '请输入正确的联系电话'
    }
    return ''
  })

  const canSubmit = computed(() => !validationMessage.value)

  async function initializeForService(service: ServiceDetail, overrides?: Partial<BookingDraft>) {
    resetFeedback()
    activeService.value = service
    createdAppointment.value = null
    draft.value = {
      ...emptyDraft(),
      serviceId: service.id,
      merchantId: service.merchantId,
      deliveryMode: service.supportsHomeService ? 'home' : 'in_store',
      ...overrides,
    }
    await loadSlots(service.id, draft.value.date)
  }

  async function loadSlots(serviceId: string, date: string) {
    resetFeedback()
    draft.value.date = date
    try {
      availableSlots.value = await getAvailableSlots(serviceId, date)

      if (!availableSlots.value.some((slot) => slot.label === draft.value.time && slot.available)) {
        draft.value.time = availableSlots.value.find((slot) => slot.available)?.label ?? ''
      }
    } catch (error) {
      availableSlots.value = []
      draft.value.time = ''
      applyError(error, '加载可预约时段失败，请稍后重试。')
    }
  }

  function setField<K extends keyof BookingDraft>(key: K, value: BookingDraft[K]) {
    draft.value[key] = value
  }

  async function submitOrder() {
    resetFeedback()
    if (validationMessage.value) {
      errorMessage.value = validationMessage.value
      return null
    }

    submitting.value = true
    try {
      const appointment = await createAppointment(draft.value)
      createdAppointment.value = appointment
      return appointment
    } catch (error) {
      applyError(error, '提交预约失败，请稍后重试。')
      return null
    } finally {
      submitting.value = false
    }
  }

  function reset() {
    draft.value = emptyDraft()
    availableSlots.value = []
    activeService.value = null
    createdAppointment.value = null
    pendingReason.value = null
    errorMessage.value = null
  }

  return {
    draft,
    availableSlots,
    activeService,
    createdAppointment,
    submitting,
    pendingReason,
    errorMessage,
    validationMessage,
    canSubmit,
    initializeForService,
    loadSlots,
    setField,
    submitOrder,
    reset,
  }
})
