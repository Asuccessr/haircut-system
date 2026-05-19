<script setup lang="ts">
import { onMounted, reactive, watch } from 'vue'

import { useDashboardStore } from '@/stores/dashboard'

const dashboardStore = useDashboardStore()

const form = reactive({
  featuredBanner: '',
  customerSupport: '',
  onboardingNotice: '',
})

onMounted(async () => {
  if (!dashboardStore.platformSettings) {
    await dashboardStore.loadAdminWorkspace()
  }

  if (dashboardStore.platformSettings) {
    Object.assign(form, dashboardStore.platformSettings)
  }
})

watch(
  () => dashboardStore.platformSettings,
  (settings) => {
    if (settings) {
      Object.assign(form, settings)
    }
  },
  { immediate: true },
)

async function saveSettings() {
  await dashboardStore.saveSettings(form)
}
</script>

<template>
  <article class="surface-card p-6">
    <h2 class="text-xl font-semibold text-[color:var(--ink)]">平台配置</h2>
    <div class="mt-5 grid gap-4">
      <label>
        <span class="app-label">首页 Banner 文案</span>
        <textarea v-model="form.featuredBanner" class="app-textarea" />
      </label>
      <label>
        <span class="app-label">客服邮箱</span>
        <input v-model="form.customerSupport" class="app-input" type="email" >
      </label>
      <label>
        <span class="app-label">入驻说明</span>
        <textarea v-model="form.onboardingNotice" class="app-textarea" />
      </label>
    </div>
    <button class="primary-button mt-5" type="button" @click="saveSettings">保存配置</button>
  </article>
</template>
