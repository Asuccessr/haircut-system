<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'

import { uploadImageToOss } from '@/api'
import DataTableShell from '@/components/common/DataTableShell.vue'
import { useDashboardStore } from '@/stores/dashboard'
import { useServicesStore } from '@/stores/services'
import type { UploadState } from '@/types/upload'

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

const editingServiceId = ref('')
const submitting = ref(false)
const coverUploadState = ref<UploadState>('idle')
const mediaUploadState = ref<UploadState>('idle')
const uploadMessage = ref('')
const serviceMediaUrls = ref<string[]>([])

const columns = [
  { key: 'serviceName', label: '服务名称' },
  { key: 'categoryName', label: '分类' },
  { key: 'price', label: '价格', formatter: (row: Record<string, unknown>) => `¥${row.price}` },
  { key: 'duration', label: '时长', formatter: (row: Record<string, unknown>) => `${row.duration} 分钟` },
  { key: 'auditStatus', label: '审核状态', formatter: (row: Record<string, unknown>) => mapAuditStatus(String(row.auditStatus || '')) },
  {
    key: 'publishStatus',
    label: '发布状态',
    formatter: (row: Record<string, unknown>) => mapPublishStatus(String(row.publishStatus || '')),
  },
]

function errorMessageOf(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

const currentPage = computed(() => dashboardStore.merchantServicePagination.page)
const pageSize = computed(() => dashboardStore.merchantServicePagination.pageSize)
const total = computed(() => dashboardStore.merchantServicePagination.total)
const totalPages = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)))

function splitTextList(value: string) {
  return value
    .split(/[\n,，]/)
    .map((item) => item.trim())
    .filter(Boolean)
}

function resetForm() {
  editingServiceId.value = ''
  form.categoryId = ''
  form.serviceName = ''
  form.coverUrl = ''
  form.description = ''
  form.price = 188
  form.duration = 60
  form.supportHomeService = false
  form.tagsText = ''
  form.mediaUrlsText = ''
  serviceMediaUrls.value = []
  uploadMessage.value = ''
  coverUploadState.value = 'idle'
  mediaUploadState.value = 'idle'
}

function mapAuditStatus(status: string) {
  if (status === 'APPROVED') {
    return '审核通过'
  }
  if (status === 'REJECTED') {
    return '审核驳回'
  }
  return '待审核'
}

function mapPublishStatus(status: string) {
  if (status === 'PUBLISHED') {
    return '已上架'
  }
  if (status === 'OFFLINE') {
    return '已下架'
  }
  return '草稿'
}

onMounted(async () => {
  if (servicesStore.categories.length === 0) {
    await servicesStore.loadCategories()
  }
  if (dashboardStore.merchantServices.length === 0) {
    await dashboardStore.loadMerchantServices(1, pageSize.value)
  }
})

async function saveService() {
  submitting.value = true
  try {
    const isEditing = Boolean(editingServiceId.value)
    const payload = {
      categoryId: form.categoryId,
      serviceName: form.serviceName,
      coverUrl: form.coverUrl,
      description: form.description,
      price: Number(form.price),
      duration: Number(form.duration),
      supportHomeService: form.supportHomeService,
      tags: splitTextList(form.tagsText),
      mediaUrls: serviceMediaUrls.value,
    }
    if (isEditing) {
      await dashboardStore.updateMerchantServiceDraft(editingServiceId.value, payload)
    } else {
      await dashboardStore.saveMerchantServiceDraft(payload)
    }
    resetForm()
    ElMessage.success(isEditing ? '服务已更新' : '服务已创建，等待审核')
  } catch (error) {
    ElMessage.error(errorMessageOf(error, '保存商家服务失败，请稍后重试。'))
  } finally {
    submitting.value = false
  }
}

function startEdit(row: Record<string, unknown>) {
  editingServiceId.value = String(row.id || '')
  form.categoryId = String(row.categoryId || '')
  form.serviceName = String(row.serviceName || '')
  form.coverUrl = String(row.coverUrl || '')
  form.description = String(row.description || '')
  form.price = Number(row.price || 0)
  form.duration = Number(row.duration || 0)
  form.supportHomeService = Boolean(row.supportHomeService)
  form.tagsText = Array.isArray(row.tags) ? row.tags.join(',') : ''
  serviceMediaUrls.value = Array.isArray(row.mediaUrls) ? row.mediaUrls.map((item) => String(item)) : []
  form.mediaUrlsText = serviceMediaUrls.value.join('\n')
}

async function uploadCover(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) {
    return
  }

  coverUploadState.value = 'uploading'
  uploadMessage.value = ''
  try {
    form.coverUrl = await uploadImageToOss(file, 'SERVICE_COVER')
    coverUploadState.value = 'success'
    uploadMessage.value = '服务封面上传成功'
    ElMessage.success('服务封面上传成功')
  } catch (error) {
    coverUploadState.value = 'error'
    uploadMessage.value = errorMessageOf(error, '服务封面上传失败，请稍后重试。')
    ElMessage.error(uploadMessage.value)
  } finally {
    input.value = ''
  }
}

async function uploadServiceMedia(event: Event) {
  const input = event.target as HTMLInputElement
  const files = Array.from(input.files ?? [])
  if (files.length === 0) {
    return
  }

  mediaUploadState.value = 'uploading'
  uploadMessage.value = ''
  try {
    for (const file of files) {
      const url = await uploadImageToOss(file, 'SERVICE_MEDIA')
      serviceMediaUrls.value.push(url)
    }
    form.mediaUrlsText = serviceMediaUrls.value.join('\n')
    mediaUploadState.value = 'success'
    uploadMessage.value = '服务图片上传成功'
    ElMessage.success('服务图片上传成功')
  } catch (error) {
    mediaUploadState.value = 'error'
    uploadMessage.value = errorMessageOf(error, '服务图片上传失败，请稍后重试。')
    ElMessage.error(uploadMessage.value)
  } finally {
    input.value = ''
  }
}

function removeServiceMedia(index: number) {
  serviceMediaUrls.value.splice(index, 1)
  form.mediaUrlsText = serviceMediaUrls.value.join('\n')
}

async function removeService(row: Record<string, unknown>) {
  const serviceId = String(row.id || '')
  if (!serviceId) {
    return
  }
  try {
    await ElMessageBox.confirm('删除后该服务将不可恢复，确认继续吗？', '删除服务', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await dashboardStore.removeMerchantService(serviceId)
    ElMessage.success('服务已删除')
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(errorMessageOf(error, '删除商家服务失败，请稍后重试。'))
  }
}

async function publishService(row: Record<string, unknown>) {
  const serviceId = String(row.id || '')
  if (!serviceId) {
    return
  }
  try {
    await dashboardStore.publishMerchantServiceById(serviceId)
    ElMessage.success('服务已上架')
  } catch (error) {
    ElMessage.error(errorMessageOf(error, '上架服务失败，请稍后重试。'))
  }
}

async function unpublishService(row: Record<string, unknown>) {
  const serviceId = String(row.id || '')
  if (!serviceId) {
    return
  }
  try {
    await dashboardStore.unpublishMerchantServiceById(serviceId)
    ElMessage.success('服务已下架')
  } catch (error) {
    ElMessage.error(errorMessageOf(error, '下架服务失败，请稍后重试。'))
  }
}

async function goPrevPage() {
  if (currentPage.value <= 1) {
    return
  }
  await dashboardStore.loadMerchantServices(currentPage.value - 1, pageSize.value)
}

async function goNextPage() {
  if (currentPage.value >= totalPages.value) {
    return
  }
  await dashboardStore.loadMerchantServices(currentPage.value + 1, pageSize.value)
}
</script>

<template>
  <section class="space-y-6">
    <article class="surface-card p-6">
      <h2 class="text-xl font-semibold text-[color:var(--ink)]">{{ editingServiceId ? '编辑服务' : '新建服务' }}</h2>
      <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">
        新建走 `POST /api/merchant/catalog/add`，编辑走 `PUT /api/merchant/catalog/update/{serviceId}`。
      </p>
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
          <input v-model="form.serviceName" class="app-input" type="text" placeholder="例如：韩式层次剪发">
        </label>
        <label>
          <span class="app-label">价格 *</span>
          <input v-model.number="form.price" class="app-input" type="number" min="1">
        </label>
        <label>
          <span class="app-label">时长（分钟）*</span>
          <input v-model.number="form.duration" class="app-input" type="number" min="1" step="10">
        </label>
        <label class="md:col-span-2">
          <span class="app-label">服务封面（可选）</span>
          <div class="rounded-2xl border border-[color:var(--line)] bg-[color:var(--surface-muted)] p-4">
            <div class="flex flex-wrap items-center gap-4">
              <img
                v-if="form.coverUrl"
                :src="form.coverUrl"
                alt="服务封面预览"
                class="h-20 w-28 rounded-2xl object-cover"
              >
              <div v-else class="flex h-20 w-28 items-center justify-center rounded-2xl bg-white text-sm text-[color:var(--copy)]">
                封面
              </div>
              <label class="secondary-button cursor-pointer">
                <input class="sr-only" type="file" accept="image/jpeg,image/png,image/webp" :disabled="coverUploadState === 'uploading'" @change="uploadCover">
                {{ coverUploadState === 'uploading' ? '上传中...' : '上传封面' }}
              </label>
            </div>
          </div>
        </label>
        <label class="md:col-span-2">
          <span class="app-label">服务描述（可选）</span>
          <textarea v-model="form.description" class="app-textarea" placeholder="简要描述服务内容和适合人群" />
        </label>
        <label>
          <span class="app-label">标签（可选）</span>
          <input v-model="form.tagsText" class="app-input" type="text" placeholder="用逗号分隔，例如：修颜,自然层次">
        </label>
        <label>
          <span class="app-label">服务图片（可选）</span>
          <div class="rounded-2xl border border-[color:var(--line)] bg-[color:var(--surface-muted)] p-4">
            <label class="secondary-button inline-flex cursor-pointer">
              <input class="sr-only" type="file" accept="image/jpeg,image/png,image/webp" multiple :disabled="mediaUploadState === 'uploading'" @change="uploadServiceMedia">
              {{ mediaUploadState === 'uploading' ? '上传中...' : '上传图片' }}
            </label>
            <div v-if="serviceMediaUrls.length" class="mt-4 grid grid-cols-2 gap-3">
              <div v-for="(url, index) in serviceMediaUrls" :key="url" class="relative">
                <img :src="url" alt="服务图片预览" class="h-20 w-full rounded-2xl object-cover">
                <button
                  class="absolute right-2 top-2 rounded-full bg-white/90 px-2 py-1 text-xs font-semibold text-[color:var(--danger)]"
                  type="button"
                  @click="removeServiceMedia(index)"
                >
                  移除
                </button>
              </div>
            </div>
          </div>
        </label>
      </div>
      <p v-if="uploadMessage" class="mt-3 text-sm text-[color:var(--copy)]">{{ uploadMessage }}</p>
      <label class="mt-5 flex items-center gap-3 rounded-2xl border border-[color:var(--line)] bg-[color:var(--surface-muted)] px-4 py-3">
        <input v-model="form.supportHomeService" class="h-5 w-5 accent-[color:var(--brand)]" type="checkbox">
        <span class="text-sm font-semibold text-[color:var(--ink)]">支持上门服务</span>
      </label>
      <div class="mt-5 flex flex-wrap gap-3">
        <button class="primary-button" type="button" :disabled="submitting" @click="saveService">
          {{ submitting ? '提交中...' : editingServiceId ? '保存修改' : '创建服务' }}
        </button>
        <button v-if="editingServiceId" class="secondary-button" type="button" @click="resetForm">取消编辑</button>
      </div>
      <p v-if="dashboardStore.errorMessage" class="mt-3 text-sm text-[color:var(--danger)]">
        {{ dashboardStore.errorMessage }}
      </p>
    </article>

    <DataTableShell
      title="服务管理"
      description="列表走 `/api/merchant/catalog/myService`，可直接执行编辑、上架、下架、删除。"
      :columns="columns"
      :rows="dashboardStore.merchantServices as unknown as Array<Record<string, unknown>>"
    >
      <template #actions="{ row }">
        <div class="flex flex-wrap gap-3">
          <button class="text-sm font-semibold text-slate-700" type="button" @click="startEdit(row)">编辑</button>
          <button
            v-if="row.publishStatus !== 'PUBLISHED'"
            class="text-sm font-semibold text-emerald-700"
            type="button"
            @click="publishService(row)"
          >
            上架
          </button>
          <button
            v-else
            class="text-sm font-semibold text-amber-700"
            type="button"
            @click="unpublishService(row)"
          >
            下架
          </button>
          <button class="text-sm font-semibold text-[color:var(--danger)]" type="button" @click="removeService(row)">
            删除
          </button>
        </div>
      </template>
      <template #toolbar>
        <div class="flex items-center gap-2 text-sm text-[color:var(--copy)]">
          <span>第 {{ currentPage }} / {{ totalPages }} 页</span>
          <button class="secondary-button px-3 py-2 text-xs" type="button" :disabled="currentPage <= 1" @click="goPrevPage">上一页</button>
          <button class="secondary-button px-3 py-2 text-xs" type="button" :disabled="currentPage >= totalPages" @click="goNextPage">下一页</button>
        </div>
      </template>
    </DataTableShell>
  </section>
</template>
