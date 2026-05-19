<script setup lang="ts">
import { onMounted, reactive, watch } from 'vue'

import { useDashboardStore } from '@/stores/dashboard'

const dashboardStore = useDashboardStore()

const form = reactive({
  name: '',
  contactPhone: '',
  address: '',
  openingHours: '',
  introduction: '',
})

onMounted(async () => {
  if (!dashboardStore.merchantProfile) {
    await dashboardStore.loadMerchantWorkspace()
  }

  if (dashboardStore.merchantProfile) {
    Object.assign(form, dashboardStore.merchantProfile)
  }
})

watch(
  () => dashboardStore.merchantProfile,
  (profile) => {
    if (profile) {
      Object.assign(form, profile)
    }
  },
  { immediate: true },
)

async function saveProfile() {
  await dashboardStore.saveMerchantProfileDraft(form)
}
</script>

<template>
  <article class="surface-card p-6">
    <h2 class="text-xl font-semibold text-[color:var(--ink)]">店铺资料</h2>
    <div class="mt-5 grid gap-4 md:grid-cols-2">
      <label>
        <span class="app-label">店铺名称</span>
        <input v-model="form.name" class="app-input" type="text" >
      </label>
      <label>
        <span class="app-label">联系电话</span>
        <input v-model="form.contactPhone" class="app-input" type="text" >
      </label>
      <label class="md:col-span-2">
        <span class="app-label">门店地址</span>
        <input v-model="form.address" class="app-input" type="text" >
      </label>
      <label>
        <span class="app-label">营业时间</span>
        <input v-model="form.openingHours" class="app-input" type="text" >
      </label>
      <label class="md:col-span-2">
        <span class="app-label">店铺介绍</span>
        <textarea v-model="form.introduction" class="app-textarea" />
      </label>
    </div>
    <button class="primary-button mt-5" type="button" @click="saveProfile">保存资料</button>
  </article>
</template>
