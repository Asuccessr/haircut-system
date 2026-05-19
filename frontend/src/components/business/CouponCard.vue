<script setup lang="ts">
import type { CouponSummary } from '@/types/models'
import { formatCurrency } from '@/utils/format'

defineProps<{
  coupon: CouponSummary
}>()
</script>

<template>
  <article class="surface-card min-w-[280px] p-5">
    <div class="flex items-start justify-between gap-3">
      <div>
        <p class="text-sm font-semibold text-[color:var(--brand-deep)]">{{ coupon.badge }}</p>
        <h3 class="mt-2 text-xl font-semibold text-[color:var(--ink)]">{{ coupon.title }}</h3>
      </div>
      <p class="text-3xl font-semibold text-[color:var(--brand-deep)]">-{{ formatCurrency(coupon.amount) }}</p>
    </div>
    <p class="mt-4 text-sm leading-7 text-[color:var(--copy)]">{{ coupon.description }}</p>
    <div class="mt-5 flex items-center justify-between rounded-2xl border border-dashed border-[color:var(--line)] px-4 py-3 text-sm">
      <span>满 {{ formatCurrency(coupon.minimumSpend) }} 可用</span>
      <span class="text-[color:var(--copy)]">{{ coupon.expiresAt }} 前</span>
    </div>
  </article>
</template>
