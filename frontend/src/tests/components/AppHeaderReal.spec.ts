import { createPinia, setActivePinia } from 'pinia'
import { mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import { vi } from 'vitest'

vi.mock('element-plus', () => ({
  ElMessageBox: {
    confirm: vi.fn(),
  },
}))

import AppHeaderReal from '@/components/layout/AppHeaderReal.vue'

describe('AppHeaderReal', () => {
  it('uses a personal-center entry instead of a coupons nav item', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/', component: { template: '<div />' } },
        { path: '/services', component: { template: '<div />' } },
        { path: '/ai-style', component: { template: '<div />' } },
        { path: '/profile', component: { template: '<div />' } },
        { path: '/merchant-join', component: { template: '<div />' } },
        { path: '/login', component: { template: '<div />' } },
        { path: '/register', component: { template: '<div />' } },
        { path: '/admin/login', component: { template: '<div />' } },
      ],
    })

    router.push('/')
    await router.isReady()

    const wrapper = mount(AppHeaderReal, {
      global: {
        plugins: [pinia, router],
        stubs: {
          'el-icon': { template: '<span><slot /></span>' },
        },
      },
    })

    const navLinks = wrapper.findAll('nav a')
    const linkTexts = navLinks.map((item) => item.text())
    const profileLink = navLinks.find((item) => item.text() === '个人中心')

    expect(linkTexts).toContain('个人中心')
    expect(linkTexts).not.toContain('优惠券')
    expect(profileLink?.attributes('href')).toContain('/login')
    expect(profileLink?.attributes('href')).toContain('redirect')
  })
})
