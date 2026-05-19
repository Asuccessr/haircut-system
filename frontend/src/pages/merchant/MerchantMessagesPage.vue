<script setup lang="ts">
import { storeToRefs } from 'pinia'
import { onMounted } from 'vue'

import ChatWindow from '@/components/business/ChatWindow.vue'
import { useChatStore } from '@/stores/chat'

const merchantQuickReplies = ['已收到，稍后确认排期。', '可以支持上门，请补充地址。', '这款服务适合偏圆脸和轻方脸。']

const chatStore = useChatStore()
const { sessions, activeSession, activeMessages } = storeToRefs(chatStore)

onMounted(async () => {
  await chatStore.loadSessions()
})
</script>

<template>
  <div class="grid gap-6 xl:grid-cols-[320px_minmax(0,1fr)]">
    <aside class="surface-card p-5">
      <h2 class="text-xl font-semibold text-[color:var(--ink)]">消息中心</h2>
      <div class="mt-5 space-y-3">
        <button
          v-for="session in sessions"
          :key="session.id"
          type="button"
          class="w-full rounded-[24px] border p-4 text-left transition"
          :class="activeSession?.id === session.id ? 'border-[color:var(--brand)] bg-[rgba(183,121,62,0.08)]' : 'border-[color:var(--line)] bg-white hover:bg-[color:var(--surface-muted)]'"
          @click="chatStore.setActiveSession(session.id)"
        >
          <p class="font-semibold text-[color:var(--ink)]">{{ session.serviceName || session.merchantName }}</p>
          <p class="mt-2 text-sm leading-6 text-[color:var(--copy)]">{{ session.lastMessage }}</p>
        </button>
      </div>
    </aside>

    <ChatWindow
      :title="activeSession?.serviceName ?? activeSession?.merchantName ?? '消息详情'"
      :messages="activeMessages"
      :quick-questions="merchantQuickReplies"
      @quick="chatStore.sendMessage($event)"
      @send="chatStore.sendMessage($event)"
    />
  </div>
</template>
