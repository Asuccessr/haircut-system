import { mount } from '@vue/test-utils'

import DashboardStatCard from '@/components/common/DashboardStatCard.vue'

describe('DashboardStatCard', () => {
  it('renders metric value and delta', () => {
    const wrapper = mount(DashboardStatCard, {
      props: {
        stat: {
          label: '今日订单',
          value: '18',
          hint: '较昨日 +3',
          delta: '+20%',
        },
      },
    })

    expect(wrapper.text()).toContain('今日订单')
    expect(wrapper.text()).toContain('18')
    expect(wrapper.text()).toContain('+20%')
  })
})
