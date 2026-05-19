import { vi } from 'vitest'

import {
  cancelAdminAppointment,
  confirmMerchantAppointment,
  createAppointment,
  getAvailableSlots,
  getMyAppointments,
  rejectMerchantAppointment,
} from '@/api/appointment'

const { apiGetMock, apiPostMock } = vi.hoisted(() => ({
  apiGetMock: vi.fn(),
  apiPostMock: vi.fn(),
}))

vi.mock('@/api/client', () => ({
  apiClient: {
    get: apiGetMock,
    post: apiPostMock,
  },
}))

describe('appointment api', () => {
  beforeEach(() => {
    apiGetMock.mockReset()
    apiPostMock.mockReset()
  })

  it('maps available slot query to backend params', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: [
          {
            startTime: '2026-05-03T09:00:00',
            endTime: '2026-05-03T10:00:00',
            available: true,
          },
        ],
      },
    })

    const result = await getAvailableSlots('1001', '2026-05-03')

    expect(apiGetMock).toHaveBeenCalledWith('/appointments/slots', {
      params: {
        serviceId: 1001,
        appointmentDate: '2026-05-03',
      },
    })
    expect(result[0]?.label).toBe('09:00')
  })

  it('maps booking draft to appointment create dto', async () => {
    apiPostMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          appointmentId: 9,
          appointmentNo: 'AP9',
          serviceId: 1001,
          merchantId: 88,
          appointmentDate: '2026-05-03',
          startTime: '2026-05-03T09:00:00',
          endTime: '2026-05-03T10:00:00',
          isHomeService: 1,
          status: 'PENDING_CONFIRM',
        },
      },
    })

    const result = await createAppointment({
      serviceId: '1001',
      merchantId: '88',
      date: '2026-05-03',
      time: '09:00',
      deliveryMode: 'home',
      address: '北京市朝阳区测试地址',
      contactName: '林先生',
      contactPhone: '13800138000',
      note: '自然层次',
      paymentMethod: 'wechat',
    })

    expect(apiPostMock).toHaveBeenCalledWith('/appointments', {
      serviceId: 1001,
      appointmentDate: '2026-05-03',
      startTime: '09:00:00',
      isHomeService: 1,
      addressSnapshot: '北京市朝阳区测试地址',
      contactName: '林先生',
      contactPhone: '13800138000',
      userRemark: '自然层次',
    })
    expect(result.appointmentId).toBe('9')
  })

  it('maps my appointments page result', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          items: [{ appointmentId: 1, serviceId: 2, merchantId: 3, status: 'CONFIRMED' }],
          total: 1,
          page: 1,
          pageSize: 10,
        },
      },
    })

    const result = await getMyAppointments({ pageNum: 1, pageSize: 10, status: 'CONFIRMED' })

    expect(apiGetMock).toHaveBeenCalledWith('/appointments/my', {
      params: { pageNum: 1, pageSize: 10, status: 'CONFIRMED' },
    })
    expect(result.items[0]?.status).toBe('CONFIRMED')
  })

  it('calls merchant and admin action endpoints', async () => {
    apiPostMock.mockResolvedValue({
      status: 200,
      data: { code: 200, message: 'ok', data: null },
    })

    await confirmMerchantAppointment('11')
    await rejectMerchantAppointment('12', '时间冲突')
    await cancelAdminAppointment('13', '平台处理')

    expect(apiPostMock).toHaveBeenCalledWith('/merchant/appointments/11/confirm')
    expect(apiPostMock).toHaveBeenCalledWith('/merchant/appointments/12/reject', { remark: '时间冲突' })
    expect(apiPostMock).toHaveBeenCalledWith('/admin/appointments/13/cancel', { reason: '平台处理' })
  })
})
