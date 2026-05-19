<script setup lang="ts">
import { Promotion } from '@element-plus/icons-vue'
import { ref } from 'vue'

import type { ChatMessage } from '@/types/models'

withDefaults(
  defineProps<{
    title: string
    messages: ChatMessage[]
    quickQuestions?: string[]
  }>(),
  {
    quickQuestions: () => [],
  },
)

const emit = defineEmits<{
  send: [content: string]
  quick: [content: string]
}>()

const draft = ref('')

function sendCurrentMessage() {
  if (!draft.value.trim()) {
    return
  }

  emit('send', draft.value)
  draft.value = ''
}
</script>

<template>
  <section class="surface-card flex min-h-[560px] flex-col overflow-hidden">
    <header class="border-b border-[color:var(--line)] px-5 py-4">
      <h3 class="text-lg font-semibold text-[color:var(--ink)]">{{ title }}</h3>
      <p class="mt-1 text-sm text-[color:var(--copy)]">围绕服务、时间、风格和优惠快速沟通。</p>
    </header>

    <div class="flex-1 space-y-4 overflow-y-auto px-5 py-5">
      <article
        v-for="message in messages"
        :key="message.id"
        class="max-w-[78%] rounded-3xl px-4 py-3 text-sm leading-7"
        :class="
          message.role === 'user'
            ? 'ml-auto bg-[linear-gradient(135deg,var(--brand)_0%,var(--brand-deep)_100%)] text-white'
            : 'bg-[color:var(--surface-muted)] text-[color:var(--ink)]'
        "
      >
        <p>{{ message.content }}</p>
        <p class="mt-2 text-xs opacity-70">{{ message.createdAt }}</p>
      </article>
    </div>

    <div class="border-t border-[color:var(--line)] px-5 py-4">
      <div v-if="quickQuestions.length" class="mb-4 flex flex-wrap gap-2">
        <button
          v-for="item in quickQuestions"
          :key="item"
          type="button"
          class="rounded-full border border-[color:var(--line)] px-3 py-2 text-xs font-semibold text-[color:var(--copy)] transition hover:border-[color:var(--brand)] hover:text-[color:var(--brand-deep)]"
          @click="emit('quick', item)"
        >
          {{ item }}
        </button>
      </div>

      <div class="flex gap-3">
        <textarea
          v-model="draft"
          class="app-textarea !min-h-[92px]"
          placeholder="输入你关心的问题，例如：这款发型适合什么脸型？"
        />
        <button
          type="button"
          class="primary-button min-w-[124px] self-end"
          @click="sendCurrentMessage"
        >
          <el-icon><Promotion /></el-icon>
          发送
        </button>
      </div>
    </div>
  </section>
</template>
