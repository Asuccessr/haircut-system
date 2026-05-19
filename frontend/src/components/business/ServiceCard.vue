<script setup lang="ts">
import { Clock, House, Location, Star } from '@element-plus/icons-vue'
import { RouterLink } from 'vue-router'

import type { ServiceSummary } from '@/types/models'
import { formatCurrency, formatDuration } from '@/utils/format'

defineProps<{
  service: ServiceSummary
}>()

function serviceCoverClass(service: ServiceSummary) {
  return service.coverUrl
    ? 'bg-cover bg-center bg-no-repeat'
    : `bg-gradient-to-br ${service.coverGradient}`
}

function serviceCoverStyle(service: ServiceSummary) {
  if (!service.coverUrl) {
    return undefined
  }

  return {
    backgroundImage: `url("${service.coverUrl}")`,
  }
}
</script>

<template>
  <article class="surface-card overflow-hidden">
    <div
      class="aspect-[4/3] p-5"
      :class="serviceCoverClass(service)"
      :style="serviceCoverStyle(service)"
    >
      <div class="flex items-start justify-between gap-3">
        <span class="tag-chip bg-white/80">{{ service.highlight }}</span>
        <span v-if="service.supportsHomeService" class="tag-chip bg-white/80">支持上门</span>
      </div>
      <div class="mt-8 max-w-[220px] rounded-3xl bg-white/55 p-4 backdrop-blur">
        <p class="text-xs font-semibold uppercase tracking-[0.18em] text-[color:var(--brand-deep)]">
          {{ service.categoryName }}
        </p>
        <p class="mt-2 text-lg font-semibold text-[color:var(--ink)]">{{ service.name }}</p>
        <p class="mt-2 text-sm leading-6 text-[color:var(--copy)]">{{ service.shortDescription }}</p>
      </div>
    </div>
    <div class="space-y-4 p-5">
      <div class="flex flex-wrap gap-2">
        <span v-for="tag in service.tags" :key="tag" class="tag-chip">{{ tag }}</span>
      </div>

      <div class="flex items-center justify-between gap-3">
        <div>
          <p class="text-2xl font-semibold text-[color:var(--ink)]">{{ formatCurrency(service.price) }}</p>
          <p class="mt-1 flex items-center gap-2 text-sm text-[color:var(--copy)]">
            <el-icon><Clock /></el-icon>
            {{ formatDuration(service.durationMinutes) }}
          </p>
        </div>
        <div class="text-right text-sm text-[color:var(--copy)]">
          <p class="flex items-center justify-end gap-1 font-semibold text-[color:var(--ink)]">
            <el-icon><Star /></el-icon>
            {{ service.rating.toFixed(1) }}
          </p>
          <p>{{ service.reviewCount }} 条评价</p>
        </div>
      </div>

      <div class="rounded-2xl border border-[color:var(--line)] bg-[color:var(--surface-muted)] px-4 py-3 text-sm">
        <p class="flex items-center gap-2 font-semibold text-[color:var(--ink)]">
          <el-icon><House /></el-icon>
          {{ service.merchantName }}
        </p>
        <p class="mt-2 flex items-center gap-2 text-[color:var(--copy)]">
          <el-icon><Location /></el-icon>
          热度 {{ service.popularity }} / 100
        </p>
      </div>

      <RouterLink class="primary-button w-full" :to="`/services/${service.id}`">
        查看详情并预约
      </RouterLink>
    </div>
  </article>
</template>
