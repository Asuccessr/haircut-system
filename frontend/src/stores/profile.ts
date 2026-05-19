import { ref } from 'vue'
import { defineStore } from 'pinia'

import { cancelAppointment, getMyAppointments, getUserProfile, rescheduleAppointment } from '@/api'
import type {
  AIRecord,
  AppointmentListItem,
  CouponSummary,
  OrderSummary,
  UserInfo,
} from '@/types/models'

export const useProfileStore = defineStore('profile', () => {
  const profile = ref<UserInfo | null>(null)
  const orders = ref<OrderSummary[]>([])
  const coupons = ref<CouponSummary[]>([])
  const aiRecords = ref<AIRecord[]>([])
  const appointments = ref<AppointmentListItem[]>([])
  const appointmentPagination = ref({ page: 1, pageSize: 10, total: 0 })
  const appointmentStatus = ref('')
  const loading = ref(false)
  const pendingReason = ref<string | null>(null)
  const errorMessage = ref<string | null>(null)

  function resetFeedback() {
    pendingReason.value = null
    errorMessage.value = null
  }

  async function loadProfile() {
    loading.value = true
    resetFeedback()
    try {
      profile.value = await getUserProfile()
    } catch (error) {
      profile.value = null
      errorMessage.value = error instanceof Error ? error.message : '加载用户信息失败，请稍后重试。'
    } finally {
      loading.value = false
    }
  }

  async function loadAppointments(pageNum = appointmentPagination.value.page, status = appointmentStatus.value) {
    loading.value = true
    resetFeedback()
    try {
      appointmentStatus.value = status
      const result = await getMyAppointments({
        pageNum,
        pageSize: appointmentPagination.value.pageSize,
        status: status || undefined,
      })
      appointments.value = result.items
      appointmentPagination.value = {
        page: result.page,
        pageSize: result.pageSize,
        total: result.total,
      }
    } catch (error) {
      appointments.value = []
      errorMessage.value = error instanceof Error ? error.message : '加载预约记录失败，请稍后重试。'
    } finally {
      loading.value = false
    }
  }

  async function cancelMyAppointment(appointmentId: string, reason: string) {
    resetFeedback()
    await cancelAppointment(appointmentId, reason)
    await loadAppointments()
  }

  async function rescheduleMyAppointment(appointmentId: string, payload: { appointmentDate: string; startTime: string; reason?: string }) {
    resetFeedback()
    await rescheduleAppointment(appointmentId, payload)
    await loadAppointments()
  }

  return {
    profile,
    orders,
    coupons,
    aiRecords,
    appointments,
    appointmentPagination,
    appointmentStatus,
    loading,
    pendingReason,
    errorMessage,
    loadProfile,
    loadAppointments,
    cancelMyAppointment,
    rescheduleMyAppointment,
  }
})
