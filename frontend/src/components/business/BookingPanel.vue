<script setup lang="ts">
import type {
  AvailableSlot,
  BookingDraft,
  ServiceDetail,
} from '@/types/models'
import { formatCurrency, formatDuration } from '@/utils/format'

defineProps<{
  service: ServiceDetail
  draft: BookingDraft
  availableSlots: AvailableSlot[]
}>()

const emit = defineEmits<{
  'update:date': [value: string]
  'update:time': [value: string]
  'update:deliveryMode': [value: 'in_store' | 'home']
  'update:address': [value: string]
  'update:note': [value: string]
  submit: []
}>()
</script>

<template>
  <aside class="surface-card sticky top-28 space-y-5 p-5">
    <div>
      <p class="text-xs font-semibold uppercase tracking-[0.18em] text-[color:var(--brand-deep)]">
        预约面板
      </p>
      <h3 class="mt-2 text-2xl font-semibold text-[color:var(--ink)]">{{ formatCurrency(service.price) }}</h3>
      <p class="mt-1 text-sm text-[color:var(--copy)]">{{ formatDuration(service.durationMinutes) }}</p>
    </div>

    <label>
      <span class="app-label">预约日期</span>
      <input
        :value="draft.date"
        class="app-input"
        type="date"
        @input="emit('update:date', ($event.target as HTMLInputElement).value)"
      >
    </label>

    <div>
      <span class="app-label">预约时段</span>
      <div class="grid grid-cols-2 gap-2">
        <button
          v-for="slot in availableSlots"
          :key="slot.label"
          type="button"
          class="rounded-2xl border px-3 py-3 text-sm font-medium transition"
          :class="
            slot.label === draft.time
              ? 'border-[color:var(--brand)] bg-[rgba(183,121,62,0.12)] text-[color:var(--brand-deep)]'
              : slot.available
                ? 'border-[color:var(--line)] bg-white text-[color:var(--ink)]'
                : 'cursor-not-allowed border-[color:var(--line)] bg-[color:var(--surface-muted)] text-[color:var(--muted)]'
          "
          :disabled="!slot.available"
          @click="emit('update:time', slot.label)"
        >
          {{ slot.label }}
        </button>
      </div>
      <p
        v-if="!availableSlots.length"
        class="mt-3 rounded-2xl bg-amber-50 px-4 py-3 text-sm leading-6 text-[color:var(--warning)]"
      >
        当前日期暂无可预约时段，请更换日期；商家可在「排班管理」配置营业时间。
      </p>
    </div>

    <div>
      <span class="app-label">服务方式</span>
      <div class="grid grid-cols-2 gap-2">
        <button
          type="button"
          class="rounded-2xl border px-4 py-3 text-sm font-semibold"
          :class="draft.deliveryMode === 'in_store' ? 'border-[color:var(--brand)] bg-[rgba(183,121,62,0.12)] text-[color:var(--brand-deep)]' : 'border-[color:var(--line)] bg-white text-[color:var(--ink)]'"
          @click="emit('update:deliveryMode', 'in_store')"
        >
          到店
        </button>
        <button
          type="button"
          class="rounded-2xl border px-4 py-3 text-sm font-semibold"
          :disabled="!service.supportsHomeService"
          :class="draft.deliveryMode === 'home' ? 'border-[color:var(--brand)] bg-[rgba(183,121,62,0.12)] text-[color:var(--brand-deep)]' : 'border-[color:var(--line)] bg-white text-[color:var(--ink)]'"
          @click="emit('update:deliveryMode', 'home')"
        >
          上门
        </button>
      </div>
    </div>

    <label v-if="draft.deliveryMode === 'home'">
      <span class="app-label">上门地址</span>
      <input
        :value="draft.address"
        class="app-input"
        type="text"
        placeholder="请输入详细地址"
        @input="emit('update:address', ($event.target as HTMLInputElement).value)"
      >
    </label>

    <label>
      <span class="app-label">备注</span>
      <textarea
        :value="draft.note"
        class="app-textarea"
        placeholder="例如：偏爱更自然的层次，刘海不要太厚。"
        @input="emit('update:note', ($event.target as HTMLTextAreaElement).value)"
      />
    </label>

    <button class="primary-button w-full" type="button" @click="emit('submit')">
      去结算
    </button>
  </aside>
</template>
