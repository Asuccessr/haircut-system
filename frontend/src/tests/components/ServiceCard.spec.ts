import ElementPlus from 'element-plus'
import { mount } from '@vue/test-utils'

import ServiceCard from '@/components/business/ServiceCard.vue'
import { services } from '@/mocks/fixtures'

describe('ServiceCard', () => {
  it('renders service content and booking link', () => {
    const wrapper = mount(ServiceCard, {
      props: {
        service: services[0],
      },
      global: {
        plugins: [ElementPlus],
        stubs: {
          RouterLink: {
            props: ['to'],
            template: '<a :href="to"><slot /></a>',
          },
        },
      },
    })

    expect(wrapper.text()).toContain(services[0].name)
    expect(wrapper.text()).toContain(services[0].merchantName)
    expect(wrapper.html()).toContain(`/services/${services[0].id}`)
  })

  it('uses real cover image when coverUrl is available', () => {
    const wrapper = mount(ServiceCard, {
      props: {
        service: {
          ...services[0],
          coverUrl: 'https://img.example.com/service-cover.jpg',
        },
      },
      global: {
        plugins: [ElementPlus],
        stubs: {
          RouterLink: {
            props: ['to'],
            template: '<a :href="to"><slot /></a>',
          },
        },
      },
    })

    const cover = wrapper.find('.aspect-\\[4\\/3\\]')
    expect(cover.attributes('style')).toContain('https://img.example.com/service-cover.jpg')
    expect(cover.classes()).toContain('bg-cover')
  })
})
