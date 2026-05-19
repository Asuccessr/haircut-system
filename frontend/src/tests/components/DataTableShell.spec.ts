import { mount } from '@vue/test-utils'

import DataTableShell from '@/components/common/DataTableShell.vue'

describe('DataTableShell', () => {
  it('renders rows and headers', () => {
    const wrapper = mount(DataTableShell, {
      props: {
        title: '订单管理',
        columns: [
          { key: 'serviceName', label: '服务名称' },
          { key: 'status', label: '状态' },
        ],
        rows: [
          { id: 'o1', serviceName: '轻法式层次剪', status: '待支付' },
        ],
      },
      global: {
        stubs: {
          ElTable: {
            template: '<div><slot /></div>',
          },
          ElTableColumn: {
            template: '<div><slot :row="{ id: \'o1\', serviceName: \'轻法式层次剪\', status: \'待支付\' }" /></div>',
          },
        },
      },
    })

    expect(wrapper.text()).toContain('订单管理')
    expect(wrapper.text()).toContain('轻法式层次剪')
    expect(wrapper.text()).toContain('待支付')
  })
})
