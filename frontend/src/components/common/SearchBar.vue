<script setup lang="ts">
import type { ServiceCategory } from '@/types/models'

withDefaults(
  defineProps<{
    keyword: string
    category: string
    date?: string
    homeService: boolean
    categories: ServiceCategory[]
    submitLabel?: string
    compact?: boolean
    showDate?: boolean
  }>(),
  {
    submitLabel: '立即预约',
    compact: false,
    showDate: true,
    date: '',
  },
)

const emit = defineEmits<{
  'update:keyword': [value: string]
  'update:category': [value: string]
  'update:date': [value: string]
  'update:homeService': [value: boolean]
  submit: []
}>()
</script>

<template>
  <form
    class="surface-card grid gap-4 p-4 sm:p-5"
    :class="compact ? 'lg:grid-cols-[1.2fr_0.8fr_0.8fr_auto]' : 'lg:grid-cols-[1.4fr_0.9fr_0.8fr_0.75fr_auto]'"
    @submit.prevent="emit('submit')"
  >
    <label>
      <span class="app-label">服务关键词</span>
      <input
        :value="keyword"
        class="app-input"
        type="text"
        placeholder="例如：层次剪、显白染发、上门快剪"
        @input="emit('update:keyword', ($event.target as HTMLInputElement).value)"
      >
    </label>

    <label>
      <span class="app-label">分类</span>
      <select
        :value="category"
        class="app-select"
        @change="emit('update:category', ($event.target as HTMLSelectElement).value)"
      >
        <option value="">全部分类</option>
        <option v-for="item in categories" :key="item.id" :value="item.id">
          {{ item.name }}
        </option>
      </select>
    </label>

    <label v-if="showDate">
      <span class="app-label">预约日期</span>
      <input
        :value="date"
        class="app-input"
        type="date"
        @input="emit('update:date', ($event.target as HTMLInputElement).value)"
      >
    </label>

    <label class="flex items-end">
      <span class="flex w-full items-center justify-between rounded-2xl border border-[color:var(--line)] bg-white px-4 py-3">
        <span>
          <span class="block text-sm font-semibold text-[color:var(--ink)]">支持上门</span>
          <span class="mt-1 block text-xs text-[color:var(--copy)]">为节奏紧凑场景预留</span>
        </span>
        <input
          :checked="homeService"
          aria-label="仅看支持上门"
          class="h-5 w-5 accent-[color:var(--brand)]"
          type="checkbox"
          @change="emit('update:homeService', ($event.target as HTMLInputElement).checked)"
        >
      </span>
    </label>

    <button class="primary-button h-[52px] self-end" type="submit">
      {{ submitLabel }}
    </button>
  </form>
</template>
