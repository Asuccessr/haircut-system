import { createPinia, setActivePinia } from 'pinia'
import { vi } from 'vitest'

import { serviceDetails } from '@/mocks/fixtures'
import { useBookingStore } from '@/stores/booking'

const { createAppointmentMock, getAvailableSlotsMock } = vi.hoisted(() => ({
  createAppointmentMock: vi.fn(),
  getAvailableSlotsMock: vi.fn(),
}))

vi.mock('@/api', () => ({
  createAppointment: createAppointmentMock,
  getAvailableSlots: getAvailableSlotsMock,
}))

describe('booking store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    createAppointmentMock.mockReset()
    getAvailableSlotsMock.mockReset()

    getAvailableSlotsMock.mockResolvedValue([
      { date: '2026-04-15', label: '10:00', available: true, startTime: '2026-04-15T10:00:00', endTime: '2026-04-15T11:00:00' },
      { date: '2026-04-15', label: '10:30', available: false, startTime: '2026-04-15T10:30:00', endTime: '2026-04-15T11:30:00' },
    ])
    createAppointmentMock.mockResolvedValue({
      appointmentId: 'a1',
      appointmentNo: 'AP202604150001',
      serviceId: 's1',
      merchantId: 'm1',
      appointmentDate: '2026-04-15',
      startTime: '2026-04-15T10:00:00',
      endTime: '2026-04-15T11:00:00',
      duration: 60,
      isHomeService: true,
      status: 'PENDING_CONFIRM',
    })
  })

  it('loads real appointment slots and submits appointment draft', async () => {
    const store = useBookingStore()

    await store.initializeForService(serviceDetails.s1, { date: '2026-04-15' })
    store.setField('deliveryMode', 'home')
    store.setField('address', '上海市静安区测试地址 1 号')
    store.setField('contactName', '林先生')
    store.setField('contactPhone', '13800138000')

    const appointment = await store.submitOrder()

    expect(store.availableSlots[0]?.label).toBe('10:00')
    expect(store.draft.time).toBe('10:00')
    expect(createAppointmentMock).toHaveBeenCalledWith(
      expect.objectContaining({
        serviceId: serviceDetails.s1.id,
        date: '2026-04-15',
        time: '10:00',
      }),
    )
    expect(appointment?.appointmentId).toBe('a1')
    expect(store.createdAppointment?.status).toBe('PENDING_CONFIRM')
  })

  it('blocks appointment submission when selected date has no available slots', async () => {
    getAvailableSlotsMock.mockResolvedValueOnce([])
    const store = useBookingStore()

    await store.initializeForService(serviceDetails.s1, { date: '2026-04-20' })

    expect(store.availableSlots).toEqual([])
    expect(store.draft.time).toBe('')
    expect(store.canSubmit).toBe(false)
    expect(store.validationMessage).toContain('暂无可预约时段')
  })
})
