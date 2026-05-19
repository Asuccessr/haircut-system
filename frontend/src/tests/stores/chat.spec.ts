import { createPinia, setActivePinia } from 'pinia'
import { vi } from 'vitest'

import { useChatStore } from '@/stores/chat'

const {
  createChatSessionMock,
  getChatMessagesMock,
  getChatSessionsMock,
  sendChatMessageMock,
} = vi.hoisted(() => ({
  createChatSessionMock: vi.fn(),
  getChatMessagesMock: vi.fn(),
  getChatSessionsMock: vi.fn(),
  sendChatMessageMock: vi.fn(),
}))

vi.mock('@/api', () => ({
  createChatSession: createChatSessionMock,
  getChatMessages: getChatMessagesMock,
  getChatSessions: getChatSessionsMock,
  sendChatMessage: sendChatMessageMock,
}))

describe('chat store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    createChatSessionMock.mockReset()
    getChatMessagesMock.mockReset()
    getChatSessionsMock.mockReset()
    sendChatMessageMock.mockReset()

    getChatSessionsMock.mockResolvedValue([
      {
        id: 'chat-1',
        merchantId: 'm1',
        merchantName: 'Merchant A',
        serviceId: 's1',
        serviceName: 'Service A',
        unreadCount: 0,
        lastMessage: 'last',
        updatedAt: 'now',
      },
      {
        id: 'chat-2',
        merchantId: 'm2',
        merchantName: 'Merchant B',
        serviceId: 's2',
        serviceName: 'Service B',
        unreadCount: 0,
        lastMessage: 'last',
        updatedAt: 'now',
      },
    ])
    getChatMessagesMock.mockResolvedValue([])
    sendChatMessageMock.mockResolvedValue([
      { id: 'm-user', sessionId: 'chat-2', role: 'user', content: 'hi', createdAt: 'now' },
      { id: 'm-reply', sessionId: 'chat-2', role: 'merchant', content: 'hello', createdAt: 'now' },
    ])
  })

  it('switches sessions and appends reply messages', async () => {
    const store = useChatStore()

    await store.loadSessions()
    expect(store.sessions.length).toBeGreaterThan(0)

    const targetSession = store.sessions[1]
    await store.setActiveSession(targetSession.id)
    const previousCount = store.activeMessages.length

    await store.sendMessage('今天还有空位吗？')

    expect(store.activeSessionId).toBe(targetSession.id)
    expect(store.activeMessages.length).toBe(previousCount + 2)
    expect(sendChatMessageMock).toHaveBeenCalledWith({
      sessionId: targetSession.id,
      content: '今天还有空位吗？',
    })
  })
})
