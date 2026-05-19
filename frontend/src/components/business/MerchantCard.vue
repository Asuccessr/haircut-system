<script setup lang="ts">
import { House, Location, Star } from '@element-plus/icons-vue'

import type { MerchantSummary } from '@/types/models'

defineProps<{
  merchant: MerchantSummary
}>()
</script>

<template>
  <article class="surface-card overflow-hidden">
    <div class="bg-gradient-to-br px-5 py-6 text-white" :class="merchant.heroGradient">
      <div class="flex items-start justify-between gap-4">
        <div>
          <p class="text-xs font-semibold uppercase tracking-[0.18em] text-white/70">{{ merchant.district }}</p>
          <h3 class="mt-3 text-2xl font-semibold">{{ merchant.name }}</h3>
        </div>
        <span class="rounded-full bg-white/15 px-4 py-2 text-xs font-semibold">
          {{ merchant.distanceLabel }}
        </span>
      </div>
      <p class="mt-5 max-w-md text-sm leading-7 text-white/80">{{ merchant.shortBio }}</p>
    </div>

    <div class="space-y-4 p-5">
      <div class="flex items-center justify-between">
        <div class="flex items-center gap-2 text-sm font-semibold text-[color:var(--ink)]">
          <el-icon><Star /></el-icon>
          {{ merchant.rating.toFixed(1) }} / 5
        </div>
        <p class="text-sm text-[color:var(--copy)]">{{ merchant.reviewCount }} 条评价</p>
      </div>

      <div class="space-y-2 text-sm text-[color:var(--copy)]">
        <p class="flex items-center gap-2"><el-icon><Location /></el-icon>{{ merchant.address }}</p>
        <p class="flex items-center gap-2"><el-icon><House /></el-icon>{{ merchant.openHours }}</p>
      </div>

      <div class="flex flex-wrap gap-2">
        <span v-for="specialty in merchant.specialties" :key="specialty" class="tag-chip">
          {{ specialty }}
        </span>
      </div>
    </div>
  </article>
</template>
