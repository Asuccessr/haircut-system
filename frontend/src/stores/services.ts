import { ref } from 'vue'
import { defineStore } from 'pinia'

import {
  getCouponsByMerchant,
  getHomeIndex,
  getMerchantPortfolio,
  getServiceCategories,
  getServiceDetail,
  getServiceReviewStat,
  getServiceReviews,
  getServices,
} from '@/api'
import { NotImplementedApiError } from '@/api/errors'
import type {
  AvailableCouponTemplate,
  HomeIndexData,
  PagedResult,
  PortfolioItem,
  ReviewSummary,
  ReviewStat,
  ServiceCategory,
  ServiceDetail,
  ServiceQuery,
  ServiceSummary,
} from '@/types/models'

const defaultQuery: ServiceQuery = {
  keyword: '',
  category: '',
  homeService: false,
  merchantId: '',
  sort: 'popular',
  page: 1,
  pageSize: 6,
}

export const useServicesStore = defineStore('services', () => {
  const home = ref<HomeIndexData | null>(null)
  const categories = ref<ServiceCategory[]>([])
  const result = ref<PagedResult<ServiceSummary>>({
    items: [],
    total: 0,
    page: 1,
    pageSize: 6,
  })
  const query = ref<ServiceQuery>({ ...defaultQuery })
  const detail = ref<ServiceDetail | null>(null)
  const reviews = ref<ReviewSummary[]>([])
  const reviewStat = ref<ReviewStat | null>(null)
  const portfolio = ref<PortfolioItem[]>([])
  const availableCoupons = ref<AvailableCouponTemplate[]>([])
  const loading = ref(false)
  const detailLoading = ref(false)
  const couponLoading = ref(false)
  const pendingReason = ref<string | null>(null)
  const errorMessage = ref<string | null>(null)
  const couponErrorMessage = ref<string | null>(null)

  function resetFeedback() {
    pendingReason.value = null
    errorMessage.value = null
  }

  function errorMessageOf(error: unknown, fallbackMessage: string) {
    return error instanceof Error ? error.message : fallbackMessage
  }

  function applyError(error: unknown, fallbackMessage: string) {
    if (error instanceof NotImplementedApiError) {
      pendingReason.value = error.message
      errorMessage.value = null
      return
    }

    errorMessage.value = error instanceof Error ? error.message : fallbackMessage
  }

  function syncQuery(next: ServiceQuery) {
    query.value = { ...defaultQuery, ...next }
  }

  async function loadHome() {
    loading.value = true
    resetFeedback()
    try {
      const homeData = await getHomeIndex()
      home.value = homeData
      categories.value = homeData.categories
    } catch (error) {
      home.value = null
      categories.value = []
      applyError(error, '加载首页数据失败，请稍后重试。')
    } finally {
      loading.value = false
    }
  }

  async function loadServices(next?: ServiceQuery) {
    if (next) {
      syncQuery(next)
    }

    loading.value = true
    resetFeedback()
    try {
      result.value = await getServices(query.value)
    } catch (error) {
      result.value = {
        items: [],
        total: 0,
        page: query.value.page ?? 1,
        pageSize: query.value.pageSize ?? 6,
      }
      applyError(error, '加载服务列表失败，请稍后重试。')
    } finally {
      loading.value = false
    }
  }

  async function loadCategories() {
    resetFeedback()
    try {
      categories.value = await getServiceCategories()
    } catch (error) {
      categories.value = []
      applyError(error, '加载服务分类失败，请稍后重试。')
    }
  }

  async function loadAvailableCoupons(merchantId?: string) {
    availableCoupons.value = []
    couponErrorMessage.value = null

    if (!merchantId) {
      couponLoading.value = false
      return
    }

    couponLoading.value = true
    try {
      availableCoupons.value = await getCouponsByMerchant(merchantId)
    } catch (error) {
      availableCoupons.value = []
      couponErrorMessage.value = errorMessageOf(error, '加载店铺优惠券失败，请稍后重试。')
    } finally {
      couponLoading.value = false
    }
  }

  async function loadServiceDetail(serviceId: string) {
    detailLoading.value = true
    resetFeedback()
    couponErrorMessage.value = null
    try {
      const service = await getServiceDetail(serviceId)
      if (!service) {
        detail.value = null
        reviews.value = []
        reviewStat.value = null
        portfolio.value = []
        availableCoupons.value = []
        couponLoading.value = false
        return
      }
      detail.value = service
      const couponTask = loadAvailableCoupons(service.merchantId)
      const [reviewResult, statResult, portfolioResult] = await Promise.allSettled([
        getServiceReviews(serviceId),
        getServiceReviewStat(serviceId),
        getMerchantPortfolio(service.merchantId),
      ])

      reviews.value = reviewResult.status === 'fulfilled' ? reviewResult.value : []
      reviewStat.value = statResult.status === 'fulfilled' ? statResult.value : null
      portfolio.value = portfolioResult.status === 'fulfilled' ? portfolioResult.value : []
      await couponTask
    } catch (error) {
      detail.value = null
      reviews.value = []
      reviewStat.value = null
      portfolio.value = []
      availableCoupons.value = []
      couponLoading.value = false
      couponErrorMessage.value = null
      applyError(error, '加载服务详情失败，请稍后重试。')
    } finally {
      detailLoading.value = false
    }
  }

  return {
    home,
    categories,
    result,
    query,
    detail,
    reviews,
    reviewStat,
    portfolio,
    availableCoupons,
    loading,
    detailLoading,
    couponLoading,
    pendingReason,
    errorMessage,
    couponErrorMessage,
    syncQuery,
    loadHome,
    loadServices,
    loadCategories,
    loadServiceDetail,
    loadAvailableCoupons,
  }
})
