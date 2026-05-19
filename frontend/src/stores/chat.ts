import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

import {
  createChatSession,
  getChatMessages,
  getChatSessions,
  sendChatMessage,
} from '@/api'
import { NotImplementedApiError } from '@/api/errors'
import type { ChatMessage, ChatSession } from '@/types/models'

export const chatQuickQuestions = [
  '这款发型适合什么脸型？',
  '支持上门吗？',
  '今天还有空位吗？',
  '多久可以完成？',
  '有新客优惠吗？',
]

export const useChatStore = defineStore('chat', () => {
  const sessions = ref<ChatSession[]>([])
  const messages = ref<Record<string, ChatMessage[]>>({})
  const activeSessionId = ref('')
  const loading = ref(false)
  const pendingReason = ref<string | null>(null)
  const errorMessage = ref<string | null>(null)

  function resetFeedback() {
    pendingReason.value = null
    errorMessage.value = null
  }

  function applyError(error: unknown, fallbackMessage: string) {
    if (error instanceof NotImplementedApiError) {
      pendingReason.value = error.message
      errorMessage.value = null
      return
    }

    errorMessage.value = error instanceof Error ? error.message : fallbackMessage
  }

  const activeSession = computed(() => sessions.value.find((item) => item.id === activeSessionId.value) ?? null)
  const activeMessages = computed(() => messages.value[activeSessionId.value] ?? [])

  async function loadSessions() {
    loading.value = true
    resetFeedback()
    try {
      sessions.value = await getChatSessions()
      const [firstSession] = sessions.value
      if (!activeSessionId.value && firstSession) {
        activeSessionId.value = firstSession.id
      }
      if (activeSessionId.value) {
        await loadMessages(activeSessionId.value)
      }
    } catch (error) {
      sessions.value = []
      messages.value = {}
      activeSessionId.value = ''
      applyError(error, '加载咨询会话失败，请稍后重试。')
    } finally {
      loading.value = false
    }
  }

  async function ensureSession(payload: { merchantId: string; serviceId?: string }) {
    resetFeedback()
    try {
      const session = await createChatSession(payload)
      if (!sessions.value.some((item) => item.id === session.id)) {
        sessions.value = [session, ...sessions.value]
      }
      activeSessionId.value = session.id
      await loadMessages(session.id)
      return session
    } catch (error) {
      applyError(error, '创建咨询会话失败，请稍后重试。')
      return null
    }
  }

  async function loadMessages(sessionId: string) {
    resetFeedback()
    try {
      messages.value[sessionId] = await getChatMessages(sessionId)
    } catch (error) {
      messages.value[sessionId] = []
      applyError(error, '加载咨询消息失败，请稍后重试。')
    }
  }

  async function setActiveSession(sessionId: string) {
    activeSessionId.value = sessionId
    if (!messages.value[sessionId]) {
      await loadMessages(sessionId)
    }
  }

  async function sendMessage(content: string) {
    if (!activeSessionId.value || !content.trim()) {
      return
    }

    resetFeedback()
    try {
      const replyBatch = await sendChatMessage({
        sessionId: activeSessionId.value,
        content: content.trim(),
      })
      messages.value[activeSessionId.value] = [
        ...(messages.value[activeSessionId.value] ?? []),
        ...replyBatch,
      ]
    } catch (error) {
      applyError(error, '发送咨询消息失败，请稍后重试。')
    }
  }

  return {
    sessions,
    messages,
    activeSessionId,
    loading,
    pendingReason,
    errorMessage,
    activeSession,
    activeMessages,
    loadSessions,
    ensureSession,
    loadMessages,
    setActiveSession,
    sendMessage,
  }
})
