<script setup lang="ts">
import { ElDialog, ElMessage, ElMessageBox } from 'element-plus'
import { storeToRefs } from 'pinia'
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import {
  applyTradeRefund,
  cancelTradeOrder,
  createReview,
  createTradeOrder,
  getTradeOrderCreateRequest,
  getMyCoupons,
  getMyReviews,
  getMyTradeOrders,
  getTradeOrderDetail,
  mockPaymentCallback,
  payTradeOrder,
  previewTradeOrder,
  updateUserAvatar,
  uploadImageToOss,
} from '@/api'
import EmptyState from '@/components/common/EmptyState.vue'
import { useProfileStore } from '@/stores/profile'
import type {
  AppointmentListItem,
  CouponType,
  ReviewItem,
  TradeOrderDetail,
  TradeOrderListItem,
  TradeOrderPreview,
  TradeOrderStatus,
  UserCouponDisplayStatus,
  UserCouponListItem,
} from '@/types/models'
import { formatCurrency } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const profileStore = useProfileStore()
const { profile, appointments, appointmentPagination, appointmentStatus, loading, errorMessage } = storeToRefs(profileStore)
const orderCreatePollDelayMs = 800
const orderCreatePollMaxAttempts = 10

const sectionTabs = [
  { label: '我的预约', value: 'appointments' },
  { label: '我的订单', value: 'orders' },
  { label: '我的券包', value: 'coupons' },
  { label: '我的评价', value: 'reviews' },
] as const

type SectionTab = (typeof sectionTabs)[number]['value']
type CouponFilterValue = '0' | '1' | '2'

const avatarUploading = ref(false)
const avatarUploadMessage = ref('')
const tradeOrders = ref<TradeOrderListItem[]>([])
const tradeOrderStatus = ref('')
const tradeOrderLoading = ref(false)
const tradeOrderPagination = ref({ page: 1, pageSize: 10, total: 0 })
const myCoupons = ref<UserCouponListItem[]>([])
const couponStatus = ref<CouponFilterValue>('0')
const couponLoading = ref(false)
const couponPagination = ref({ page: 1, pageSize: 6, total: 0 })
const myReviews = ref<ReviewItem[]>([])
const reviewLoading = ref(false)
const reviewSubmitting = ref(false)
const reviewUploading = ref(false)
const selectedReviewOrder = ref<TradeOrderDetail | null>(null)
const orderDialogVisible = ref(false)
const orderDialogLoading = ref(false)
const orderPreviewLoading = ref(false)
const orderCreating = ref(false)
const orderPreviewError = ref('')
const selectedAppointmentForOrder = ref<AppointmentListItem | null>(null)
const orderCouponCandidates = ref<UserCouponListItem[]>([])
const selectedOrderCouponId = ref('')
const selectedOrderPreview = ref<TradeOrderPreview | null>(null)
const focusedTradeOrderId = ref('')

const reviewForm = reactive({
  orderId: '',
  overallScore: 5,
  serviceScore: 5,
  attitudeScore: 5,
  environmentScore: 5,
  onTimeScore: 5,
  content: '',
  mediaUrls: [] as string[],
  anonymousFlag: false,
})

const rescheduleForm = reactive({
  appointmentId: '',
  appointmentDate: '',
  startTime: '',
  reason: '',
})

function normalizeSectionTab(value?: string): SectionTab {
  return sectionTabs.some((tab) => tab.value === value) ? (value as SectionTab) : 'appointments'
}

const activeTab = computed(() => normalizeSectionTab(typeof route.query.tab === 'string' ? route.query.tab : undefined))

const couponTotalPages = computed(() =>
  Math.max(1, Math.ceil(couponPagination.value.total / couponPagination.value.pageSize)),
)

const totalPages = computed(() =>
  Math.max(1, Math.ceil(appointmentPagination.value.total / appointmentPagination.value.pageSize)),
)

const orderTotalPages = computed(() =>
  Math.max(1, Math.ceil(tradeOrderPagination.value.total / tradeOrderPagination.value.pageSize)),
)

const avatarText = computed(() => {
  if (!profile.value) return 'U'
  const displayName = profile.value.nickname || profile.value.username
  return (displayName.trim().charAt(0) || 'U').toUpperCase()
})

const detailRows = computed(() => {
  if (!profile.value) return []
  return [
    { label: '用户名', value: profile.value.username || '--' },
    { label: '手机号', value: profile.value.phone || '--' },
    { label: '邮箱', value: profile.value.email || '--' },
    { label: '性别', value: formatGender(profile.value.gender) },
    { label: '账号状态', value: formatProfileStatus(profile.value.status) },
    { label: '注册时间', value: formatDateTime(profile.value.createdAt) },
    { label: '最近登录时间', value: formatDateTime(profile.value.lastLoginAt) },
    { label: '最近登录 IP', value: profile.value.lastLoginIp || '--' },
    { label: '用户 ID', value: String(profile.value.id) },
  ]
})

const availableOrderCoupons = computed(() =>
  orderCouponCandidates.value.filter((coupon) => coupon.status === 0),
)

const selectedOrderCoupon = computed(
  () => availableOrderCoupons.value.find((coupon) => coupon.userCouponId === selectedOrderCouponId.value) ?? null,
)

watch(activeTab, (tab) => {
  if (tab === 'coupons') {
    void reloadCoupons(1, couponStatus.value)
  }
})

function switchTab(tab: SectionTab) {
  return router.replace({
    path: '/profile',
    query: {
      ...route.query,
      tab,
    },
  })
}

function errorMessageOf(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function formatGender(value: number) {
  if (value === 1) return '男'
  if (value === 2) return '女'
  return '未知'
}

function formatProfileStatus(value: number) {
  return value === 1 ? '正常' : '禁用'
}

function formatDateTime(value?: string) {
  if (!value) return '--'
  const parsed = new Date(value)
  if (Number.isNaN(parsed.getTime())) return value.replace('T', ' ').slice(0, 16)
  return parsed.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}

function formatDateMinute(value?: string) {
  if (!value) return '--'
  return value.replace('T', ' ').slice(0, 16)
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

function appointmentStatusLabel(status: string) {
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

function hasLinkedTradeOrder(item: AppointmentListItem) {
  return Boolean(item.tradeOrderId)
}

function hasClosedTradeOrder(item: AppointmentListItem) {
  return item.tradeOrderStatus === 'CANCELLED' || item.tradeOrderStatus === 'CLOSED'
}

function appointmentDisplayStatus(item: AppointmentListItem) {
  if (item.status === 'CONFIRMED' && hasLinkedTradeOrder(item)) {
    return hasClosedTradeOrder(item) ? '订单已关闭' : '已完成'
  }
  return appointmentStatusLabel(item.status)
}

function canCancel(item: AppointmentListItem) {
  return !hasLinkedTradeOrder(item) && (item.status === 'PENDING_CONFIRM' || item.status === 'CONFIRMED')
}

function canCreateOrder(item: AppointmentListItem) {
  return item.status === 'CONFIRMED' && !hasLinkedTradeOrder(item)
}

function canViewOrder(item: AppointmentListItem) {
  return hasLinkedTradeOrder(item)
}

function tradeStatusLabel(status: TradeOrderStatus | string) {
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

function canPayOrder(item: TradeOrderListItem) {
  return item.status === 'PENDING_PAYMENT'
}

function canCancelOrder(item: TradeOrderListItem) {
  return item.status === 'PENDING_PAYMENT'
}

function canRefundOrder(item: TradeOrderListItem) {
  return item.status === 'PAID' || item.status === 'CONFIRMED' || item.status === 'SERVING'
}

function canReviewOrder(item: TradeOrderListItem) {
  return item.status === 'COMPLETED' && !myReviews.value.some((review) => review.orderId === item.orderId)
}

function couponStatusLabel(displayStatus: UserCouponDisplayStatus, status: number) {
  if (displayStatus === 1) return '已使用'
  if (displayStatus === 2) return '已过期'
  if (status === 1) return '锁定中'
  return '可用'
}

function couponStatusClass(displayStatus: UserCouponDisplayStatus, status: number) {
  if (displayStatus === 1) {
    return 'bg-[rgba(15,23,42,0.08)] text-slate-700'
  }
  if (displayStatus === 2) {
    return 'bg-[rgba(239,68,68,0.08)] text-red-600'
  }
  if (status === 1) {
    return 'bg-[rgba(245,158,11,0.12)] text-amber-700'
  }
  return 'bg-[rgba(16,185,129,0.12)] text-emerald-700'
}

function formatCouponRate(rate: number) {
  const discount = rate * 10
  return Number.isInteger(discount) ? `${discount} 折` : `${discount.toFixed(1)} 折`
}

function couponDiscountText(couponType: CouponType, thresholdAmount: number, discountAmount: number, discountRate: number) {
  if (couponType === 1) {
    return `满 ${formatCurrency(thresholdAmount)} 减 ${formatCurrency(discountAmount)}`
  }
  if (couponType === 2) {
    return thresholdAmount > 0
      ? `满 ${formatCurrency(thresholdAmount)} 享 ${formatCouponRate(discountRate)}`
      : `${formatCouponRate(discountRate)}`
  }
  if (thresholdAmount > 0) {
    return `满 ${formatCurrency(thresholdAmount)} 减 ${formatCurrency(discountAmount)}`
  }
  return `立减 ${formatCurrency(discountAmount)}`
}

function couponSourceLabel(coupon: UserCouponListItem) {
  return coupon.merchantId === '0' ? '平台券' : `商家 #${coupon.merchantId}`
}

function couponMetaText(coupon: UserCouponListItem) {
  if (coupon.displayStatus === 1) {
    if (coupon.orderNo && coupon.usedAt) {
      return `订单 ${coupon.orderNo} · ${formatDateMinute(coupon.usedAt)} 使用`
    }
    if (coupon.usedAt) {
      return `${formatDateMinute(coupon.usedAt)} 使用`
    }
    return '该优惠券已使用'
  }

  if (coupon.displayStatus === 2) {
    return coupon.expiredAt ? `${formatDateMinute(coupon.expiredAt)} 失效` : '该优惠券已过期'
  }

  if (coupon.status === 1) {
    if (coupon.orderNo && coupon.lockedAt) {
      return `订单 ${coupon.orderNo} · ${formatDateMinute(coupon.lockedAt)} 锁定`
    }
    return '该优惠券正在订单流程中锁定'
  }

  return `${formatDateMinute(coupon.createdAt)} 领取`
}

async function reloadProfile() {
  await profileStore.loadProfile()
}

async function reloadAppointments(page = appointmentPagination.value.page, status = appointmentStatus.value) {
  await profileStore.loadAppointments(page, status)
}

async function reloadTradeOrders(page = tradeOrderPagination.value.page, status = tradeOrderStatus.value) {
  tradeOrderLoading.value = true
  try {
    tradeOrderStatus.value = status
    const result = await getMyTradeOrders({
      pageNum: page,
      pageSize: tradeOrderPagination.value.pageSize,
      status: status || undefined,
    })
    tradeOrders.value = result.items
    tradeOrderPagination.value = {
      page: result.page,
      pageSize: result.pageSize,
      total: result.total,
    }
  } catch (error) {
    tradeOrders.value = []
    ElMessage.error(errorMessageOf(error, '加载订单失败，请稍后重试。'))
  } finally {
    tradeOrderLoading.value = false
  }
}

async function reloadCoupons(page = couponPagination.value.page, status = couponStatus.value) {
  couponLoading.value = true
  try {
    couponStatus.value = status
    const result = await getMyCoupons({
      pageNum: page,
      pageSize: couponPagination.value.pageSize,
      status: Number(status) as 0 | 1 | 2,
    })
    myCoupons.value = result.items
    couponPagination.value = {
      page: result.page,
      pageSize: result.pageSize,
      total: result.total,
    }
  } catch (error) {
    myCoupons.value = []
    ElMessage.error(errorMessageOf(error, '加载我的优惠券失败，请稍后重试。'))
  } finally {
    couponLoading.value = false
  }
}

async function reloadMyReviews() {
  reviewLoading.value = true
  try {
    const result = await getMyReviews({ pageNum: 1, pageSize: 10, sort: 'latest' })
    myReviews.value = result.items
  } catch (error) {
    myReviews.value = []
    ElMessage.error(errorMessageOf(error, '加载我的评价失败，请稍后重试。'))
  } finally {
    reviewLoading.value = false
  }
}

async function uploadAvatar(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return

  avatarUploading.value = true
  avatarUploadMessage.value = ''
  try {
    const avatarUrl = await uploadImageToOss(file, 'USER_AVATAR')
    await updateUserAvatar(avatarUrl)
    await reloadProfile()
    avatarUploadMessage.value = '头像已更新'
    ElMessage.success('头像已更新')
  } catch (error) {
    avatarUploadMessage.value = errorMessageOf(error, '头像上传失败，请稍后重试。')
    ElMessage.error(avatarUploadMessage.value)
  } finally {
    avatarUploading.value = false
    input.value = ''
  }
}

async function cancelAppointment(item: AppointmentListItem) {
  try {
    const { value } = await ElMessageBox.prompt('请输入取消原因（可选）', '取消预约', {
      confirmButtonText: '确认取消',
      cancelButtonText: '再想想',
      inputType: 'textarea',
      inputPlaceholder: '例如：临时有事，需要取消本次预约',
      inputValidator: (nextValue) => (nextValue.length <= 255 ? true : '取消原因不能超过 255 个字'),
    })
    await profileStore.cancelMyAppointment(item.appointmentId, value || '')
    ElMessage.success('预约已取消')
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(errorMessageOf(error, '取消预约失败，请稍后重试。'))
  }
}

function openReschedule(item: AppointmentListItem) {
  rescheduleForm.appointmentId = item.appointmentId
  rescheduleForm.appointmentDate = dateLabel(item.startTime)
  rescheduleForm.startTime = timeLabel(item.startTime)
  rescheduleForm.reason = ''
}

async function submitReschedule() {
  if (!rescheduleForm.appointmentId) return
  if (!rescheduleForm.appointmentDate) {
    ElMessage.warning('请选择新的预约日期')
    return
  }
  if (!rescheduleForm.startTime) {
    ElMessage.warning('请选择新的开始时间')
    return
  }

  try {
    await profileStore.rescheduleMyAppointment(rescheduleForm.appointmentId, {
      appointmentDate: rescheduleForm.appointmentDate,
      startTime: rescheduleForm.startTime,
      reason: rescheduleForm.reason,
    })
    rescheduleForm.appointmentId = ''
    ElMessage.success('预约改期申请已提交')
  } catch (error) {
    ElMessage.error(errorMessageOf(error, '提交改期失败，请稍后重试。'))
  }
}

function resetOrderDialog() {
  selectedAppointmentForOrder.value = null
  orderCouponCandidates.value = []
  selectedOrderCouponId.value = ''
  selectedOrderPreview.value = null
  orderPreviewError.value = ''
  orderDialogLoading.value = false
  orderPreviewLoading.value = false
  orderCreating.value = false
}

async function loadOrderCouponCandidates(appointment: AppointmentListItem) {
  // 下单弹窗必须带上商户上下文，让后端按“商户券 + 平台券开关”一起过滤。
  const result = await getMyCoupons({
    merchantId: appointment.merchantId,
    pageNum: 1,
    pageSize: 100,
    status: 0,
  })

  orderCouponCandidates.value = result.items.filter((coupon) => coupon.status === 0)
}

async function refreshOrderPreview(couponId = selectedOrderCouponId.value) {
  const appointment = selectedAppointmentForOrder.value
  if (!appointment) {
    selectedOrderPreview.value = null
    return false
  }

  orderPreviewLoading.value = true
  orderPreviewError.value = ''
  try {
    selectedOrderPreview.value = await previewTradeOrder({
      appointmentId: appointment.appointmentId,
      couponId: couponId || undefined,
    })
    return true
  } catch (error) {
    selectedOrderPreview.value = null
    orderPreviewError.value = errorMessageOf(error, '订单预览失败，请稍后重试。')
    return false
  } finally {
    orderPreviewLoading.value = false
  }
}

async function openCreateOrderDialog(item: AppointmentListItem) {
  selectedAppointmentForOrder.value = item
  selectedOrderCouponId.value = ''
  selectedOrderPreview.value = null
  orderPreviewError.value = ''
  orderDialogVisible.value = true
  orderDialogLoading.value = true

  try {
    await loadOrderCouponCandidates(item)
  } catch (error) {
    orderCouponCandidates.value = []
    ElMessage.error(errorMessageOf(error, '加载可用优惠券失败，已按不使用优惠券继续。'))
  } finally {
    orderDialogLoading.value = false
  }

  await refreshOrderPreview('')
}

async function changeOrderCoupon(couponId: string) {
  selectedOrderCouponId.value = couponId
  const previewReady = await refreshOrderPreview(couponId)
  if (!previewReady && couponId) {
    ElMessage.error(`${orderPreviewError.value}，已恢复为不使用优惠券。`)
    selectedOrderCouponId.value = ''
    await refreshOrderPreview('')
  }
}

async function focusTradeOrder(orderId?: string) {
  if (!orderId) {
    focusedTradeOrderId.value = ''
    return
  }

  focusedTradeOrderId.value = orderId
  await nextTick()
  const target = document.querySelector<HTMLElement>(`[data-order-id="${orderId}"]`)
  if (typeof target?.scrollIntoView === 'function') {
    target.scrollIntoView({ behavior: 'smooth', block: 'center' })
  }
}

async function submitOrderFromAppointment() {
  const appointment = selectedAppointmentForOrder.value
  if (!appointment) return

  orderCreating.value = true
  let createdOrder: { orderId: string; orderNo: string } | null = null
  try {
    let result = await createTradeOrder({
      appointmentId: appointment.appointmentId,
      couponId: selectedOrderCouponId.value || undefined,
      userRemark: appointment.userRemark || undefined,
    })
    if (result.requestStatus === 'FAILED') {
      throw new Error(result.message || '创建订单失败，请稍后重试。')
    }
    if (result.requestStatus === 'PROCESSING' && result.requestId) {
      ElMessage.info('秒杀订单已受理，正在确认建单结果...')
      result = await waitForTradeOrderCreate(result.requestId)
    }
    if (result.requestStatus === 'FAILED') {
      throw new Error(result.message || '创建订单失败，请稍后重试。')
    }
    if (!result.orderId) {
      throw new Error('订单请求仍在处理中，请到“我的订单”刷新查看。')
    }
    createdOrder = {
      orderId: result.orderId,
      orderNo: result.orderNo,
    }

    const payResult = await payTradeOrder(result.orderId, 'MOCK')
    await ElMessageBox.confirm(
      `订单号：${result.orderNo || result.orderId}\n支付单号：${payResult.payNo}\n支付金额：${formatCurrency(payResult.payAmount)}\n这是 MOCK 支付，点击确认后将模拟支付成功。`,
      '确认并支付',
      {
        confirmButtonText: '确认支付',
        cancelButtonText: '稍后支付',
        type: 'warning',
        customClass: 'whitespace-pre-line',
      },
    )
    await mockPaymentCallback({
      payNo: payResult.payNo,
      success: true,
      notifyContent: '用户在订单弹窗完成 MOCK 支付',
    })
    orderDialogVisible.value = false
    await switchTab('orders')
    await reloadTradeOrders(1, '')
    await reloadAppointments(appointmentPagination.value.page, appointmentStatus.value)
    await focusTradeOrder(result.orderId)
    ElMessage.success('支付成功，订单已更新')
  } catch (error) {
    if ((error === 'cancel' || error === 'close') && createdOrder) {
      orderDialogVisible.value = false
      await switchTab('orders')
      await reloadTradeOrders(1, '')
      await reloadAppointments(appointmentPagination.value.page, appointmentStatus.value)
      await focusTradeOrder(createdOrder.orderId)
      ElMessage.warning('订单已创建，可稍后支付')
      return
    }
    if (createdOrder) {
      orderDialogVisible.value = false
      await switchTab('orders')
      await reloadTradeOrders(1, '')
      await reloadAppointments(appointmentPagination.value.page, appointmentStatus.value)
      await focusTradeOrder(createdOrder.orderId)
      ElMessage.warning('订单已创建，但拉起支付失败，请到“我的订单”继续支付')
      return
    }
    ElMessage.error(errorMessageOf(error, '创建订单失败，请稍后重试。'))
  } finally {
    orderCreating.value = false
  }
}

async function waitForTradeOrderCreate(requestId: string) {
  for (let attempt = 0; attempt < orderCreatePollMaxAttempts; attempt += 1) {
    if (attempt > 0) {
      await new Promise((resolve) => window.setTimeout(resolve, orderCreatePollDelayMs))
    }

    const result = await getTradeOrderCreateRequest(requestId)
    if (result.requestStatus !== 'PROCESSING') {
      return result
    }
  }

  throw new Error('建单请求仍在处理中，请稍后到“我的订单”查看结果。')
}

async function openLinkedOrder(item: AppointmentListItem) {
  if (!item.tradeOrderId) return
  await switchTab('orders')
  await reloadTradeOrders(1, '')
  await focusTradeOrder(item.tradeOrderId)
}

async function payOrder(item: TradeOrderListItem) {
  try {
    const payResult = await payTradeOrder(item.orderId, 'MOCK')
    await ElMessageBox.confirm(
      `支付单号：${payResult.payNo}\n支付金额：${formatCurrency(payResult.payAmount)}\n这是 MOCK 支付，点击确认后将模拟支付成功。`,
      '模拟支付',
      {
        confirmButtonText: '模拟支付成功',
        cancelButtonText: '暂不支付',
        type: 'warning',
        customClass: 'whitespace-pre-line',
      },
    )
    await mockPaymentCallback({
      payNo: payResult.payNo,
      success: true,
      notifyContent: '用户在前端完成 MOCK 支付',
    })
    ElMessage.success('支付成功，订单已更新')
    await reloadTradeOrders()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(errorMessageOf(error, '支付失败，请稍后重试。'))
  }
}

async function cancelOrder(item: TradeOrderListItem) {
  try {
    const { value } = await ElMessageBox.prompt('请输入取消原因（可选）', '取消订单', {
      confirmButtonText: '确认取消',
      cancelButtonText: '返回',
      inputType: 'textarea',
      inputPlaceholder: '例如：暂时不需要该服务',
      inputValidator: (nextValue) => (nextValue.length <= 255 ? true : '取消原因不能超过 255 个字'),
    })
    await cancelTradeOrder(item.orderId, value || '')
    ElMessage.success('订单已取消')
    await reloadTradeOrders()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(errorMessageOf(error, '取消订单失败，请稍后重试。'))
  }
}

async function refundOrder(item: TradeOrderListItem) {
  try {
    const { value } = await ElMessageBox.prompt('请输入退款原因', '申请退款', {
      confirmButtonText: '提交退款',
      cancelButtonText: '取消',
      inputType: 'textarea',
      inputPlaceholder: '请说明退款原因',
      inputValidator: (nextValue) => {
        if (!nextValue.trim()) return '退款原因不能为空'
        if (nextValue.length > 255) return '退款原因不能超过 255 个字'
        return true
      },
    })
    await applyTradeRefund(item.orderId, value)
    ElMessage.success('退款申请已提交，等待平台审核')
    await reloadTradeOrders()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(errorMessageOf(error, '申请退款失败，请稍后重试。'))
  }
}

async function openReviewOrder(item: TradeOrderListItem) {
  try {
    const detail = await getTradeOrderDetail(item.orderId)
    selectedReviewOrder.value = detail
    reviewForm.orderId = detail.orderId
    reviewForm.overallScore = 5
    reviewForm.serviceScore = 5
    reviewForm.attitudeScore = 5
    reviewForm.environmentScore = 5
    reviewForm.onTimeScore = 5
    reviewForm.content = ''
    reviewForm.mediaUrls = []
    reviewForm.anonymousFlag = false
    switchTab('reviews')
  } catch (error) {
    ElMessage.error(errorMessageOf(error, '加载订单详情失败，暂时不能评价。'))
  }
}

async function uploadReviewMedia(event: Event) {
  const input = event.target as HTMLInputElement
  const files = Array.from(input.files || [])
  if (!files.length) return

  const remaining = 9 - reviewForm.mediaUrls.length
  if (remaining <= 0) {
    ElMessage.warning('评价图片最多上传 9 张')
    input.value = ''
    return
  }

  reviewUploading.value = true
  try {
    for (const file of files.slice(0, remaining)) {
      const url = await uploadImageToOss(file, 'REVIEW_MEDIA')
      reviewForm.mediaUrls.push(url)
    }
    ElMessage.success('评价图片已上传')
  } catch (error) {
    ElMessage.error(errorMessageOf(error, '评价图片上传失败，请稍后重试。'))
  } finally {
    reviewUploading.value = false
    input.value = ''
  }
}

function removeReviewMedia(index: number) {
  reviewForm.mediaUrls.splice(index, 1)
}

async function submitReview() {
  if (!reviewForm.orderId) return
  if (reviewForm.overallScore < 1 || reviewForm.overallScore > 5) {
    ElMessage.warning('请选择 1 到 5 星的总体评分')
    return
  }
  if (reviewForm.content.length > 1000) {
    ElMessage.warning('评价内容不能超过 1000 个字')
    return
  }

  reviewSubmitting.value = true
  try {
    await createReview({
      orderId: reviewForm.orderId,
      overallScore: reviewForm.overallScore,
      serviceScore: reviewForm.serviceScore,
      attitudeScore: reviewForm.attitudeScore,
      environmentScore: reviewForm.environmentScore,
      onTimeScore: reviewForm.onTimeScore,
      content: reviewForm.content,
      mediaUrls: reviewForm.mediaUrls,
      anonymousFlag: reviewForm.anonymousFlag,
    })
    ElMessage.success('评价已提交，感谢你的反馈')
    selectedReviewOrder.value = null
    await reloadMyReviews()
  } catch (error) {
    ElMessage.error(errorMessageOf(error, '提交评价失败，请稍后重试。'))
  } finally {
    reviewSubmitting.value = false
  }
}

onMounted(async () => {
  await reloadProfile()
  await reloadAppointments(1, '')
  await reloadTradeOrders(1, '')
  await reloadMyReviews()
  if (activeTab.value === 'coupons') {
    await reloadCoupons(1, couponStatus.value)
  }
})
</script>

<template>
  <section class="section-block">
    <div class="page-shell space-y-6">
      <article v-if="loading && !profile" class="surface-card p-6 sm:p-8">
        <div class="h-8 w-40 animate-pulse rounded-2xl bg-[color:var(--surface-muted)]" />
        <div class="mt-6 grid gap-4 sm:grid-cols-2">
          <div v-for="item in 8" :key="item" class="h-16 animate-pulse rounded-2xl bg-[color:var(--surface-muted)]" />
        </div>
      </article>

      <article v-else-if="errorMessage && !profile" class="surface-card mx-auto max-w-2xl rounded-[28px] p-8 text-center">
        <h1 class="text-3xl font-semibold text-[color:var(--ink)]">用户信息加载失败</h1>
        <p class="mt-4 text-sm leading-7 text-[color:var(--copy)]">{{ errorMessage }}</p>
        <button type="button" class="primary-button mt-6" @click="reloadProfile">重新加载</button>
      </article>

      <article v-else-if="profile" class="surface-card p-6 sm:p-8">
        <div class="rounded-[28px] bg-[linear-gradient(135deg,#1f2937_0%,#8c5a2b_55%,#f1ddc4_100%)] p-6 text-white sm:p-8">
          <div class="flex flex-wrap items-center justify-between gap-4">
            <div class="flex flex-wrap items-center gap-4">
              <div v-if="!profile.avatar" class="flex h-16 w-16 items-center justify-center rounded-full bg-white/20 text-xl font-semibold">
                {{ avatarText }}
              </div>
              <img v-else :src="profile.avatar" alt="用户头像" class="h-16 w-16 rounded-full object-cover">
              <div>
                <h1 class="text-3xl font-semibold">{{ profile.nickname || profile.username || '用户资料' }}</h1>
                <p class="mt-2 text-sm text-white/85">账号资料、订单、券包和评价都在这里统一查看。</p>
              </div>
            </div>
            <label class="inline-flex cursor-pointer items-center rounded-2xl bg-white/15 px-4 py-3 text-sm font-semibold text-white transition hover:bg-white/25">
              <input class="sr-only" type="file" accept="image/jpeg,image/png,image/webp" :disabled="avatarUploading" @change="uploadAvatar">
              {{ avatarUploading ? '头像上传中...' : '更换头像' }}
            </label>
          </div>
          <p v-if="avatarUploadMessage" class="mt-4 text-sm text-white/90">{{ avatarUploadMessage }}</p>
        </div>

        <div class="mt-6 grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          <article v-for="item in detailRows" :key="item.label" class="rounded-[24px] border border-[color:var(--line)] bg-[color:var(--surface-muted)] p-4">
            <p class="text-sm text-[color:var(--copy)]">{{ item.label }}</p>
            <p class="mt-2 break-all text-base font-semibold text-[color:var(--ink)]">{{ item.value }}</p>
          </article>
        </div>

        <div class="mt-6 flex flex-wrap gap-2">
          <button
            v-for="tab in sectionTabs"
            :key="tab.value"
            type="button"
            class="rounded-full border px-4 py-2 text-sm font-semibold transition"
            :class="activeTab === tab.value ? 'border-[color:var(--brand)] bg-[rgba(183,121,62,0.12)] text-[color:var(--brand-deep)]' : 'border-[color:var(--line)] bg-white text-[color:var(--copy)]'"
            @click="switchTab(tab.value)"
          >
            {{ tab.label }}
          </button>
        </div>
      </article>

      <EmptyState
        v-else
        title="暂无用户信息"
        description="当前没有可展示的资料，请稍后重试。"
        action-label="重新加载"
        @action="reloadProfile"
      />

      <article v-if="activeTab === 'appointments'" class="surface-card p-6">
        <div class="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
          <div>
            <h2 class="text-xl font-semibold text-[color:var(--ink)]">我的预约</h2>
            <p class="mt-1 text-sm text-[color:var(--copy)]">来自 hs-appointment 的真实预约记录。</p>
          </div>
          <select class="app-select md:w-48" :value="appointmentStatus" @change="reloadAppointments(1, ($event.target as HTMLSelectElement).value)">
            <option value="">全部状态</option>
            <option value="PENDING_CONFIRM">待商家确认</option>
            <option value="CONFIRMED">已确认</option>
            <option value="REJECTED">已拒绝</option>
            <option value="CANCELLED">已取消</option>
            <option value="COMPLETED">已完成</option>
            <option value="NO_SHOW">爽约</option>
          </select>
        </div>

        <div v-if="appointments.length" class="mt-5 space-y-3">
          <article v-for="item in appointments" :key="item.appointmentId" class="rounded-[24px] border border-[color:var(--line)] bg-white/80 p-4">
            <div class="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
              <div>
                <p class="font-semibold text-[color:var(--ink)]">预约号 {{ item.appointmentNo || item.appointmentId }}</p>
                <p class="mt-1 text-sm text-[color:var(--copy)]">
                  服务 #{{ item.serviceId }} · {{ dateLabel(item.startTime) }} {{ timeLabel(item.startTime) }}-{{ timeLabel(item.endTime) }}
                </p>
                <p class="mt-1 text-sm text-[color:var(--copy)]">{{ item.isHomeService ? '上门服务' : '到店服务' }}</p>
                <p v-if="item.tradeOrderId" class="mt-1 text-sm text-[color:var(--copy)]">关联订单 {{ item.tradeOrderNo || item.tradeOrderId }}</p>
              </div>
              <div class="flex flex-wrap gap-2">
                <span class="tag-chip">{{ appointmentDisplayStatus(item) }}</span>
                <button v-if="canCreateOrder(item)" class="primary-button px-3 py-2 text-xs" type="button" @click="openCreateOrderDialog(item)">生成订单</button>
                <button v-if="canViewOrder(item)" class="primary-button px-3 py-2 text-xs" type="button" @click="openLinkedOrder(item)">查看订单</button>
                <button v-if="canCancel(item)" class="secondary-button px-3 py-2 text-xs" type="button" @click="openReschedule(item)">改期</button>
                <button v-if="canCancel(item)" class="secondary-button px-3 py-2 text-xs" type="button" @click="cancelAppointment(item)">取消</button>
              </div>
            </div>
          </article>
        </div>
        <EmptyState v-else class="mt-5" title="还没有预约记录" description="提交预约后会在这里集中展示。" />

        <div class="mt-5 flex items-center justify-end gap-2 text-sm text-[color:var(--copy)]">
          <span>第 {{ appointmentPagination.page }} / {{ totalPages }} 页</span>
          <button class="secondary-button px-3 py-2 text-xs" type="button" :disabled="appointmentPagination.page <= 1" @click="reloadAppointments(appointmentPagination.page - 1)">
            上一页
          </button>
          <button class="secondary-button px-3 py-2 text-xs" type="button" :disabled="appointmentPagination.page >= totalPages" @click="reloadAppointments(appointmentPagination.page + 1)">
            下一页
          </button>
        </div>
      </article>

      <article v-if="activeTab === 'orders'" class="surface-card p-6">
        <div class="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
          <div>
            <h2 class="text-xl font-semibold text-[color:var(--ink)]">我的订单</h2>
            <p class="mt-1 text-sm text-[color:var(--copy)]">来自 hs-trade 的真实交易订单。预约确认后，可以先预览再选择优惠券创建订单。</p>
          </div>
          <select class="app-select md:w-48" :value="tradeOrderStatus" @change="reloadTradeOrders(1, ($event.target as HTMLSelectElement).value)">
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
        </div>

        <div v-if="tradeOrders.length" class="mt-5 space-y-3">
          <article
            v-for="item in tradeOrders"
            :key="item.orderId"
            :data-order-id="item.orderId"
            class="rounded-[24px] border p-4 transition"
            :class="item.orderId === focusedTradeOrderId ? 'border-[color:var(--brand)] bg-[rgba(183,121,62,0.08)] shadow-[0_0_0_1px_rgba(183,121,62,0.18)]' : 'border-[color:var(--line)] bg-white/80'"
          >
            <div class="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
              <div>
                <p class="font-semibold text-[color:var(--ink)]">订单号 {{ item.orderNo || item.orderId }}</p>
                <p class="mt-1 text-sm text-[color:var(--copy)]">
                  预约 #{{ item.appointmentId }} · 商家 #{{ item.merchantId }} · {{ formatCurrency(item.payableAmount) }}
                </p>
                <p class="mt-1 text-sm text-[color:var(--copy)]">
                  已支付 {{ formatCurrency(item.paidAmount) }} · 创建于 {{ formatDateTime(item.createdAt) }}
                </p>
              </div>
              <div class="flex flex-wrap gap-2">
                <span class="tag-chip">{{ tradeStatusLabel(item.status) }}</span>
                <button v-if="canPayOrder(item)" class="primary-button px-3 py-2 text-xs" type="button" @click="payOrder(item)">去支付</button>
                <button v-if="canCancelOrder(item)" class="secondary-button px-3 py-2 text-xs" type="button" @click="cancelOrder(item)">取消订单</button>
                <button v-if="canRefundOrder(item)" class="secondary-button px-3 py-2 text-xs" type="button" @click="refundOrder(item)">申请退款</button>
                <button v-if="canReviewOrder(item)" class="primary-button px-3 py-2 text-xs" type="button" @click="openReviewOrder(item)">去评价</button>
              </div>
            </div>
          </article>
        </div>
        <EmptyState v-else class="mt-5" title="还没有订单记录" description="商家确认预约后，你可以在预约记录中生成订单。" />

        <div class="mt-5 flex items-center justify-end gap-2 text-sm text-[color:var(--copy)]">
          <span>{{ tradeOrderLoading ? '加载中...' : `第 ${tradeOrderPagination.page} / ${orderTotalPages} 页` }}</span>
          <button class="secondary-button px-3 py-2 text-xs" type="button" :disabled="tradeOrderPagination.page <= 1" @click="reloadTradeOrders(tradeOrderPagination.page - 1)">
            上一页
          </button>
          <button class="secondary-button px-3 py-2 text-xs" type="button" :disabled="tradeOrderPagination.page >= orderTotalPages" @click="reloadTradeOrders(tradeOrderPagination.page + 1)">
            下一页
          </button>
        </div>
      </article>

      <article v-if="activeTab === 'coupons'" class="surface-card p-6">
        <div class="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
          <div>
            <h2 class="text-xl font-semibold text-[color:var(--ink)]">我的券包</h2>
            <p class="mt-1 text-sm text-[color:var(--copy)]">查看真实券包状态，并在预约确认后为订单选择可用优惠券。</p>
          </div>
          <select class="app-select md:w-48" :value="couponStatus" @change="reloadCoupons(1, ($event.target as HTMLSelectElement).value as CouponFilterValue)">
            <option value="0">可用 / 锁定中</option>
            <option value="1">已使用</option>
            <option value="2">已过期</option>
          </select>
        </div>

        <div v-if="couponLoading && !myCoupons.length" class="mt-5 grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          <div v-for="item in 6" :key="item" class="h-44 animate-pulse rounded-[24px] bg-[color:var(--surface-muted)]" />
        </div>
        <div v-else-if="myCoupons.length" class="mt-5 grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          <article v-for="coupon in myCoupons" :key="coupon.userCouponId" class="rounded-[24px] border border-[color:var(--line)] bg-white p-5">
            <div class="flex items-start justify-between gap-3">
              <div>
                <p class="text-sm text-[color:var(--copy)]">{{ couponSourceLabel(coupon) }}</p>
                <h3 class="mt-2 text-xl font-semibold text-[color:var(--ink)]">{{ coupon.title }}</h3>
              </div>
              <span class="rounded-full px-3 py-1 text-xs font-semibold" :class="couponStatusClass(coupon.displayStatus, coupon.status)">
                {{ couponStatusLabel(coupon.displayStatus, coupon.status) }}
              </span>
            </div>
            <p class="mt-5 text-2xl font-semibold text-[color:var(--brand-deep)]">
              {{ couponDiscountText(coupon.couponType, coupon.thresholdAmount, coupon.discountAmount, coupon.discountRate) }}
            </p>
            <div class="mt-5 rounded-[20px] border border-dashed border-[color:var(--line)] bg-[color:var(--surface-muted)] px-4 py-3 text-sm text-[color:var(--copy)]">
              <p>有效期：{{ formatDateMinute(coupon.validStartTime) }} 至 {{ formatDateMinute(coupon.validEndTime) }}</p>
              <p class="mt-1">{{ couponMetaText(coupon) }}</p>
            </div>
          </article>
        </div>
        <EmptyState v-else class="mt-5" title="当前没有可展示的优惠券" description="切换筛选状态后，会在这里展示真实的用户券数据。" />

        <div class="mt-5 flex items-center justify-end gap-2 text-sm text-[color:var(--copy)]">
          <span>{{ couponLoading ? '加载中...' : `第 ${couponPagination.page} / ${couponTotalPages} 页` }}</span>
          <button class="secondary-button px-3 py-2 text-xs" type="button" :disabled="couponPagination.page <= 1" @click="reloadCoupons(couponPagination.page - 1)">
            上一页
          </button>
          <button class="secondary-button px-3 py-2 text-xs" type="button" :disabled="couponPagination.page >= couponTotalPages" @click="reloadCoupons(couponPagination.page + 1)">
            下一页
          </button>
        </div>
      </article>

      <template v-if="activeTab === 'reviews'">
        <article v-if="selectedReviewOrder" class="surface-card p-6">
          <div class="flex flex-col gap-3 md:flex-row md:items-start md:justify-between">
            <div>
              <p class="text-sm font-semibold uppercase tracking-[0.2em] text-[color:var(--brand-deep)]">REVIEW</p>
              <h2 class="mt-2 text-xl font-semibold text-[color:var(--ink)]">评价本次服务</h2>
              <p class="mt-1 text-sm text-[color:var(--copy)]">
                {{ selectedReviewOrder.serviceName || `订单 ${selectedReviewOrder.orderNo || selectedReviewOrder.orderId}` }}
              </p>
            </div>
            <button class="secondary-button px-3 py-2 text-xs" type="button" @click="selectedReviewOrder = null">收起</button>
          </div>

          <div class="mt-5 grid gap-4 md:grid-cols-5">
            <label>
              <span class="app-label">总体评分</span>
              <select v-model.number="reviewForm.overallScore" class="app-select">
                <option v-for="score in [5, 4, 3, 2, 1]" :key="score" :value="score">{{ score }} 星</option>
              </select>
            </label>
            <label>
              <span class="app-label">服务质量</span>
              <select v-model.number="reviewForm.serviceScore" class="app-select">
                <option v-for="score in [5, 4, 3, 2, 1]" :key="score" :value="score">{{ score }} 星</option>
              </select>
            </label>
            <label>
              <span class="app-label">服务态度</span>
              <select v-model.number="reviewForm.attitudeScore" class="app-select">
                <option v-for="score in [5, 4, 3, 2, 1]" :key="score" :value="score">{{ score }} 星</option>
              </select>
            </label>
            <label>
              <span class="app-label">环境体验</span>
              <select v-model.number="reviewForm.environmentScore" class="app-select">
                <option v-for="score in [5, 4, 3, 2, 1]" :key="score" :value="score">{{ score }} 星</option>
              </select>
            </label>
            <label>
              <span class="app-label">准时程度</span>
              <select v-model.number="reviewForm.onTimeScore" class="app-select">
                <option v-for="score in [5, 4, 3, 2, 1]" :key="score" :value="score">{{ score }} 星</option>
              </select>
            </label>
          </div>

          <label class="mt-4 block">
            <span class="app-label">评价内容</span>
            <textarea v-model="reviewForm.content" class="app-textarea min-h-[120px]" maxlength="1000" placeholder="说说这次理发体验，能帮助其他用户更放心地预约。" />
          </label>

          <div class="mt-4 rounded-[24px] border border-[color:var(--line)] bg-[color:var(--surface-muted)] p-4">
            <div class="flex flex-wrap items-center gap-3">
              <label class="secondary-button cursor-pointer">
                <input class="sr-only" type="file" accept="image/jpeg,image/png,image/webp" multiple :disabled="reviewUploading" @change="uploadReviewMedia">
                {{ reviewUploading ? '上传中...' : '上传评价图片' }}
              </label>
              <label class="inline-flex items-center gap-2 text-sm text-[color:var(--copy)]">
                <input v-model="reviewForm.anonymousFlag" type="checkbox">
                匿名展示
              </label>
              <span class="text-xs text-[color:var(--muted)]">最多 9 张，支持 jpg/png/webp。</span>
            </div>
            <div v-if="reviewForm.mediaUrls.length" class="mt-4 grid gap-3 sm:grid-cols-3 md:grid-cols-5">
              <figure v-for="(url, index) in reviewForm.mediaUrls" :key="url" class="relative overflow-hidden rounded-2xl border border-[color:var(--line)] bg-white">
                <img :src="url" alt="评价图片预览" class="aspect-square w-full object-cover">
                <button class="absolute right-2 top-2 rounded-full bg-white/90 px-2 py-1 text-xs font-semibold text-red-600" type="button" @click="removeReviewMedia(index)">删除</button>
              </figure>
            </div>
          </div>

          <div class="mt-5 flex flex-wrap gap-3">
            <button class="primary-button" type="button" :disabled="reviewSubmitting" @click="submitReview">
              {{ reviewSubmitting ? '提交中...' : '提交评价' }}
            </button>
            <button class="secondary-button" type="button" @click="selectedReviewOrder = null">取消</button>
          </div>
        </article>

        <article class="surface-card p-6">
          <div class="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
            <div>
              <h2 class="text-xl font-semibold text-[color:var(--ink)]">我的评价</h2>
              <p class="mt-1 text-sm text-[color:var(--copy)]">来自 hs-review 的真实评价记录。</p>
            </div>
            <button class="secondary-button px-3 py-2 text-xs" type="button" @click="reloadMyReviews">
              {{ reviewLoading ? '加载中...' : '刷新评价' }}
            </button>
          </div>
          <div v-if="myReviews.length" class="mt-5 space-y-3">
            <article v-for="review in myReviews" :key="review.reviewId" class="rounded-[24px] border border-[color:var(--line)] bg-white/80 p-4">
              <div class="flex flex-col gap-3 md:flex-row md:items-start md:justify-between">
                <div>
                  <p class="font-semibold text-[color:var(--ink)]">{{ review.serviceName || `服务 #${review.serviceId}` }}</p>
                  <p class="mt-1 text-sm text-[color:var(--copy)]">{{ review.overallScore }} 星 · {{ formatDateTime(review.createdAt) }}</p>
                  <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">{{ review.content || '用户暂未填写文字评价' }}</p>
                </div>
                <span class="tag-chip">{{ review.status === 'HIDDEN' ? '已隐藏' : '展示中' }}</span>
              </div>
              <div v-if="review.mediaUrls.length" class="mt-3 flex flex-wrap gap-2">
                <img v-for="url in review.mediaUrls" :key="url" :src="url" alt="评价图片" class="h-16 w-16 rounded-2xl object-cover">
              </div>
              <p v-if="review.reply?.content" class="mt-3 rounded-2xl bg-[color:var(--surface-muted)] p-3 text-sm text-[color:var(--copy)]">
                商家回复：{{ review.reply.content }}
              </p>
            </article>
          </div>
          <EmptyState v-else class="mt-5" title="还没有评价记录" description="完成订单后，可以在订单卡片中提交评价。" />
        </article>
      </template>

      <article v-if="activeTab === 'appointments' && rescheduleForm.appointmentId" class="surface-card p-6">
        <h2 class="text-xl font-semibold text-[color:var(--ink)]">预约改期</h2>
        <div class="mt-5 grid gap-4 md:grid-cols-3">
          <label>
            <span class="app-label">新日期</span>
            <input v-model="rescheduleForm.appointmentDate" class="app-input" type="date">
          </label>
          <label>
            <span class="app-label">新开始时间</span>
            <input v-model="rescheduleForm.startTime" class="app-input" type="time">
          </label>
          <label>
            <span class="app-label">原因</span>
            <input v-model="rescheduleForm.reason" class="app-input" maxlength="255" type="text">
          </label>
        </div>
        <div class="mt-5 flex gap-3">
          <button class="primary-button" type="button" @click="submitReschedule">提交改期</button>
          <button class="secondary-button" type="button" @click="rescheduleForm.appointmentId = ''">取消</button>
        </div>
      </article>

      <ElDialog v-model="orderDialogVisible" title="生成订单并选择优惠券" width="720px" destroy-on-close @closed="resetOrderDialog">
        <div v-if="selectedAppointmentForOrder" class="space-y-5">
          <div class="rounded-[20px] bg-[color:var(--surface-muted)] px-4 py-4 text-sm text-[color:var(--copy)]">
            <p>预约号：{{ selectedAppointmentForOrder.appointmentNo || selectedAppointmentForOrder.appointmentId }}</p>
            <p class="mt-1">
              服务 #{{ selectedAppointmentForOrder.serviceId }} · {{ dateLabel(selectedAppointmentForOrder.startTime) }}
              {{ timeLabel(selectedAppointmentForOrder.startTime) }}-{{ timeLabel(selectedAppointmentForOrder.endTime) }}
            </p>
            <p class="mt-1">{{ selectedAppointmentForOrder.isHomeService ? '上门服务' : '到店服务' }}</p>
          </div>

          <div>
            <div class="flex items-center justify-between gap-3">
              <h3 class="text-base font-semibold text-[color:var(--ink)]">选择优惠券</h3>
              <span class="text-xs text-[color:var(--muted)]">{{ orderDialogLoading ? '加载优惠券中...' : `可选 ${availableOrderCoupons.length} 张` }}</span>
            </div>

            <div class="mt-3 grid gap-3 md:grid-cols-2">
              <label class="cursor-pointer">
                <input class="sr-only" type="radio" name="order-coupon" :checked="selectedOrderCouponId === ''" @change="changeOrderCoupon('')">
                <div class="rounded-[20px] border px-4 py-4" :class="selectedOrderCouponId === '' ? 'border-[color:var(--brand)] bg-[rgba(183,121,62,0.08)]' : 'border-[color:var(--line)] bg-white'">
                  <p class="text-sm font-semibold text-[color:var(--ink)]">不使用优惠券</p>
                  <p class="mt-2 text-sm text-[color:var(--copy)]">按原价创建订单，后续可直接进入支付。</p>
                </div>
              </label>

              <label v-for="coupon in availableOrderCoupons" :key="coupon.userCouponId" class="cursor-pointer">
                <input class="sr-only" type="radio" name="order-coupon" :checked="selectedOrderCouponId === coupon.userCouponId" @change="changeOrderCoupon(coupon.userCouponId)">
                <div class="rounded-[20px] border px-4 py-4" :class="selectedOrderCouponId === coupon.userCouponId ? 'border-[color:var(--brand)] bg-[rgba(183,121,62,0.08)]' : 'border-[color:var(--line)] bg-white'">
                  <div class="flex items-start justify-between gap-3">
                    <div>
                      <p class="text-sm text-[color:var(--copy)]">{{ couponSourceLabel(coupon) }}</p>
                      <p class="mt-1 font-semibold text-[color:var(--ink)]">{{ coupon.title }}</p>
                    </div>
                    <span class="rounded-full px-3 py-1 text-xs font-semibold" :class="couponStatusClass(coupon.displayStatus, coupon.status)">
                      {{ couponStatusLabel(coupon.displayStatus, coupon.status) }}
                    </span>
                  </div>
                  <p class="mt-3 text-base font-semibold text-[color:var(--brand-deep)]">
                    {{ couponDiscountText(coupon.couponType, coupon.thresholdAmount, coupon.discountAmount, coupon.discountRate) }}
                  </p>
                  <p class="mt-2 text-sm text-[color:var(--copy)]">有效至 {{ formatDateMinute(coupon.validEndTime) }}</p>
                </div>
              </label>
            </div>

            <p v-if="!orderDialogLoading && !availableOrderCoupons.length" class="mt-3 text-sm text-[color:var(--copy)]">
              当前没有适用于该商家或平台的可用优惠券，可以直接按原价生成订单。
            </p>
          </div>

          <div class="rounded-[20px] border border-[color:var(--line)] bg-white px-4 py-4">
            <div class="flex items-center justify-between gap-3">
              <h3 class="text-base font-semibold text-[color:var(--ink)]">订单预览</h3>
              <span class="text-xs text-[color:var(--muted)]">{{ orderPreviewLoading ? '重新计算中...' : selectedOrderCoupon ? '已应用选中优惠券' : '未使用优惠券' }}</span>
            </div>
            <p class="mt-2 text-sm text-[color:var(--copy)]">
              确认后将先创建订单，再立即进入 MOCK 支付；如果本次先不支付，订单会保留在“我的订单”里。
            </p>

            <p v-if="orderPreviewError" class="mt-3 rounded-2xl bg-red-50 px-4 py-3 text-sm text-[color:var(--danger)]">
              {{ orderPreviewError }}
            </p>

            <div v-if="selectedOrderPreview" class="mt-4 space-y-3 text-sm text-[color:var(--copy)]">
              <div class="flex items-center justify-between">
                <span>服务金额</span>
                <strong class="text-[color:var(--ink)]">{{ formatCurrency(selectedOrderPreview.totalAmount) }}</strong>
              </div>
              <div class="flex items-center justify-between">
                <span>优惠抵扣</span>
                <strong class="text-emerald-700">-{{ formatCurrency(selectedOrderPreview.discountAmount) }}</strong>
              </div>
              <div class="flex items-center justify-between border-t border-[color:var(--line)] pt-3">
                <span class="font-semibold text-[color:var(--ink)]">应付金额</span>
                <strong class="text-xl text-[color:var(--ink)]">{{ formatCurrency(selectedOrderPreview.payableAmount) }}</strong>
              </div>
            </div>
            <p v-else-if="orderPreviewLoading" class="mt-4 text-sm text-[color:var(--copy)]">正在加载订单预览...</p>
          </div>
        </div>

        <template #footer>
          <div class="flex justify-end gap-3">
            <button class="secondary-button" type="button" @click="orderDialogVisible = false">取消</button>
            <button class="primary-button" type="button" :disabled="orderDialogLoading || orderPreviewLoading || orderCreating || !selectedOrderPreview" @click="submitOrderFromAppointment">
              {{ orderCreating ? '创建并支付中...' : '确认并支付' }}
            </button>
          </div>
        </template>
      </ElDialog>
    </div>
  </section>
</template>
