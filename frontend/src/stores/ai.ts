import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

import { getAiMemoryProfile, getServiceDetail, mapAiServiceContext, streamAiChat } from '@/api'
import type { AiChatMessage, AiMemoryProfile, AiServiceContext } from '@/types/models'

function createMessageId(prefix: 'user' | 'assistant') {
  return `${prefix}-${Date.now()}-${Math.random().toString(16).slice(2, 8)}`
}

function nowLabel() {
  return new Date().toLocaleTimeString('zh-CN', {
    hour: '2-digit',
    minute: '2-digit',
  })
}

export const aiAssistantQuickQuestions = [
  '帮我推荐一个适合最近预约的项目',
  '本周末想理发，先帮我理一理怎么预约',
  '上门服务需要提前准备什么信息？',
  '我想先看看还有哪些可预约时间段',
]

export const useAiStore = defineStore('ai', () => {
  const messages = ref<AiChatMessage[]>([])
  const sessionId = ref('')
  const memoryProfile = ref<AiMemoryProfile | null>(null)
  const serviceContext = ref<AiServiceContext | null>(null)
  const loadingProfile = ref(false)
  const loadingServiceContext = ref(false)
  const streaming = ref(false)
  const errorMessage = ref<string | null>(null)

  const hasMessages = computed(() => messages.value.length > 0)

  function resetTransientError() {
    errorMessage.value = null
  }

  function setAssistantStreaming(messageId: string, value: boolean) {
    const target = messages.value.find((item) => item.id === messageId)
    if (target) {
      target.streaming = value
    }
  }

  function appendDelta(messageId: string, delta: string) {
    if (!delta) {
      return
    }

    const target = messages.value.find((item) => item.id === messageId)
    if (target) {
      target.content += delta
      target.streaming = true
    }
  }

  async function loadProfile() {
    loadingProfile.value = true
    resetTransientError()
    try {
      const profile = await getAiMemoryProfile()
      memoryProfile.value = profile
      sessionId.value = profile.sessionId || sessionId.value
      return profile
    } catch (error) {
      memoryProfile.value = null
      errorMessage.value = error instanceof Error ? error.message : '加载 AI 助手画像失败，请稍后重试。'
      return null
    } finally {
      loadingProfile.value = false
    }
  }

  async function loadServiceContext(serviceIdValue?: string) {
    if (!serviceIdValue) {
      serviceContext.value = null
      loadingServiceContext.value = false
      return null
    }

    loadingServiceContext.value = true
    resetTransientError()
    try {
      const detail = await getServiceDetail(serviceIdValue)
      serviceContext.value = detail ? mapAiServiceContext(detail) : null
      return serviceContext.value
    } catch (error) {
      serviceContext.value = null
      errorMessage.value = error instanceof Error ? error.message : '加载服务上下文失败，请稍后重试。'
      return null
    } finally {
      loadingServiceContext.value = false
    }
  }

  function clearServiceContext() {
    serviceContext.value = null
    loadingServiceContext.value = false
  }

  async function sendMessage(content: string) {
    const normalized = content.trim()
    if (!normalized || streaming.value) {
      return
    }

    resetTransientError()
    const userMessageId = createMessageId('user')
    const assistantMessageId = createMessageId('assistant')

    messages.value.push({
      id: userMessageId,
      role: 'user',
      content: normalized,
      createdAt: nowLabel(),
    })
    messages.value.push({
      id: assistantMessageId,
      role: 'assistant',
      content: '',
      createdAt: nowLabel(),
      streaming: true,
    })

    streaming.value = true

    try {
      await streamAiChat(
        {
          sessionId: sessionId.value || undefined,
          message: normalized,
        },
        {
          onSession: (payload) => {
            sessionId.value = payload.sessionId || sessionId.value
          },
          onDelta: (payload) => {
            appendDelta(assistantMessageId, payload.content || '')
          },
          onError: (payload) => {
            errorMessage.value = payload.message || 'AI 助手暂时不可用，请稍后重试。'
          },
        },
      )

      const assistantMessage = messages.value.find((item) => item.id === assistantMessageId)
      if (assistantMessage && !assistantMessage.content.trim()) {
        assistantMessage.content = '这次没有拿到有效回复，请换个问法再试一次。'
      }
      setAssistantStreaming(assistantMessageId, false)
      await loadProfile()
    } catch (error) {
      const assistantMessage = messages.value.find((item) => item.id === assistantMessageId)
      if (assistantMessage && !assistantMessage.content.trim()) {
        messages.value = messages.value.filter((item) => item.id !== assistantMessageId)
      } else {
        setAssistantStreaming(assistantMessageId, false)
      }
      errorMessage.value = error instanceof Error ? error.message : '发送消息失败，请稍后重试。'
    } finally {
      streaming.value = false
    }
  }

  return {
    messages,
    sessionId,
    memoryProfile,
    serviceContext,
    loadingProfile,
    loadingServiceContext,
    streaming,
    errorMessage,
    hasMessages,
    loadProfile,
    loadServiceContext,
    clearServiceContext,
    sendMessage,
    appendDelta,
    resetTransientError,
  }
})
