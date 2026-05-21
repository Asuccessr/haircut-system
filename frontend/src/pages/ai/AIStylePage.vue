<script setup lang="ts">
import { Calendar, ChatDotRound, MagicStick, Opportunity, Promotion, Timer } from '@element-plus/icons-vue'
import { storeToRefs } from 'pinia'
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { useHead } from '@unhead/vue'

import { aiAssistantQuickQuestions, useAiStore } from '@/stores/ai'
import { formatCurrency, formatDuration } from '@/utils/format'

const route = useRoute()
const aiStore = useAiStore()

const {
  errorMessage,
  loadingProfile,
  loadingServiceContext,
  memoryProfile,
  messages,
  serviceContext,
  streaming,
} = storeToRefs(aiStore)

const draft = ref('')
const threadRef = ref<HTMLElement | null>(null)

const routeServiceId = computed(() =>
  typeof route.query.serviceId === 'string' ? route.query.serviceId : '',
)
const entrySource = computed(() =>
  typeof route.query.entry === 'string' ? route.query.entry : '',
)

const quickQuestions = computed(() => {
  const servicePrompts = serviceContext.value
    ? [
        `帮我判断「${serviceContext.value.name}」适不适合我`,
        `想约「${serviceContext.value.name}」，先帮我梳理需要确认哪些信息`,
        `${serviceContext.value.name} 支持上门吗？`,
      ]
    : []

  return [...new Set([...servicePrompts, ...aiAssistantQuickQuestions])].slice(0, 6)
})

const quotaUsedPercent = computed(() => {
  const total = memoryProfile.value?.monthlyQuota || 0
  if (total <= 0) {
    return 0
  }

  return Math.min(100, Math.max(0, Math.round(((memoryProfile.value?.usedQuota || 0) / total) * 100)))
})

const draftMissingLabels = computed(() =>
  (memoryProfile.value?.draft?.missingFields || []).map((item) => missingFieldLabel(item)),
)

const draftServiceLabel = computed(() => {
  const serviceId = memoryProfile.value?.draft?.serviceId
  if (!serviceId) {
    return '待确认'
  }

  if (serviceContext.value?.serviceId === serviceId) {
    return serviceContext.value.name
  }

  return `服务 #${serviceId}`
})

useHead(() => ({
  title: serviceContext.value
    ? `AI 助手 | ${serviceContext.value.name} | HairCutView`
    : 'AI 助手 | HairCutView',
  meta: [
    {
      name: 'description',
      content: '用 AI 助手帮你查服务、问时段、整理预约信息，并把对话继续推回真实预约链路。',
    },
  ],
}))

function missingFieldLabel(field: string) {
  const labels: Record<string, string> = {
    serviceId: '服务',
    appointmentDate: '预约日期',
    startTime: '预约时间',
    address: '服务地址',
    contactName: '联系人',
    contactPhone: '联系电话',
  }

  return labels[field] || field
}

function formatDateTime(value?: string) {
  if (!value) {
    return '--'
  }

  const parsed = new Date(value)
  if (Number.isNaN(parsed.getTime())) {
    return value.replace('T', ' ').slice(0, 16)
  }

  return parsed.toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}

function formatDraftMode(isHomeService: boolean) {
  return isHomeService ? '上门服务' : '到店服务'
}

function resetAndScroll() {
  nextTick(() => {
    threadRef.value?.scrollTo({
      top: threadRef.value.scrollHeight,
      behavior: 'smooth',
    })
  })
}

async function loadPageState() {
  await aiStore.loadProfile()
  if (routeServiceId.value) {
    await aiStore.loadServiceContext(routeServiceId.value)
    return
  }

  aiStore.clearServiceContext()
}

async function submitCurrentMessage() {
  const content = draft.value.trim()
  if (!content || streaming.value) {
    return
  }

  draft.value = ''
  await aiStore.sendMessage(content)
  resetAndScroll()
}

function useQuestion(question: string) {
  draft.value = question
  void submitCurrentMessage()
}

watch(
  () => messages.value.map((item) => `${item.id}:${item.content}`).join('|'),
  () => {
    resetAndScroll()
  },
)

watch(routeServiceId, async (serviceId) => {
  if (serviceId) {
    await aiStore.loadServiceContext(serviceId)
    return
  }

  aiStore.clearServiceContext()
})

onMounted(() => {
  void loadPageState()
})
</script>

<template>
  <section class="section-block">
    <div class="page-shell space-y-6">
      <div class="flex flex-col gap-3 lg:flex-row lg:items-end lg:justify-between">
        <div class="space-y-3">
          <span class="eyebrow">AI 预约助手</span>
          <div>
            <h1 class="text-4xl font-semibold text-[color:var(--ink)] sm:text-5xl">让 AI 帮你把“想预约”变成“能预约”</h1>
            <p class="mt-3 max-w-3xl text-base leading-8 text-[color:var(--copy)]">
              它会结合当前服务、已有记忆和预约草稿，帮你查服务、问时间、补信息，再把会话推进到真实预约。
            </p>
          </div>
        </div>

        <div class="flex flex-wrap gap-3">
          <RouterLink class="secondary-button" to="/services">继续看服务</RouterLink>
          <RouterLink
            v-if="serviceContext"
            class="primary-button"
            :to="`/services/${serviceContext.serviceId}`"
          >
            返回服务详情
          </RouterLink>
        </div>
      </div>

      <div class="grid gap-6 xl:grid-cols-[minmax(0,1.2fr)_360px]">
        <article class="surface-card flex min-h-[720px] flex-col overflow-hidden">
          <header class="border-b border-[color:var(--line)] px-5 py-5">
            <div class="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
              <div>
                <div class="flex items-center gap-2 text-sm font-semibold text-[color:var(--brand-deep)]">
                  <el-icon><ChatDotRound /></el-icon>
                  <span>当前对话</span>
                </div>
                <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">
                  {{ entrySource === 'service-detail' ? '已带入服务详情上下文，可以直接问这项服务是否适合你。' : '可以直接询问服务建议、预约时间、上门条件或帮你整理预约信息。' }}
                </p>
              </div>

              <div class="flex flex-wrap gap-2 text-xs">
                <span class="rounded-full bg-[color:var(--surface-muted)] px-3 py-2 font-semibold text-[color:var(--copy)]">
                  {{ memoryProfile?.shortTermMessageCount || 0 }} 条短期会话记忆
                </span>
                <span
                  class="rounded-full px-3 py-2 font-semibold"
                  :class="streaming ? 'bg-[rgba(183,121,62,0.12)] text-[color:var(--brand-deep)]' : 'bg-[color:var(--surface-muted)] text-[color:var(--copy)]'"
                >
                  {{ streaming ? 'AI 正在回复' : '随时可以继续提问' }}
                </span>
              </div>
            </div>
          </header>

          <div
            ref="threadRef"
            class="flex-1 space-y-4 overflow-y-auto px-5 py-5"
          >
            <div v-if="!messages.length" class="space-y-6">
              <div class="rounded-[24px] bg-[linear-gradient(135deg,#fff6ea_0%,#ffffff_100%)] p-6">
                <div class="flex items-center gap-2 text-sm font-semibold text-[color:var(--brand-deep)]">
                  <el-icon><MagicStick /></el-icon>
                  <span>可以这样开始</span>
                </div>
                <p class="mt-3 max-w-2xl text-sm leading-7 text-[color:var(--copy)]">
                  先告诉 AI 你想做什么服务、什么时候方便、是否需要上门。它会边问边补齐信息，不会要求你一次把所有字段都说完整。
                </p>
              </div>

              <div class="grid gap-3 md:grid-cols-2">
                <button
                  v-for="question in quickQuestions"
                  :key="question"
                  type="button"
                  class="rounded-[22px] border border-[color:var(--line)] bg-white px-4 py-4 text-left text-sm font-medium text-[color:var(--ink)] transition hover:border-[color:var(--brand)] hover:bg-[color:var(--surface-muted)]"
                  @click="useQuestion(question)"
                >
                  {{ question }}
                </button>
              </div>
            </div>

            <article
              v-for="message in messages"
              :key="message.id"
              class="max-w-[82%] rounded-[26px] px-4 py-3 text-sm leading-7"
              :class="
                message.role === 'user'
                  ? 'ml-auto bg-[linear-gradient(135deg,var(--brand)_0%,var(--brand-deep)_100%)] text-white'
                  : 'bg-[color:var(--surface-muted)] text-[color:var(--ink)]'
              "
            >
              <p>{{ message.content || '...' }}</p>
              <div class="mt-2 flex items-center gap-2 text-xs opacity-70">
                <span>{{ message.role === 'user' ? '你' : 'AI 助手' }}</span>
                <span>{{ message.createdAt }}</span>
                <span v-if="message.streaming">生成中...</span>
              </div>
            </article>
          </div>

          <div class="border-t border-[color:var(--line)] px-5 py-4">
            <div v-if="errorMessage" class="mb-4 rounded-[20px] bg-[rgba(220,38,38,0.06)] px-4 py-3 text-sm text-[color:var(--danger)]">
              {{ errorMessage }}
            </div>

            <div class="mb-4 flex flex-wrap gap-2">
              <button
                v-for="question in quickQuestions"
                :key="question"
                type="button"
                class="rounded-full border border-[color:var(--line)] px-3 py-2 text-xs font-semibold text-[color:var(--copy)] transition hover:border-[color:var(--brand)] hover:text-[color:var(--brand-deep)]"
                @click="useQuestion(question)"
              >
                {{ question }}
              </button>
            </div>

            <div class="flex gap-3">
              <textarea
                v-model="draft"
                class="app-textarea !min-h-[108px]"
                :disabled="streaming"
                placeholder="例如：我想约这周六下午，帮我看看先要确认哪些信息。"
                @keydown.enter.exact.prevent="submitCurrentMessage"
              />
              <button
                type="button"
                class="primary-button min-w-[132px] self-end"
                :disabled="streaming || !draft.trim()"
                @click="submitCurrentMessage"
              >
                <el-icon><Promotion /></el-icon>
                {{ streaming ? '生成中...' : '发送' }}
              </button>
            </div>
          </div>
        </article>

        <div class="space-y-5">
          <article class="surface-card p-5">
            <div class="flex items-start justify-between gap-3">
              <div>
                <div class="flex items-center gap-2 text-sm font-semibold text-[color:var(--brand-deep)]">
                  <el-icon><Opportunity /></el-icon>
                  <span>本月使用情况</span>
                </div>
                <p class="mt-2 text-sm text-[color:var(--copy)]">进入新对话会消耗月度额度，画像面板会在每次回复后自动刷新。</p>
              </div>
              <span class="rounded-full bg-[color:var(--surface-muted)] px-3 py-2 text-xs font-semibold text-[color:var(--copy)]">
                {{ loadingProfile ? '刷新中...' : `${memoryProfile?.remainingQuota || 0} 次剩余` }}
              </span>
            </div>

            <div class="mt-5 grid grid-cols-3 gap-3">
              <div class="rounded-[20px] bg-[color:var(--surface-muted)] px-4 py-4">
                <p class="text-xs text-[color:var(--copy)]">总次数</p>
                <p class="mt-2 text-2xl font-semibold text-[color:var(--ink)]">{{ memoryProfile?.monthlyQuota || 0 }}</p>
              </div>
              <div class="rounded-[20px] bg-[color:var(--surface-muted)] px-4 py-4">
                <p class="text-xs text-[color:var(--copy)]">已使用</p>
                <p class="mt-2 text-2xl font-semibold text-[color:var(--ink)]">{{ memoryProfile?.usedQuota || 0 }}</p>
              </div>
              <div class="rounded-[20px] bg-[color:var(--surface-muted)] px-4 py-4">
                <p class="text-xs text-[color:var(--copy)]">剩余</p>
                <p class="mt-2 text-2xl font-semibold text-[color:var(--ink)]">{{ memoryProfile?.remainingQuota || 0 }}</p>
              </div>
            </div>

            <div class="mt-5">
              <div class="flex items-center justify-between text-xs text-[color:var(--copy)]">
                <span>本月进度</span>
                <span>{{ quotaUsedPercent }}%</span>
              </div>
              <div class="mt-2 h-2 rounded-full bg-[color:var(--surface-muted)]">
                <div
                  class="h-2 rounded-full bg-[linear-gradient(135deg,var(--brand)_0%,var(--brand-deep)_100%)]"
                  :style="{ width: `${quotaUsedPercent}%` }"
                />
              </div>
            </div>
          </article>

          <article class="surface-card p-5">
            <div class="flex items-center gap-2 text-sm font-semibold text-[color:var(--brand-deep)]">
              <el-icon><Timer /></el-icon>
              <span>长期记忆</span>
            </div>
            <p class="mt-3 text-sm leading-7 text-[color:var(--copy)]">
              {{ memoryProfile?.memorySummary || '还没有沉淀出的长期记忆。继续对话后，AI 会逐步记住你的偏好和预约倾向。' }}
            </p>
            <p class="mt-4 text-xs text-[color:var(--muted)]">
              最近总结：{{ formatDateTime(memoryProfile?.lastSummarizedAt) }}
            </p>
          </article>

          <article class="surface-card p-5">
            <div class="flex items-center gap-2 text-sm font-semibold text-[color:var(--brand-deep)]">
              <el-icon><Calendar /></el-icon>
              <span>当前预约草稿</span>
            </div>

            <div v-if="memoryProfile?.draft" class="mt-4 space-y-4 text-sm text-[color:var(--copy)]">
              <div class="grid gap-3 sm:grid-cols-2">
                <div>
                  <p class="text-xs text-[color:var(--muted)]">服务</p>
                  <p class="mt-1 font-medium text-[color:var(--ink)]">{{ draftServiceLabel }}</p>
                </div>
                <div>
                  <p class="text-xs text-[color:var(--muted)]">方式</p>
                  <p class="mt-1 font-medium text-[color:var(--ink)]">{{ formatDraftMode(memoryProfile.draft.isHomeService) }}</p>
                </div>
                <div>
                  <p class="text-xs text-[color:var(--muted)]">预约日期</p>
                  <p class="mt-1 font-medium text-[color:var(--ink)]">{{ memoryProfile.draft.appointmentDate || '待确认' }}</p>
                </div>
                <div>
                  <p class="text-xs text-[color:var(--muted)]">预约时间</p>
                  <p class="mt-1 font-medium text-[color:var(--ink)]">{{ memoryProfile.draft.startTime || '待确认' }}</p>
                </div>
              </div>

              <div v-if="memoryProfile.draft.addressSnapshot">
                <p class="text-xs text-[color:var(--muted)]">地址</p>
                <p class="mt-1 leading-7 text-[color:var(--ink)]">{{ memoryProfile.draft.addressSnapshot }}</p>
              </div>

              <div v-if="memoryProfile.draft.contactName || memoryProfile.draft.contactPhone" class="grid gap-3 sm:grid-cols-2">
                <div>
                  <p class="text-xs text-[color:var(--muted)]">联系人</p>
                  <p class="mt-1 font-medium text-[color:var(--ink)]">{{ memoryProfile.draft.contactName || '待确认' }}</p>
                </div>
                <div>
                  <p class="text-xs text-[color:var(--muted)]">联系电话</p>
                  <p class="mt-1 font-medium text-[color:var(--ink)]">{{ memoryProfile.draft.contactPhone || '待确认' }}</p>
                </div>
              </div>

              <div v-if="memoryProfile.draft.userRemark">
                <p class="text-xs text-[color:var(--muted)]">备注</p>
                <p class="mt-1 leading-7 text-[color:var(--ink)]">{{ memoryProfile.draft.userRemark }}</p>
              </div>

              <div class="rounded-[20px] bg-[color:var(--surface-muted)] px-4 py-3">
                <p class="font-medium text-[color:var(--ink)]">
                  {{ memoryProfile.draft.ready ? '信息已基本齐全，可以继续让 AI 帮你提交预约。' : '还差一些关键信息，AI 会继续帮你补齐。' }}
                </p>
                <p v-if="draftMissingLabels.length" class="mt-2 text-xs text-[color:var(--copy)]">
                  当前缺少：{{ draftMissingLabels.join('、') }}
                </p>
                <p class="mt-2 text-xs text-[color:var(--muted)]">
                  最近更新：{{ formatDateTime(memoryProfile.draft.updatedAt) }}
                </p>
              </div>
            </div>

            <p v-else class="mt-4 text-sm leading-7 text-[color:var(--copy)]">
              还没有生成预约草稿。你可以先告诉 AI 想做什么服务、哪天方便、是否需要上门。
            </p>
          </article>

          <article v-if="serviceContext" class="surface-card overflow-hidden p-0">
            <div
              class="h-36 bg-[linear-gradient(135deg,#1f2937_0%,#8c5a2b_46%,#f3d8b6_100%)]"
              :style="serviceContext.coverUrl ? { backgroundImage: `linear-gradient(135deg, rgba(15, 23, 42, 0.55), rgba(140, 90, 43, 0.4)), url(${serviceContext.coverUrl})`, backgroundSize: 'cover', backgroundPosition: 'center' } : undefined"
            />
            <div class="p-5">
              <div class="flex items-start justify-between gap-3">
                <div>
                  <p class="text-xs font-semibold uppercase tracking-[0.18em] text-[color:var(--brand-deep)]">当前服务上下文</p>
                  <h2 class="mt-2 text-xl font-semibold text-[color:var(--ink)]">{{ serviceContext.name }}</h2>
                </div>
                <span class="rounded-full bg-[color:var(--surface-muted)] px-3 py-2 text-xs font-semibold text-[color:var(--copy)]">
                  {{ serviceContext.merchantName }}
                </span>
              </div>

              <div class="mt-4 flex flex-wrap gap-2">
                <span class="tag-chip">{{ formatCurrency(serviceContext.price) }}</span>
                <span class="tag-chip">{{ formatDuration(serviceContext.durationMinutes) }}</span>
                <span class="tag-chip">{{ serviceContext.supportsHomeService ? '支持上门' : '到店服务' }}</span>
              </div>

              <p class="mt-4 text-sm leading-7 text-[color:var(--copy)]">
                {{ serviceContext.shortDescription || '已带入当前服务上下文，你可以直接问它适不适合你，或继续让 AI 帮你推进预约。' }}
              </p>

              <div v-if="serviceContext.tags.length" class="mt-4 flex flex-wrap gap-2">
                <span
                  v-for="tag in serviceContext.tags.slice(0, 4)"
                  :key="tag"
                  class="rounded-full bg-[color:var(--surface-muted)] px-3 py-2 text-xs font-semibold text-[color:var(--copy)]"
                >
                  {{ tag }}
                </span>
              </div>
            </div>
          </article>

          <article v-else class="surface-card p-5">
            <p class="text-sm font-semibold text-[color:var(--brand-deep)]">没有带入特定服务</p>
            <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">
              你现在处在通用 AI 助手模式，更适合先问“我该约什么”“我需要补哪些预约信息”这类问题。
            </p>
          </article>

          <article v-if="loadingServiceContext" class="surface-card p-5">
            <p class="text-sm text-[color:var(--copy)]">正在加载服务上下文...</p>
          </article>
        </div>
      </div>
    </div>
  </section>
</template>
