<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'

import {
  createScheduleException,
  createScheduleRule,
  deleteScheduleRule,
  getScheduleExceptions,
  getScheduleRules,
  updateScheduleRule,
} from '@/api'
import DataTableShell from '@/components/common/DataTableShell.vue'
import type { ScheduleException, ScheduleRule } from '@/types/models'

const rules = ref<ScheduleRule[]>([])
const exceptions = ref<ScheduleException[]>([])
const loading = ref(false)
const errorMessage = ref('')
const editingRuleId = ref('')

const ruleForm = reactive({
  weekday: 1,
  startTime: '09:00',
  endTime: '18:00',
  unitMinutes: 30,
  status: 1,
})

const exceptionForm = reactive({
  scheduleDate: '',
  exceptionType: 'CLOSED',
  startTime: '',
  endTime: '',
  remark: '',
})

const exceptionFilter = reactive({
  startDate: '',
  endDate: '',
})

const weekdayLabels = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']

const ruleColumns = [
  { key: 'weekdayLabel', label: '星期' },
  { key: 'timeRange', label: '营业时间' },
  { key: 'unitMinutes', label: '粒度（分钟）' },
  { key: 'statusLabel', label: '状态' },
]

const exceptionColumns = [
  { key: 'scheduleDate', label: '日期' },
  { key: 'exceptionTypeLabel', label: '类型' },
  { key: 'timeRange', label: '时间' },
  { key: 'remark', label: '备注' },
]

function errorMessageOf(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

const ruleRows = computed(() =>
  rules.value.map((item) => ({
    ...item,
    weekdayLabel: weekdayLabels[item.weekday - 1] || `周${item.weekday}`,
    timeRange: `${item.startTime.slice(0, 5)}-${item.endTime.slice(0, 5)}`,
    statusLabel: item.status === 1 ? '启用' : '停用',
  })),
)

const exceptionRows = computed(() =>
  exceptions.value.map((item) => ({
    ...item,
    exceptionTypeLabel: item.exceptionType === 'CLOSED' ? '休息' : item.exceptionType === 'OPEN' ? '临时营业' : '自定义',
    timeRange: item.startTime && item.endTime ? `${item.startTime.slice(0, 5)}-${item.endTime.slice(0, 5)}` : '全天',
  })),
)

function resetRuleForm() {
  editingRuleId.value = ''
  ruleForm.weekday = 1
  ruleForm.startTime = '09:00'
  ruleForm.endTime = '18:00'
  ruleForm.unitMinutes = 30
  ruleForm.status = 1
}

function validateRule() {
  if (ruleForm.startTime >= ruleForm.endTime) {
    throw new Error('排班开始时间必须早于结束时间')
  }
}

async function loadAll() {
  loading.value = true
  errorMessage.value = ''
  try {
    const [ruleData, exceptionData] = await Promise.all([
      getScheduleRules(),
      getScheduleExceptions({
        startDate: exceptionFilter.startDate || undefined,
        endDate: exceptionFilter.endDate || undefined,
      }),
    ])
    rules.value = ruleData
    exceptions.value = exceptionData
  } catch (error) {
    errorMessage.value = errorMessageOf(error, '加载排班失败，请稍后重试。')
    ElMessage.error(errorMessage.value)
  } finally {
    loading.value = false
  }
}

async function saveRule() {
  try {
    validateRule()
    const isEditing = Boolean(editingRuleId.value)
    if (isEditing) {
      await updateScheduleRule(editingRuleId.value, ruleForm)
    } else {
      await createScheduleRule(ruleForm)
    }
    resetRuleForm()
    await loadAll()
    ElMessage.success(isEditing ? '排班规则已更新' : '排班规则已新增')
  } catch (error) {
    errorMessage.value = errorMessageOf(error, '保存排班规则失败，请稍后重试。')
    ElMessage.error(errorMessage.value)
  }
}

function editRule(row: Record<string, unknown>) {
  editingRuleId.value = String(row.id || '')
  ruleForm.weekday = Number(row.weekday || 1)
  ruleForm.startTime = String(row.startTime || '09:00').slice(0, 5)
  ruleForm.endTime = String(row.endTime || '18:00').slice(0, 5)
  ruleForm.unitMinutes = Number(row.unitMinutes || 30)
  ruleForm.status = Number(row.status ?? 1)
}

async function removeRule(row: Record<string, unknown>) {
  try {
    await ElMessageBox.confirm('删除后该规则不再生成可预约时段，确认继续吗？', '删除排班规则', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deleteScheduleRule(String(row.id))
    await loadAll()
    ElMessage.success('排班规则已删除')
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    errorMessage.value = errorMessageOf(error, '删除排班规则失败，请稍后重试。')
    ElMessage.error(errorMessage.value)
  }
}

async function saveException() {
  try {
    if (!exceptionForm.scheduleDate) {
      throw new Error('请选择特殊日期')
    }
    await createScheduleException({
      scheduleDate: exceptionForm.scheduleDate,
      exceptionType: exceptionForm.exceptionType,
      startTime: exceptionForm.startTime || undefined,
      endTime: exceptionForm.endTime || undefined,
      remark: exceptionForm.remark,
    })
    exceptionForm.scheduleDate = ''
    exceptionForm.exceptionType = 'CLOSED'
    exceptionForm.startTime = ''
    exceptionForm.endTime = ''
    exceptionForm.remark = ''
    await loadAll()
    ElMessage.success('特殊日期已新增')
  } catch (error) {
    errorMessage.value = errorMessageOf(error, '保存特殊排班失败，请稍后重试。')
    ElMessage.error(errorMessage.value)
  }
}

onMounted(loadAll)
</script>

<template>
  <section class="space-y-5">
    <article class="surface-card p-5">
      <h2 class="text-xl font-semibold text-[color:var(--ink)]">{{ editingRuleId ? '编辑排班规则' : '新增排班规则' }}</h2>
      <div class="mt-5 grid gap-4 md:grid-cols-5">
        <label>
          <span class="app-label">星期</span>
          <select v-model.number="ruleForm.weekday" class="app-select">
            <option v-for="(label, index) in weekdayLabels" :key="label" :value="index + 1">{{ label }}</option>
          </select>
        </label>
        <label>
          <span class="app-label">开始时间</span>
          <input v-model="ruleForm.startTime" class="app-input" type="time">
        </label>
        <label>
          <span class="app-label">结束时间</span>
          <input v-model="ruleForm.endTime" class="app-input" type="time">
        </label>
        <label>
          <span class="app-label">时间粒度</span>
          <input v-model.number="ruleForm.unitMinutes" class="app-input" type="number" min="5" max="240">
        </label>
        <div class="flex items-end gap-2">
          <button class="primary-button flex-1" type="button" @click="saveRule">{{ editingRuleId ? '保存' : '新增' }}</button>
          <button v-if="editingRuleId" class="secondary-button" type="button" @click="resetRuleForm">取消</button>
        </div>
      </div>
    </article>

    <DataTableShell
      title="固定排班规则"
      description="用于生成服务可预约时段。"
      :columns="ruleColumns"
      :rows="ruleRows as unknown as Array<Record<string, unknown>>"
    >
      <template #actions="{ row }">
        <div class="flex gap-3">
          <button class="text-sm font-semibold text-[color:var(--brand-deep)]" type="button" @click="editRule(row)">编辑</button>
          <button class="text-sm font-semibold text-[color:var(--danger)]" type="button" @click="removeRule(row)">删除</button>
        </div>
      </template>
    </DataTableShell>

    <article class="surface-card p-5">
      <h2 class="text-xl font-semibold text-[color:var(--ink)]">特殊日期例外</h2>
      <div class="mt-5 grid gap-4 md:grid-cols-5">
        <label>
          <span class="app-label">日期</span>
          <input v-model="exceptionForm.scheduleDate" class="app-input" type="date">
        </label>
        <label>
          <span class="app-label">类型</span>
          <select v-model="exceptionForm.exceptionType" class="app-select">
            <option value="CLOSED">休息</option>
            <option value="OPEN">临时营业</option>
            <option value="CUSTOM">自定义</option>
          </select>
        </label>
        <label>
          <span class="app-label">开始</span>
          <input v-model="exceptionForm.startTime" class="app-input" type="time">
        </label>
        <label>
          <span class="app-label">结束</span>
          <input v-model="exceptionForm.endTime" class="app-input" type="time">
        </label>
        <div class="flex items-end">
          <button class="primary-button w-full" type="button" @click="saveException">新增例外</button>
        </div>
        <label class="md:col-span-5">
          <span class="app-label">备注</span>
          <input v-model="exceptionForm.remark" class="app-input" maxlength="255" type="text">
        </label>
      </div>

      <div class="mt-5 grid gap-4 md:grid-cols-[1fr_1fr_auto]">
        <input v-model="exceptionFilter.startDate" class="app-input" type="date">
        <input v-model="exceptionFilter.endDate" class="app-input" type="date">
        <button class="secondary-button" type="button" @click="loadAll">查询例外</button>
      </div>
      <p v-if="errorMessage" class="mt-3 text-sm text-[color:var(--danger)]">{{ errorMessage }}</p>
    </article>

    <DataTableShell
      title="特殊日期列表"
      :description="loading ? '加载中...' : '特殊日期会覆盖固定排班。'"
      :columns="exceptionColumns"
      :rows="exceptionRows as unknown as Array<Record<string, unknown>>"
    />
  </section>
</template>
