import { ref } from 'vue'
import { defineStore } from 'pinia'

import {
  approveAdminCatalogService,
  deleteMerchantService,
  getAdminCatalogServices,
  getAdminMerchants,
  getAdminOrders,
  getAdminOverview,
  getAdminServices,
  getAdminUsers,
  getMerchantChatSessions,
  getMerchantCoupons,
  getMerchantOrders,
  getMerchantOverview,
  getMerchantOwnServices,
  getMerchantProfile,
  getPlatformSettings,
  publishMerchantService,
  rejectAdminCatalogService,
  saveMerchantService,
  savePlatformSettings,
  unpublishMerchantService,
  updateMerchantService,
  updateMerchantProfile,
} from '@/api'
import { NotImplementedApiError } from '@/api/errors'
import type {
  AdminCatalogServiceQuery,
  AdminCatalogServiceRow,
  AdminDashboardData,
  AdminMerchantRow,
  AdminServiceRow,
  AdminUserRow,
  ChatSession,
  CouponSummary,
  MerchantDashboardData,
  MerchantOwnedService,
  MerchantProfile,
  MerchantServiceInput,
  OrderSummary,
  PlatformSettings,
} from '@/types/models'

export const useDashboardStore = defineStore('dashboard', () => {
  const merchantOverview = ref<MerchantDashboardData | null>(null)
  const merchantServices = ref<MerchantOwnedService[]>([])
  const merchantServicePagination = ref({
    page: 1,
    pageSize: 10,
    total: 0,
  })
  const merchantCoupons = ref<CouponSummary[]>([])
  const merchantOrders = ref<OrderSummary[]>([])
  const merchantSessions = ref<ChatSession[]>([])
  const merchantProfile = ref<MerchantProfile | null>(null)

  const adminOverview = ref<AdminDashboardData | null>(null)
  const adminUsers = ref<AdminUserRow[]>([])
  const adminMerchants = ref<AdminMerchantRow[]>([])
  const adminServices = ref<AdminServiceRow[]>([])
  const adminCatalogServices = ref<AdminCatalogServiceRow[]>([])
  const adminCatalogQuery = ref<AdminCatalogServiceQuery>({
    pageNum: 1,
    pageSize: 10,
    keyword: '',
    auditStatus: '',
    publishStatus: '',
    merchantId: '',
  })
  const adminCatalogPagination = ref({
    page: 1,
    pageSize: 10,
    total: 0,
  })
  const adminOrders = ref<OrderSummary[]>([])
  const platformSettings = ref<PlatformSettings | null>(null)
  const loading = ref(false)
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

  async function loadMerchantWorkspace() {
    loading.value = true
    resetFeedback()
    try {
      const [overview, servicesData, ordersData] = await Promise.all([
        getMerchantOverview(),
        getMerchantOwnServices(merchantServicePagination.value.page, merchantServicePagination.value.pageSize),
        getMerchantOrders(),
      ])
      merchantOverview.value = overview
      merchantServices.value = servicesData.items
      merchantServicePagination.value = {
        page: servicesData.page,
        pageSize: servicesData.pageSize,
        total: servicesData.total,
      }
      merchantCoupons.value = []
      merchantOrders.value = ordersData
      merchantSessions.value = []
      merchantProfile.value = null
    } catch (error) {
      merchantOverview.value = null
      merchantServices.value = []
      merchantServicePagination.value = {
        page: 1,
        pageSize: 10,
        total: 0,
      }
      merchantCoupons.value = []
      merchantOrders.value = []
      merchantSessions.value = []
      merchantProfile.value = null
      applyError(error, '加载商家工作台数据失败，请稍后重试。')
    } finally {
      loading.value = false
    }
  }

  async function saveMerchantServiceDraft(payload: MerchantServiceInput) {
    resetFeedback()
    try {
      await saveMerchantService(payload)
      await loadMerchantServices(merchantServicePagination.value.page, merchantServicePagination.value.pageSize)
    } catch (error) {
      applyError(error, '保存商家服务失败，请稍后重试。')
      throw error
    }
  }

  async function updateMerchantServiceDraft(serviceId: string, payload: MerchantServiceInput) {
    resetFeedback()
    try {
      await updateMerchantService(serviceId, payload)
      await loadMerchantServices(merchantServicePagination.value.page, merchantServicePagination.value.pageSize)
    } catch (error) {
      applyError(error, '更新商家服务失败，请稍后重试。')
      throw error
    }
  }

  async function publishMerchantServiceById(serviceId: string) {
    resetFeedback()
    try {
      await publishMerchantService(serviceId)
      await loadMerchantServices(merchantServicePagination.value.page, merchantServicePagination.value.pageSize)
    } catch (error) {
      applyError(error, '上架服务失败，请稍后重试。')
      throw error
    }
  }

  async function unpublishMerchantServiceById(serviceId: string) {
    resetFeedback()
    try {
      await unpublishMerchantService(serviceId)
      await loadMerchantServices(merchantServicePagination.value.page, merchantServicePagination.value.pageSize)
    } catch (error) {
      applyError(error, '下架服务失败，请稍后重试。')
      throw error
    }
  }

  async function loadMerchantServices(pageNum = 1, pageSize = 10) {
    loading.value = true
    resetFeedback()
    try {
      const result = await getMerchantOwnServices(pageNum, pageSize)
      merchantServices.value = result.items
      merchantServicePagination.value = {
        page: result.page,
        pageSize: result.pageSize,
        total: result.total,
      }
    } catch (error) {
      merchantServices.value = []
      applyError(error, '加载商家服务失败，请稍后重试。')
    } finally {
      loading.value = false
    }
  }

  async function removeMerchantService(serviceId: string) {
    resetFeedback()
    try {
      await deleteMerchantService(serviceId)
      await loadMerchantServices(merchantServicePagination.value.page, merchantServicePagination.value.pageSize)
    } catch (error) {
      applyError(error, '删除商家服务失败，请稍后重试。')
      throw error
    }
  }

  async function saveMerchantProfileDraft(payload: MerchantProfile) {
    resetFeedback()
    try {
      merchantProfile.value = await updateMerchantProfile(payload)
    } catch (error) {
      applyError(error, '保存商家资料失败，请稍后重试。')
      throw error
    }
  }

  async function loadAdminWorkspace() {
    loading.value = true
    resetFeedback()
    try {
      const [overview, users, merchants, servicesData, orders, settings] = await Promise.all([
        getAdminOverview(),
        getAdminUsers(),
        getAdminMerchants(),
        getAdminServices(),
        getAdminOrders(),
        getPlatformSettings(),
      ])
      adminOverview.value = overview
      adminUsers.value = users
      adminMerchants.value = merchants
      adminServices.value = servicesData
      adminOrders.value = orders
      platformSettings.value = settings
    } catch (error) {
      adminOverview.value = null
      adminUsers.value = []
      adminMerchants.value = []
      adminServices.value = []
      adminOrders.value = []
      platformSettings.value = null
      applyError(error, '加载管理后台数据失败，请稍后重试。')
    } finally {
      loading.value = false
    }
  }

  async function loadAdminCatalogServiceList(query: Partial<AdminCatalogServiceQuery> = {}) {
    loading.value = true
    resetFeedback()
    try {
      adminCatalogQuery.value = {
        ...adminCatalogQuery.value,
        ...query,
      }
      const result = await getAdminCatalogServices(adminCatalogQuery.value)
      adminCatalogServices.value = result.items
      adminCatalogPagination.value = {
        page: result.page,
        pageSize: result.pageSize,
        total: result.total,
      }
    } catch (error) {
      adminCatalogServices.value = []
      adminCatalogPagination.value = {
        page: 1,
        pageSize: 10,
        total: 0,
      }
      applyError(error, '加载服务审核列表失败，请稍后重试。')
      throw error
    } finally {
      loading.value = false
    }
  }

  async function approveAdminService(serviceId: string, remark: string) {
    resetFeedback()
    try {
      await approveAdminCatalogService(serviceId, remark)
      await loadAdminCatalogServiceList()
    } catch (error) {
      applyError(error, '审核通过失败，请稍后重试。')
      throw error
    }
  }

  async function rejectAdminService(serviceId: string, remark: string) {
    resetFeedback()
    try {
      await rejectAdminCatalogService(serviceId, remark)
      await loadAdminCatalogServiceList()
    } catch (error) {
      applyError(error, '审核驳回失败，请稍后重试。')
      throw error
    }
  }

  async function saveSettings(payload: PlatformSettings) {
    resetFeedback()
    try {
      platformSettings.value = await savePlatformSettings(payload)
    } catch (error) {
      applyError(error, '保存平台配置失败，请稍后重试。')
      throw error
    }
  }

  function clearFeedback() {
    resetFeedback()
  }

  return {
    merchantOverview,
    merchantServices,
    merchantServicePagination,
    merchantCoupons,
    merchantOrders,
    merchantSessions,
    merchantProfile,
    adminOverview,
    adminUsers,
    adminMerchants,
    adminServices,
    adminCatalogServices,
    adminCatalogQuery,
    adminCatalogPagination,
    adminOrders,
    platformSettings,
    loading,
    pendingReason,
    errorMessage,
    clearFeedback,
    loadMerchantWorkspace,
    loadMerchantServices,
    saveMerchantServiceDraft,
    updateMerchantServiceDraft,
    publishMerchantServiceById,
    unpublishMerchantServiceById,
    removeMerchantService,
    saveMerchantProfileDraft,
    loadAdminWorkspace,
    loadAdminCatalogServiceList,
    approveAdminService,
    rejectAdminService,
    saveSettings,
  }
})
