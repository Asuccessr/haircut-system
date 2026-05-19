<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, onMounted, reactive, ref, watch } from 'vue'

import {
  createMerchantCouponTemplate,
  getMerchantPlatformCouponPreference,
  getMerchantCouponTemplates,
  pauseMerchantCouponTemplate,
  publishMerchantCouponTemplate,
  updateMerchantPlatformCouponPreference,
} from '@/api'
import DataTableShell from '@/components/common/DataTableShell.vue'
import type {
  CouponTemplateCreateInput,
  CouponIssueMode,
  CouponTemplateListItem,
  CouponTemplateStatus,
  CouponType,
  CouponValidType,
} from '@/types/models'
import { formatCurrency } from '@/utils/format'

const templates = ref<CouponTemplateListItem[]>([])
const loading = ref(false)
const submitting = ref(false)
const errorMessage = ref('')
const platformCouponLoading = ref(false)
const platformCouponSaving = ref(false)
const allowPlatformCoupons = ref(true)
const pagination = reactive({
  page: 1,
  pageSize: 10,
  total: 0,
})

const filters = reactive({
  title: '',
  status: '' as '' | CouponTemplateStatus,
})

const form = reactive({
  title: '',
  couponType: '1' as '1' | '2' | '3',
  thresholdAmount: '',
  discountAmount: '',
  discountRate: '',
  totalStock: '100',
  receiveLimitPerUser: '1',
  issueMode: 'NORMAL' as CouponIssueMode,
  validType: '1' as '1' | '3',
  startTime: '',
  endTime: '',
  validDays: '',
  issueStartTime: '',
  issueEndTime: '',
})

const totalPages = computed(() => Math.max(1, Math.ceil(pagination.total / pagination.pageSize)))

const tableRows = computed(() =>
  templates.value.map((item) => ({
    ...item,
    couponTypeLabel: couponTypeLabel(item.couponType),
    discountText: couponRuleText(item.couponType, item.thresholdAmount, item.discountAmount, item.discountRate),
    inventoryText: inventoryText(item),
    issueModeLabel: issueModeLabel(item.issueMode),
    validityText: validityText(item.validType, item.startTime, item.endTime, item.validDays),
    issueWindowText: timeRangeText(item.issueStartTime, item.issueEndTime),
    statusLabel: templateStatusLabel(item.status),
  })),
)

const columns = [
  { key: 'title', label: '模板标题', width: 180 },
  { key: 'couponTypeLabel', label: '券类型', width: 110 },
  { key: 'issueModeLabel', label: '发放模式', width: 120 },
  { key: 'discountText', label: '优惠规则', width: 220 },
  { key: 'inventoryText', label: '库存', width: 220 },
  { key: 'validityText', label: '有效期', width: 240 },
  { key: 'issueWindowText', label: '发券时间', width: 240 },
  { key: 'statusLabel', label: '状态', width: 110 },
]

watch(
  () => form.couponType,
  (couponType) => {
    if (couponType === '2') {
      form.discountAmount = ''
    } else {
      form.discountRate = ''
    }
  },
)

watch(
  () => form.validType,
  (validType) => {
    if (validType === '1') {
      form.validDays = ''
    } else {
      form.startTime = ''
      form.endTime = ''
    }
  },
)

function errorMessageOf(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function formatDateMinute(value?: string) {
  if (!value) return '--'
  return value.replace('T', ' ').slice(0, 16)
}

function couponTypeLabel(couponType: CouponType) {
  if (couponType === 1) return '满减券'
  if (couponType === 2) return '折扣券'
  return '代金券'
}

function templateStatusLabel(status: CouponTemplateStatus) {
  if (status === 1) return '进行中'
  if (status === 2) return '已暂停'
  if (status === 3) return '已结束'
  return '未开始'
}

function issueModeLabel(issueMode: CouponIssueMode) {
  return issueMode === 'SECKILL' ? '秒杀券' : '普通券'
}

function discountRateText(rate: number) {
  const discount = rate * 10
  return Number.isInteger(discount) ? `${discount} 折` : `${discount.toFixed(1)} 折`
}

function couponRuleText(couponType: CouponType, thresholdAmount: number, discountAmount: number, discountRate: number) {
  if (couponType === 1) {
    return `满 ${formatCurrency(thresholdAmount)} 减 ${formatCurrency(discountAmount)}`
  }
  if (couponType === 2) {
    return thresholdAmount > 0
      ? `满 ${formatCurrency(thresholdAmount)} 享 ${discountRateText(discountRate)}`
      : discountRateText(discountRate)
  }
  if (thresholdAmount > 0) {
    return `满 ${formatCurrency(thresholdAmount)} 减 ${formatCurrency(discountAmount)}`
  }
  return `立减 ${formatCurrency(discountAmount)}`
}

function inventoryText(item: CouponTemplateListItem) {
  const totalStockText = item.totalStock === -1 ? '不限库存' : `总库存 ${item.totalStock}`
  const remainingText = item.remainingStock === -1 ? '剩余不限' : `剩余 ${item.remainingStock}`
  return `${totalStockText} · 已发 ${item.issuedStock} · 已用 ${item.usedStock} · ${remainingText}`
}

function timeRangeText(startTime?: string, endTime?: string) {
  if (!startTime || !endTime) return '--'
  return `${formatDateMinute(startTime)} 至 ${formatDateMinute(endTime)}`
}

function validityText(validType: CouponValidType, startTime?: string, endTime?: string, validDays?: number) {
  if (validType === 1) {
    return timeRangeText(startTime, endTime)
  }
  return `领取后 ${validDays || 0} 天内有效`
}

function canPublish(row: Record<string, unknown>) {
  return row.status === 0 || row.status === 2
}

function canPublishTemplate(row: Record<string, unknown>) {
  return canPublish(row) && row.issueMode !== 'SECKILL'
}

function canPause(row: Record<string, unknown>) {
  return row.status === 1
}

function platformCouponPreferenceLabel() {
  return allowPlatformCoupons.value ? '已开启' : '已关闭'
}

function normalizeTextInput(value: string | number | null | undefined) {
  if (typeof value === 'number') {
    return Number.isFinite(value) ? String(value) : ''
  }
  return value?.trim() || ''
}

function parseOptionalNumber(value: string | number | null | undefined) {
  const trimmed = normalizeTextInput(value)
  if (!trimmed) return undefined
  const parsed = Number(trimmed)
  return Number.isNaN(parsed) ? undefined : parsed
}

function validateCreateForm() {
  const title = normalizeTextInput(form.title)
  if (!title) return '请输入优惠券标题'

  const totalStock = Number(form.totalStock)
  if (!Number.isInteger(totalStock) || (totalStock <= 0 && totalStock !== -1)) {
    return '总库存必须为正整数或 -1'
  }

  const receiveLimitPerUser = normalizeTextInput(form.receiveLimitPerUser) ? Number(form.receiveLimitPerUser) : 1
  if (!Number.isInteger(receiveLimitPerUser) || receiveLimitPerUser < 1) {
    return '每人限领必须是大于等于 1 的整数'
  }

  if (!form.issueStartTime || !form.issueEndTime || form.issueStartTime >= form.issueEndTime) {
    return '请填写合法的发券时间区间'
  }

  const thresholdAmount = parseOptionalNumber(form.thresholdAmount)
  if (thresholdAmount !== undefined && thresholdAmount <= 0) {
    return '使用门槛必须大于 0'
  }

  const discountAmount = parseOptionalNumber(form.discountAmount)
  const discountRate = parseOptionalNumber(form.discountRate)
  const couponType = Number(form.couponType) as CouponType
  if (couponType === 1) {
    if (thresholdAmount === undefined || discountAmount === undefined || discountAmount <= 0) {
      return '满减券必须填写使用门槛和优惠金额'
    }
  } else if (couponType === 2) {
    if (discountRate === undefined || discountRate <= 0 || discountRate >= 1) {
      return '折扣券折扣率必须是 0 到 1 之间的小数，例如 0.80'
    }
  } else if (discountAmount === undefined || discountAmount <= 0) {
    return '代金券必须填写优惠金额'
  }

  const validType = Number(form.validType) as CouponValidType
  if (validType === 1) {
    if (!form.startTime || !form.endTime || form.startTime >= form.endTime) {
      return '请填写合法的固定有效期'
    }
  } else {
    const validDays = Number(form.validDays)
    if (!Number.isInteger(validDays) || validDays < 1) {
      return '领取后有效天数必须是大于等于 1 的整数'
    }
  }

  return ''
}

function buildCreatePayload(): CouponTemplateCreateInput {
  return {
    title: normalizeTextInput(form.title),
    couponType: Number(form.couponType) as CouponType,
    thresholdAmount: parseOptionalNumber(form.thresholdAmount),
    discountAmount: parseOptionalNumber(form.discountAmount),
    discountRate: parseOptionalNumber(form.discountRate),
    totalStock: Number(form.totalStock),
    receiveLimitPerUser: normalizeTextInput(form.receiveLimitPerUser) ? Number(form.receiveLimitPerUser) : 1,
    issueMode: form.issueMode,
    validType: Number(form.validType) as CouponValidType,
    startTime: form.startTime || undefined,
    endTime: form.endTime || undefined,
    validDays: normalizeTextInput(form.validDays) ? Number(form.validDays) : undefined,
    issueStartTime: form.issueStartTime,
    issueEndTime: form.issueEndTime,
  }
}

function resetForm() {
  form.title = ''
  form.couponType = '1'
  form.thresholdAmount = ''
  form.discountAmount = ''
  form.discountRate = ''
  form.totalStock = '100'
  form.receiveLimitPerUser = '1'
  form.issueMode = 'NORMAL'
  form.validType = '1'
  form.startTime = ''
  form.endTime = ''
  form.validDays = ''
  form.issueStartTime = ''
  form.issueEndTime = ''
}

async function loadPlatformCouponPreference() {
  // 商户端单独读取平台券总开关，避免把商家资料页的占位接口带进来。
  platformCouponLoading.value = true
  try {
    const result = await getMerchantPlatformCouponPreference()
    allowPlatformCoupons.value = result.allowPlatformCoupons
  } catch (error) {
    ElMessage.error(errorMessageOf(error, '加载平台券开关失败，请稍后重试。'))
  } finally {
    platformCouponLoading.value = false
  }
}

async function togglePlatformCouponPreference(nextValue: boolean) {
  if (platformCouponSaving.value) {
    return
  }
  platformCouponSaving.value = true
  try {
    const result = await updateMerchantPlatformCouponPreference(nextValue)
    allowPlatformCoupons.value = result.allowPlatformCoupons
    ElMessage.success(result.allowPlatformCoupons ? '已允许本店使用平台券' : '已关闭本店平台券使用')
  } catch (error) {
    ElMessage.error(errorMessageOf(error, '更新平台券开关失败，请稍后重试。'))
  } finally {
    platformCouponSaving.value = false
  }
}

async function loadTemplates(page = pagination.page) {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getMerchantCouponTemplates({
      pageNum: page,
      pageSize: pagination.pageSize,
      title: filters.title || undefined,
      status: filters.status,
    })
    templates.value = result.items
    pagination.page = result.page
    pagination.pageSize = result.pageSize
    pagination.total = result.total
  } catch (error) {
    templates.value = []
    errorMessage.value = errorMessageOf(error, '加载商家优惠券模板失败，请稍后重试。')
    ElMessage.error(errorMessage.value)
  } finally {
    loading.value = false
  }
}

async function submitTemplate() {
  const validationMessage = validateCreateForm()
  if (validationMessage) {
    ElMessage.warning(validationMessage)
    return
  }

  submitting.value = true
  try {
    await createMerchantCouponTemplate(buildCreatePayload())
    resetForm()
    ElMessage.success('优惠券模板已创建')
    await loadTemplates(1)
  } catch (error) {
    ElMessage.error(errorMessageOf(error, '创建优惠券模板失败，请稍后重试。'))
  } finally {
    submitting.value = false
  }
}

async function runTemplateAction(
  action: (templateId: string) => Promise<void>,
  templateId: string,
  successMessage: string,
) {
  try {
    await action(templateId)
    await loadTemplates(pagination.page)
    ElMessage.success(successMessage)
  } catch (error) {
    ElMessage.error(errorMessageOf(error, '优惠券模板操作失败，请稍后重试。'))
  }
}

onMounted(() => {
  // 列表和平台券开关彼此独立，并行初始化即可。
  void loadTemplates(1)
  void loadPlatformCouponPreference()
})
</script>

<template>
  <section class="space-y-5">
    <article class="surface-card p-6">
      <div class="flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
        <div>
          <h2 class="text-xl font-semibold text-[color:var(--ink)]">平台优惠券使用开关</h2>
          <p class="mt-1 text-sm leading-7 text-[color:var(--copy)]">
            关闭后，平台发放的优惠券不再出现在你的店铺详情页和用户下单弹窗里；已领取的平台券仍会保留在用户券包中，但不能用于本店后续订单。
          </p>
        </div>
        <div class="rounded-[20px] border border-[color:var(--line)] bg-[color:var(--surface-muted)] px-4 py-4">
          <p class="text-sm text-[color:var(--copy)]">当前状态</p>
          <div class="mt-3 flex items-center gap-3">
            <button
              class="primary-button px-4 py-2 text-sm"
              type="button"
              :disabled="platformCouponLoading || platformCouponSaving || allowPlatformCoupons"
              @click="togglePlatformCouponPreference(true)"
            >
              开启
            </button>
            <button
              class="secondary-button px-4 py-2 text-sm"
              type="button"
              :disabled="platformCouponLoading || platformCouponSaving || !allowPlatformCoupons"
              @click="togglePlatformCouponPreference(false)"
            >
              关闭
            </button>
            <span class="text-sm font-semibold text-[color:var(--brand-deep)]">
              {{ platformCouponLoading ? '读取中...' : platformCouponPreferenceLabel() }}
            </span>
          </div>
        </div>
      </div>
    </article>

    <article class="surface-card p-6">
      <div class="flex flex-col gap-2 md:flex-row md:items-end md:justify-between">
        <div>
          <h2 class="text-xl font-semibold text-[color:var(--ink)]">优惠券管理</h2>
          <p class="mt-1 text-sm leading-7 text-[color:var(--copy)]">
            商户端只创建本店普通券；平台秒杀券由管理员统一发放，并仅对已开启平台券使用的商户生效。
          </p>
        </div>
        <p class="text-xs text-[color:var(--muted)]">折扣券请按 0.80 这类小数填写折扣率</p>
      </div>

      <div class="mt-6 grid gap-4 md:grid-cols-2 xl:grid-cols-4">
        <label class="xl:col-span-2">
          <span class="app-label">优惠券标题</span>
          <input v-model="form.title" class="app-input" maxlength="100" type="text" placeholder="例如：工作日满 100 减 20">
        </label>
        <label>
          <span class="app-label">券类型</span>
          <select v-model="form.couponType" class="app-select">
            <option value="1">满减券</option>
            <option value="2">折扣券</option>
            <option value="3">代金券</option>
          </select>
        </label>
        <label>
          <span class="app-label">总库存</span>
          <input v-model="form.totalStock" class="app-input" type="number" placeholder="100 或 -1">
        </label>
        <label>
          <span class="app-label">发放模式</span>
          <div class="app-input flex items-center bg-[color:var(--surface-muted)] text-sm text-[color:var(--copy)]">
            商户端仅支持普通券
          </div>
        </label>

        <label v-if="form.couponType !== '2'">
          <span class="app-label">使用门槛</span>
          <input v-model="form.thresholdAmount" class="app-input" type="number" min="0" step="0.01" placeholder="可选，满减券必填">
        </label>
        <label v-if="form.couponType !== '2'">
          <span class="app-label">{{ form.couponType === '1' ? '优惠金额' : '立减金额' }}</span>
          <input v-model="form.discountAmount" class="app-input" type="number" min="0" step="0.01" placeholder="例如 20">
        </label>
        <label v-if="form.couponType === '2'">
          <span class="app-label">使用门槛</span>
          <input v-model="form.thresholdAmount" class="app-input" type="number" min="0" step="0.01" placeholder="可选">
        </label>
        <label v-if="form.couponType === '2'">
          <span class="app-label">折扣率</span>
          <input v-model="form.discountRate" class="app-input" type="number" min="0.01" max="0.99" step="0.01" placeholder="例如 0.80">
        </label>
        <label>
          <span class="app-label">每人限领</span>
          <input v-model="form.receiveLimitPerUser" class="app-input" type="number" min="1" step="1" placeholder="默认 1">
        </label>

        <label>
          <span class="app-label">有效期类型</span>
          <select v-model="form.validType" class="app-select">
            <option value="1">固定有效期</option>
            <option value="3">领取后 N 天有效</option>
          </select>
        </label>
        <label v-if="form.validType === '1'">
          <span class="app-label">有效开始时间</span>
          <input v-model="form.startTime" class="app-input" type="datetime-local">
        </label>
        <label v-if="form.validType === '1'">
          <span class="app-label">有效结束时间</span>
          <input v-model="form.endTime" class="app-input" type="datetime-local">
        </label>
        <label v-else>
          <span class="app-label">领取后有效天数</span>
          <input v-model="form.validDays" class="app-input" type="number" min="1" step="1" placeholder="例如 7">
        </label>

        <label>
          <span class="app-label">发券开始时间</span>
          <input v-model="form.issueStartTime" class="app-input" type="datetime-local">
        </label>
        <label>
          <span class="app-label">发券结束时间</span>
          <input v-model="form.issueEndTime" class="app-input" type="datetime-local">
        </label>
      </div>

      <div class="mt-5 flex flex-wrap gap-3">
        <button class="primary-button" type="button" :disabled="submitting" @click="submitTemplate">
          {{ submitting ? '创建中...' : '创建优惠券模板' }}
        </button>
        <button class="secondary-button" type="button" @click="resetForm">重置表单</button>
      </div>
    </article>

    <article class="surface-card p-5">
      <div class="grid gap-4 md:grid-cols-4">
        <label class="md:col-span-2">
          <span class="app-label">标题筛选</span>
          <input v-model="filters.title" class="app-input" type="text" placeholder="输入优惠券标题关键词">
        </label>
        <label>
          <span class="app-label">状态</span>
          <select v-model="filters.status" class="app-select">
            <option value="">全部</option>
            <option :value="0">未开始</option>
            <option :value="1">进行中</option>
            <option :value="2">已暂停</option>
            <option :value="3">已结束</option>
          </select>
        </label>
        <div class="flex items-end">
          <button class="primary-button w-full" type="button" @click="loadTemplates(1)">筛选</button>
        </div>
      </div>
      <p v-if="errorMessage" class="mt-3 text-sm text-[color:var(--danger)]">{{ errorMessage }}</p>
    </article>

    <DataTableShell
      title="优惠券模板列表"
      description="展示当前商家所有模板的库存、有效期和发券状态，并支持发布和暂停。"
      :columns="columns"
      :rows="tableRows as unknown as Array<Record<string, unknown>>"
      row-key="id"
    >
      <template #actions="{ row }">
        <div class="flex flex-col gap-2">
          <p
            v-if="row.issueMode === 'SECKILL'"
            class="text-xs text-[color:var(--muted)]"
          >
            秒杀券仅平台管理员可发布
          </p>
          <div class="flex flex-wrap gap-2">
          <button
            v-if="canPublishTemplate(row)"
            class="text-sm font-semibold text-emerald-700"
            type="button"
            @click="runTemplateAction(publishMerchantCouponTemplate, String(row.id), '优惠券模板已发布')"
          >
            发布
          </button>
          <button
            v-if="canPause(row)"
            class="text-sm font-semibold text-amber-700"
            type="button"
            @click="runTemplateAction(pauseMerchantCouponTemplate, String(row.id), '优惠券模板已暂停')"
          >
            暂停
          </button>
          </div>
        </div>
      </template>
      <template #toolbar>
        <div class="flex items-center gap-2 text-sm text-[color:var(--copy)]">
          <span>{{ loading ? '加载中...' : `第 ${pagination.page} / ${totalPages} 页` }}</span>
          <button class="secondary-button px-3 py-2 text-xs" type="button" :disabled="pagination.page <= 1" @click="loadTemplates(pagination.page - 1)">上一页</button>
          <button class="secondary-button px-3 py-2 text-xs" type="button" :disabled="pagination.page >= totalPages" @click="loadTemplates(pagination.page + 1)">下一页</button>
        </div>
      </template>
    </DataTableShell>
  </section>
</template>
