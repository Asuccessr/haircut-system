<script setup lang="ts">
import type { DashboardStat } from '@/types/models'

defineProps<{
  stat: DashboardStat
}>()
</script>

<template>
  <article class="surface-card p-5">
    <p class="text-sm text-[color:var(--copy)]">{{ stat.label }}</p>
    <div class="mt-3 flex items-end justify-between gap-3">
      <p class="metric-value">{{ stat.value }}</p>
      <span v-if="stat.delta" class="rounded-full bg-[color:var(--surface-muted)] px-3 py-1 text-xs font-semibold text-[color:var(--brand-deep)]">
        {{ stat.delta }}
      </span>
    </div>
    <p class="mt-3 text-sm text-[color:var(--copy)]">{{ stat.hint }}</p>
  </article>
</template>
