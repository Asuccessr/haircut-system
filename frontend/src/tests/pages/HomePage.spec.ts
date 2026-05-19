import { createPinia, setActivePinia } from 'pinia'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import { vi } from 'vitest'

const {
  getCouponsByMerchantMock,
  getHomeIndexMock,
  getMerchantPortfolioMock,
  getServiceCategoriesMock,
  getServiceDetailMock,
  getServiceReviewStatMock,
  getServiceReviewsMock,
  getServicesMock,
  useHeadMock,
} = vi.hoisted(() => ({
  getCouponsByMerchantMock: vi.fn(),
  getHomeIndexMock: vi.fn(),
  getMerchantPortfolioMock: vi.fn(),
  getServiceCategoriesMock: vi.fn(),
  getServiceDetailMock: vi.fn(),
  getServiceReviewStatMock: vi.fn(),
  getServiceReviewsMock: vi.fn(),
  getServicesMock: vi.fn(),
  useHeadMock: vi.fn(),
}))

vi.mock('@unhead/vue', () => ({
  useHead: useHeadMock,
}))

vi.mock('@/api', () => ({
  getCouponsByMerchant: getCouponsByMerchantMock,
  getHomeIndex: getHomeIndexMock,
  getMerchantPortfolio: getMerchantPortfolioMock,
  getServiceCategories: getServiceCategoriesMock,
  getServiceDetail: getServiceDetailMock,
  getServiceReviewStat: getServiceReviewStatMock,
  getServiceReviews: getServiceReviewsMock,
  getServices: getServicesMock,
}))

import HomePage from '@/pages/home/HomePage.vue'

describe('HomePage', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    getCouponsByMerchantMock.mockReset()
    getHomeIndexMock.mockReset()
    getMerchantPortfolioMock.mockReset()
    getServiceCategoriesMock.mockReset()
    getServiceDetailMock.mockReset()
    getServiceReviewStatMock.mockReset()
    getServiceReviewsMock.mockReset()
    getServicesMock.mockReset()
    useHeadMock.mockReset()

    getHomeIndexMock.mockResolvedValue({
      categories: [
        { id: '1', name: '男士剪发', icon: '剪', description: 'desc-1' },
        { id: '2', name: '女士剪发', icon: '染', description: 'desc-2' },
        { id: '3', name: '儿童剪发', icon: '护', description: 'desc-3' },
        { id: '4', name: '染发', icon: '色', description: 'desc-4' },
      ],
      hotServices: [],
      featuredMerchants: [],
      coupons: [],
      popularSearches: ['男士剪发', '女士剪发', '儿童剪发', '染发', '烫发'],
      steps: [],
      faqs: [],
      heroStats: [],
    })
  })

  it('shows a compact set of popular searches and featured categories', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/', component: HomePage },
        { path: '/services', component: { template: '<div />' } },
        { path: '/ai-style', component: { template: '<div />' } },
        { path: '/profile', component: { template: '<div />' } },
      ],
    })

    router.push('/')
    await router.isReady()

    const wrapper = mount(HomePage, {
      global: {
        plugins: [pinia, router],
        stubs: {
          SearchBar: { template: '<div data-testid="search-bar" />' },
          ServiceCard: { template: '<div data-testid="service-card" />' },
          MerchantCard: { template: '<div data-testid="merchant-card" />' },
          CouponCard: { template: '<div data-testid="coupon-card" />' },
          BackendPendingState: { template: '<div data-testid="pending-state" />' },
          SkeletonCard: { template: '<div data-testid="skeleton-card" />' },
          'el-icon': { template: '<span><slot /></span>' },
        },
      },
    })

    await flushPromises()

    expect(wrapper.findAll('[data-testid="popular-search-chip"]')).toHaveLength(4)
    expect(wrapper.findAll('[data-testid="featured-category-link"]')).toHaveLength(3)
    expect(wrapper.text()).not.toContain('烫发')

    const allServicesLink = wrapper.findAll('a').find((item) => item.text() === '查看全部服务')
    expect(allServicesLink?.attributes('href')).toBe('/services')

    const profileLink = wrapper.findAll('a').find((item) => item.text() === '进入个人中心')
    expect(profileLink?.attributes('href')).toBe('/profile')
  })
})
