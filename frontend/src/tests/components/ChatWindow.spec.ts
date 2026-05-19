import ElementPlus from 'element-plus'
import { mount } from '@vue/test-utils'

import ChatWindow from '@/components/business/ChatWindow.vue'

describe('ChatWindow', () => {
  it('sends messages and renders quick questions', async () => {
    const wrapper = mount(ChatWindow, {
      props: {
        title: 'Mori Atelier',
        messages: [
          { id: '1', sessionId: 'chat-1', role: 'merchant', content: '你好，请问想咨询什么服务？', createdAt: '10:00' },
        ],
        quickQuestions: ['支持上门吗？'],
      },
      global: {
        plugins: [ElementPlus],
      },
    })

    await wrapper.find('textarea').setValue('想问一下今天还有没有空位')
    await wrapper.find('button.primary-button').trigger('click')

    expect(wrapper.emitted('send')?.[0]).toEqual(['想问一下今天还有没有空位'])
    expect(wrapper.text()).toContain('支持上门吗？')
  })
})
