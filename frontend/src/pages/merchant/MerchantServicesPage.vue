<script setup lang="ts">
import { onMounted, reactive } from 'vue'

import DataTableShell from '@/components/common/DataTableShell.vue'
import { useDashboardStore } from '@/stores/dashboard'
import { useServicesStore } from '@/stores/services'

const dashboardStore = useDashboardStore()
const servicesStore = useServicesStore()

const form = reactive({
  categoryId: '',
  serviceName: '',
  coverUrl: '',
  description: '',
  price: 188,
  duration: 60,
  supportHomeService: false,
  tagsText: '',
  mediaUrlsText: '',
})

const columns = [
  { key: 'name', label: '服务名称' },
  { key: 'categoryName', label: '分类' },
  { key: 'price', label: '价格', formatter: (row: Record<string, unknown>) => `¥${row.price}` },
  { key: 'durationMinutes', label: '时长', formatter: (row: Record<string, unknown>) => `${row.durationMinutes} 分钟` },
  {
    key: 'supportsHomeService',
    label: '上门',
    formatter: (row: Record<string, unknown>) => (row.supportsHomeService ? '支持' : '仅到店'),
  },
]

function splitTextList(value: string) {
  return value
    .split(/[\n,，]/)
    .map((item) => item.trim())
    .filter(Boolean)
}

onMounted(async () => {
  if (servicesStore.categories.length === 0) {
    await servicesStore.loadCategories()
  }

  if (dashboardStore.merchantServices.length === 0) {
    await dashboardStore.loadMerchantServices()
  }
})

async function saveService() {
  await dashboardStore.saveMerchantServiceDraft({
    categoryId: form.categoryId,
    serviceName: form.serviceName,
    coverUrl: form.coverUrl,
    description: form.description,
    price: Number(form.price),
    duration: Number(form.duration),
    supportHomeService: form.supportHomeService,
    tags: splitTextList(form.tagsText),
    mediaUrls: splitTextList(form.mediaUrlsText),
  })

  form.categoryId = ''
  form.serviceName = ''
  form.coverUrl = ''
  form.description = ''
  form.price = 188
  form.duration = 60
  form.supportHomeService = false
  form.tagsText = ''
  form.mediaUrlsText = ''
}

async function removeService(row: Record<string, unknown>) {
  const serviceId = String(row.id || '')
  if (!serviceId) {
    return
  }

  if (!window.confirm('确认删除该服务吗？')) {
    return
  }

  await dashboardStore.removeMerchantService(serviceId)
}
</script>

<template>
  <section class="space-y-6">
    <article class="surface-card p-6">
      <h2 class="text-xl font-semibold text-[color:var(--ink)]">新建服务</h2>
      <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">字段已对齐后端 `ServiceCreateDTO`，提交后会走真实接口。</p>
      <div class="mt-5 grid gap-4 md:grid-cols-2">
        <label>
          <span class="app-label">服务分类 *</span>
          <select v-model="form.categoryId" class="app-select">
            <option value="">请选择分类</option>
            <option v-for="category in servicesStore.categories" :key="category.id" :value="category.id">
              {{ category.name }}
            </option>
          </select>
        </label>
        <label>
          <span class="app-label">服务名称 *</span>
          <input v-model="form.serviceName" class="app-input" type="text" placeholder="例如：春季焕新剪发" >
        </label>
        <label>
          <span class="app-label">价格 *</span>
          <input v-model.number="form.price" class="app-input" type="number" min="1" >
        </label>
        <label>
          <span class="app-label">时长（分钟）*</span>
          <input v-model.number="form.duration" class="app-input" type="number" min="1" step="10" >
        </label>
        <label class="md:col-span-2">
          <span class="app-label">封面图 URL（可选）</span>
          <input v-model="form.coverUrl" class="app-input" type="text" placeholder="https://..." >
        </label>
        <label class="md:col-span-2">
          <span class="app-label">服务描述（可选）</span>
          <textarea v-model="form.description" class="app-textarea" placeholder="简要描述服务内容和适合人群" />
        </label>
        <label>
          <span class="app-label">标签（可选）</span>
          <input v-model="form.tagsText" class="app-input" type="text" placeholder="可用逗号分隔，例如：修颜,自然层次" >
        </label>
        <label>
          <span class="app-label">服务图片 URL（可选）</span>
          <textarea v-model="form.mediaUrlsText" class="app-textarea" placeholder="可用换行或逗号分隔多个 URL" />
        </label>
      </div>
      <label class="mt-5 flex items-center gap-3 rounded-2xl border border-[color:var(--line)] bg-[color:var(--surface-muted)] px-4 py-3">
        <input v-model="form.supportHomeService" class="h-5 w-5 accent-[color:var(--brand)]" type="checkbox" >
        <span class="text-sm font-semibold text-[color:var(--ink)]">支持上门服务</span>
      </label>
      <button class="primary-button mt-5" type="button" @click="saveService">保存服务</button>
      <p v-if="dashboardStore.errorMessage" class="mt-3 text-sm text-[color:var(--danger)]">
        {{ dashboardStore.errorMessage }}
      </p>
    </article>

    <DataTableShell
      title="服务管理"
      description="当前列表通过 `/catalog/services?merchantId=` 临时展示，仅包含已审核且已发布服务。"
      :columns="columns"
      :rows="dashboardStore.merchantServices as unknown as Array<Record<string, unknown>>"
    >
      <template #actions="{ row }">
        <button class="text-sm font-semibold text-[color:var(--danger)]" type="button" @click="removeService(row)">
          删除
        </button>
      </template>
    </DataTableShell>
  </section>
</template>
