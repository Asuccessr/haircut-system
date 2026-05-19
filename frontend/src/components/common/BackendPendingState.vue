<script setup lang="ts">
defineProps<{
  title?: string
  description?: string
  featureKey?: string
}>()
</script>

<template>
  <article class="surface-card p-6">
    <p class="text-sm font-semibold uppercase tracking-[0.2em] text-[color:var(--brand-deep)]">Backend Pending</p>
    <h2 class="mt-3 text-2xl font-semibold text-[color:var(--ink)]">
      {{ title || '后端接口开发中' }}
    </h2>
    <p class="mt-3 text-sm leading-7 text-[color:var(--copy)]">
      {{ description || '当前页面结构可继续联调，数据接口正在后端开发中。接口完成后无需改页面结构，只需替换 API 实现。' }}
    </p>
    <p v-if="featureKey" class="mt-4 text-xs text-[color:var(--muted)]">Feature: {{ featureKey }}</p>
  </article>
</template>
