import { createPinia, setActivePinia } from 'pinia'
import { vi } from 'vitest'

import { useServicesStore } from '@/stores/services'

const {
  getCouponsByMerchantMock,
  getServicesMock,
  getHomeIndexMock,
  getMerchantPortfolioMock,
  getServiceCategoriesMock,
  getServiceDetailMock,
  getServiceReviewStatMock,
  getServiceReviewsMock,
} = vi.hoisted(() => ({
  getCouponsByMerchantMock: vi.fn(),
  getServicesMock: vi.fn(),
  getHomeIndexMock: vi.fn(),
  getMerchantPortfolioMock: vi.fn(),
  getServiceCategoriesMock: vi.fn(),
  getServiceDetailMock: vi.fn(),
  getServiceReviewStatMock: vi.fn(),
  getServiceReviewsMock: vi.fn(),
}))

vi.mock('@/api', () => ({
  getCouponsByMerchant: getCouponsByMerchantMock,
  getServices: getServicesMock,
  getHomeIndex: getHomeIndexMock,
  getMerchantPortfolio: getMerchantPortfolioMock,
  getServiceCategories: getServiceCategoriesMock,
  getServiceDetail: getServiceDetailMock,
  getServiceReviewStat: getServiceReviewStatMock,
  getServiceReviews: getServiceReviewsMock,
}))

describe('services store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    getCouponsByMerchantMock.mockReset()
    getServicesMock.mockReset()
    getHomeIndexMock.mockReset()
    getMerchantPortfolioMock.mockReset()
    getServiceCategoriesMock.mockReset()
    getServiceDetailMock.mockReset()
    getServiceReviewStatMock.mockReset()
    getServiceReviewsMock.mockReset()
    getCouponsByMerchantMock.mockResolvedValue([])
    getServicesMock.mockResolvedValue({
      items: [
        {
          id: 's-2',
          name: 'Service B',
          categoryId: 'c1',
          categoryName: 'Cut',
          price: 128,
          durationMinutes: 60,
          supportsHomeService: true,
          merchantId: 'm1',
          merchantName: 'Merchant A',
          rating: 4.8,
          reviewCount: 12,
          popularity: 90,
          coverGradient: 'from-slate-100 to-stone-100',
          shortDescription: 'desc',
          highlight: 'Hot',
          tags: ['tag'],
        },
        {
          id: 's-1',
          name: 'Service A',
          categoryId: 'c1',
          categoryName: 'Cut',
          price: 98,
          durationMinutes: 45,
          supportsHomeService: true,
          merchantId: 'm1',
          merchantName: 'Merchant A',
          rating: 4.7,
          reviewCount: 10,
          popularity: 88,
          coverGradient: 'from-slate-100 to-stone-100',
          shortDescription: 'desc',
          highlight: 'Hot',
          tags: ['tag'],
        },
      ],
      total: 2,
      page: 1,
        pageSize: 6,
    })
  })

  it('loads filtered services and keeps query state', async () => {
    const store = useServicesStore()

    await store.loadServices({
      keyword: '上门',
      homeService: true,
      sort: 'price_asc',
      page: 1,
      pageSize: 6,
    })

    expect(store.query.homeService).toBe(true)
    expect(store.result.items.length).toBeGreaterThan(0)
    expect(store.result.items.every((item) => item.supportsHomeService)).toBe(true)
    expect(getServicesMock).toHaveBeenCalledTimes(1)
    expect(getServicesMock).toHaveBeenCalledWith(expect.objectContaining({ homeService: true, sort: 'price_asc' }))
  })

  it('keeps service detail visible when reviews and portfolio are not connected', async () => {
    const store = useServicesStore()
    getServiceDetailMock.mockResolvedValue({
      id: 's-1',
      name: 'Service A',
      categoryId: '1',
      categoryName: '剪发',
      price: 128,
      durationMinutes: 60,
      supportsHomeService: true,
      merchantId: 'm-1',
      merchantName: '商家 A',
      rating: 4.8,
      reviewCount: 10,
      popularity: 90,
      coverGradient: 'from-slate-100 to-stone-100',
      shortDescription: 'desc',
      highlight: '支持上门',
      tags: ['修颜'],
      description: '详细描述',
      idealFor: ['通勤'],
      processSteps: ['沟通', '执行', '确认'],
      gallery: ['from-slate-100 to-stone-100'],
      policies: ['改约说明'],
      merchant: {
        id: 'm-1',
        name: '商家 A',
        rating: 4.8,
        reviewCount: 10,
        address: '地址',
        district: '静安',
        distanceLabel: '1.2km',
        supportsHomeService: true,
        specialties: ['修颜'],
        openHours: '10:00 - 21:00',
        phone: '13800138000',
        responseTime: '10分钟',
        heroGradient: 'from-zinc-700 to-orange-500',
        shortBio: 'bio',
      },
    })
    getServiceReviewsMock.mockRejectedValue(new Error('pending'))
    getServiceReviewStatMock.mockRejectedValue(new Error('pending'))
    getMerchantPortfolioMock.mockRejectedValue(new Error('pending'))
    getCouponsByMerchantMock.mockRejectedValue(new Error('coupon pending'))

    await store.loadServiceDetail('s-1')

    expect(store.detail?.id).toBe('s-1')
    expect(store.reviews).toEqual([])
    expect(store.reviewStat).toBeNull()
    expect(store.portfolio).toEqual([])
    expect(store.availableCoupons).toEqual([])
    expect(store.couponErrorMessage).toBe('coupon pending')
    expect(store.pendingReason).toBeNull()
  })

  it('loads available merchant coupons with service detail', async () => {
    const store = useServicesStore()
    getServiceDetailMock.mockResolvedValue({
      id: 's-1',
      name: 'Service A',
      categoryId: '1',
      categoryName: '剪发',
      price: 128,
      durationMinutes: 60,
      supportsHomeService: true,
      merchantId: 'm-1',
      merchantName: '商家 A',
      rating: 4.8,
      reviewCount: 10,
      popularity: 90,
      coverGradient: 'from-slate-100 to-stone-100',
      shortDescription: 'desc',
      highlight: '支持上门',
      tags: ['修颜'],
      description: '详细描述',
      idealFor: ['通勤'],
      processSteps: ['沟通', '执行', '确认'],
      gallery: ['from-slate-100 to-stone-100'],
      policies: ['改约说明'],
      merchant: {
        id: 'm-1',
        name: '商家 A',
        rating: 4.8,
        reviewCount: 10,
        address: '地址',
        district: '静安',
        distanceLabel: '1.2km',
        supportsHomeService: true,
        specialties: ['修颜'],
        openHours: '10:00 - 21:00',
        phone: '13800138000',
        responseTime: '10分钟',
        heroGradient: 'from-zinc-700 to-orange-500',
        shortBio: 'bio',
      },
    })
    getServiceReviewsMock.mockResolvedValue([])
    getServiceReviewStatMock.mockResolvedValue(null)
    getMerchantPortfolioMock.mockResolvedValue([])
    getCouponsByMerchantMock.mockResolvedValue([
      {
        templateId: 'c-1',
        merchantId: 'm-1',
        title: '新客券',
        couponType: 1,
        thresholdAmount: 100,
        discountAmount: 20,
        discountRate: 0,
        totalStock: 100,
        remainingStock: 99,
        receiveLimitPerUser: 1,
        issueMode: 'NORMAL',
        validType: 1,
        startTime: '2026-05-01T00:00:00',
        endTime: '2026-05-31T23:59:59',
        validDays: 0,
        issueStartTime: '2026-05-01T00:00:00',
        issueEndTime: '2026-05-31T23:59:59',
        isClaimed: false,
      },
    ])

    await store.loadServiceDetail('s-1')

    expect(getCouponsByMerchantMock).toHaveBeenCalledWith('m-1')
    expect(store.availableCoupons[0]?.templateId).toBe('c-1')
    expect(store.couponErrorMessage).toBeNull()
  })
})
