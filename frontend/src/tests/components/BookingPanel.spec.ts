import ElementPlus from 'element-plus'
import { mount } from '@vue/test-utils'

import BookingPanel from '@/components/business/BookingPanel.vue'
import { serviceDetails } from '@/mocks/fixtures'

describe('BookingPanel', () => {
  it('emits submit and field changes', async () => {
    const wrapper = mount(BookingPanel, {
      props: {
        service: serviceDetails.s1,
        draft: {
          serviceId: 's1',
          merchantId: 'm1',
          date: '2026-04-12',
          time: '10:00',
          deliveryMode: 'in_store',
          address: '',
          note: '',
          paymentMethod: 'wechat',
        },
        availableSlots: [
          { date: '2026-04-12', label: '10:00', available: true },
          { date: '2026-04-12', label: '13:30', available: true },
        ],
      },
      global: {
        plugins: [ElementPlus],
      },
    })

    await wrapper.findAll('button')[1].trigger('click')
    await wrapper.find('button.primary-button').trigger('click')

    expect(wrapper.emitted('update:time')?.[0]).toEqual(['13:30'])
    expect(wrapper.emitted('submit')).toBeTruthy()
    expect(wrapper.text()).toContain('备注')
  })
})
