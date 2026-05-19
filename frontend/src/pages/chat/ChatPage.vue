<script setup lang="ts">
import { storeToRefs } from 'pinia'
import { onMounted } from 'vue'
import { useRoute } from 'vue-router'

import BackendPendingState from '@/components/common/BackendPendingState.vue'
import ChatWindow from '@/components/business/ChatWindow.vue'
import { chatQuickQuestions, useChatStore } from '@/stores/chat'

const route = useRoute()
const chatStore = useChatStore()
const { sessions, activeSession, activeMessages } = storeToRefs(chatStore)

onMounted(async () => {
  await chatStore.loadSessions()

  const merchantId = route.query.merchantId as string | undefined
  const serviceId = route.query.serviceId as string | undefined
  const sessionId = route.query.sessionId as string | undefined

  if (merchantId) {
    await chatStore.ensureSession({ merchantId, serviceId })
  } else if (sessionId) {
    await chatStore.setActiveSession(sessionId)
  }
})
</script>

<template>
  <section class="section-block">
    <div class="page-shell">
      <BackendPendingState
        v-if="chatStore.pendingReason"
        :description="chatStore.pendingReason"
        feature-key="chat.sessions"
      />

      <div v-else class="grid gap-6 lg:grid-cols-[320px_minmax(0,1fr)]">
        <aside class="surface-card p-5">
          <h1 class="text-2xl font-semibold text-[color:var(--ink)]">咨询商家</h1>
          <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">
            从服务详情带上下文进入，帮助用户在下单前快速消除疑问。
          </p>

          <div class="mt-6 space-y-3">
            <button
              v-for="session in sessions"
              :key="session.id"
              type="button"
              class="w-full rounded-[24px] border p-4 text-left transition"
              :class="activeSession?.id === session.id ? 'border-[color:var(--brand)] bg-[rgba(183,121,62,0.08)]' : 'border-[color:var(--line)] bg-white hover:bg-[color:var(--surface-muted)]'"
              @click="chatStore.setActiveSession(session.id)"
            >
              <div class="flex items-start justify-between gap-3">
                <div>
                  <p class="font-semibold text-[color:var(--ink)]">{{ session.merchantName }}</p>
                  <p class="mt-1 text-xs text-[color:var(--copy)]">{{ session.serviceName || '通用咨询' }}</p>
                </div>
                <span v-if="session.unreadCount" class="rounded-full bg-[color:var(--brand-deep)] px-2 py-1 text-xs font-semibold text-white">
                  {{ session.unreadCount }}
                </span>
              </div>
              <p class="mt-3 text-sm leading-6 text-[color:var(--copy)]">{{ session.lastMessage }}</p>
              <p class="mt-3 text-xs text-[color:var(--muted)]">{{ session.updatedAt }}</p>
            </button>
          </div>
        </aside>

        <ChatWindow
          :title="activeSession?.merchantName ?? '会话详情'"
          :messages="activeMessages"
          :quick-questions="chatQuickQuestions"
          @quick="chatStore.sendMessage($event)"
          @send="chatStore.sendMessage($event)"
        />
      </div>
    </div>
  </section>
</template>
