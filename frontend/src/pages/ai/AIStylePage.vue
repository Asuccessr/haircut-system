<script setup lang="ts">
import { MagicStick, PictureRounded, Promotion } from '@element-plus/icons-vue'
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'

import { getAiEntryContent, NotImplementedApiError } from '@/api'
import BackendPendingState from '@/components/common/BackendPendingState.vue'

const entry = ref<Awaited<ReturnType<typeof getAiEntryContent>> | null>(null)
const pendingReason = ref('')

onMounted(async () => {
  try {
    entry.value = await getAiEntryContent()
    pendingReason.value = ''
  } catch (error) {
    entry.value = null
    if (error instanceof NotImplementedApiError) {
      pendingReason.value = error.message
      return
    }
    pendingReason.value = error instanceof Error ? error.message : 'AI 页面接口加载失败，请稍后重试。'
  }
})
</script>

<template>
  <section class="section-block">
    <div class="page-shell space-y-8">
      <BackendPendingState
        v-if="pendingReason"
        :description="pendingReason"
        feature-key="ai.entry"
      />

      <div class="grid gap-8 lg:grid-cols-[1.1fr_0.9fr] lg:items-center">
        <div class="space-y-5">
          <span class="eyebrow">AI 发型灵感入口</span>
          <h1 class="text-5xl font-semibold text-[color:var(--ink)]">首期先把“懂你适合什么”讲清楚，再把它引回预约链路</h1>
          <p class="max-w-2xl text-lg leading-8 text-[color:var(--copy)]">
            这一版不做真实上传与识别，而是用完整的信息架构告诉用户：未来 AI 会怎样帮助他们更快做决定。
          </p>
          <div class="flex flex-wrap gap-3">
            <RouterLink class="primary-button" to="/services">去看相关服务</RouterLink>
            <RouterLink class="secondary-button" to="/">回到首页</RouterLink>
          </div>
        </div>

        <div class="surface-card overflow-hidden p-6">
          <div class="rounded-[30px] bg-[linear-gradient(135deg,#1f2937_0%,#8c5a2b_42%,#f6ddbf_100%)] p-6 text-white">
            <p class="text-xs font-semibold uppercase tracking-[0.22em] text-white/70">Preview Flow</p>
            <div class="mt-5 grid gap-4">
              <article class="rounded-[24px] bg-white/12 p-4 backdrop-blur">
                <p class="text-sm font-semibold">步骤 1</p>
                <p class="mt-2 text-lg font-semibold">上传清晰正脸照</p>
                <p class="mt-2 text-sm text-white/80">给出拍摄建议和隐私说明，降低用户焦虑。</p>
              </article>
              <article class="rounded-[24px] bg-white/12 p-4 backdrop-blur">
                <p class="text-sm font-semibold">步骤 2</p>
                <p class="mt-2 text-lg font-semibold">得到脸型与风格方向</p>
                <p class="mt-2 text-sm text-white/80">输出更像“时尚顾问”而不是冷冰冰识别结果。</p>
              </article>
              <article class="rounded-[24px] bg-white/12 p-4 backdrop-blur">
                <p class="text-sm font-semibold">步骤 3</p>
                <p class="mt-2 text-lg font-semibold">跳转对应服务完成预约</p>
                <p class="mt-2 text-sm text-white/80">最终把推荐结果沉到服务列表和详情页完成转化。</p>
              </article>
            </div>
          </div>
        </div>
      </div>

      <div class="grid gap-5 lg:grid-cols-3">
        <article class="surface-card p-6">
          <el-icon class="text-[color:var(--brand-deep)]"><PictureRounded /></el-icon>
          <h2 class="mt-4 text-xl font-semibold text-[color:var(--ink)]">{{ entry?.title ?? 'AI 入口说明' }}</h2>
          <p class="mt-3 text-sm leading-7 text-[color:var(--copy)]">
            {{ entry?.privacyNote ?? '入口页强调隐私与流程透明，减少用户上传照片前的顾虑。' }}
          </p>
        </article>
        <article class="surface-card p-6">
          <el-icon class="text-[color:var(--brand-deep)]"><MagicStick /></el-icon>
          <h2 class="mt-4 text-xl font-semibold text-[color:var(--ink)]">推荐风格卡片</h2>
          <div class="mt-4 flex flex-wrap gap-2">
            <span class="tag-chip">锁骨层次发</span>
            <span class="tag-chip">轻法式刘海</span>
            <span class="tag-chip">奶茶冷棕</span>
            <span class="tag-chip">空气感纹理</span>
          </div>
        </article>
        <article class="surface-card p-6">
          <el-icon class="text-[color:var(--brand-deep)]"><Promotion /></el-icon>
          <h2 class="mt-4 text-xl font-semibold text-[color:var(--ink)]">结果页 CTA</h2>
          <p class="mt-3 text-sm leading-7 text-[color:var(--copy)]">
            推荐结果不会停在“看一看”，而是直接跳到相关服务列表，继续完成预约。
          </p>
        </article>
      </div>

      <article class="surface-card p-6">
        <h2 class="text-2xl font-semibold text-[color:var(--ink)]">三步式单页向导预览</h2>
        <div class="mt-6 grid gap-4 lg:grid-cols-3">
          <article v-for="(item, index) in entry?.steps ?? []" :key="item" class="rounded-[24px] bg-[color:var(--surface-muted)] p-5">
            <p class="text-sm font-semibold text-[color:var(--brand-deep)]">步骤 0{{ index + 1 }}</p>
            <p class="mt-3 text-lg font-semibold text-[color:var(--ink)]">{{ item }}</p>
          </article>
        </div>
      </article>
    </div>
  </section>
</template>
