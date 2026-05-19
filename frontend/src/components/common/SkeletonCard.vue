<script setup lang="ts">
withDefaults(
  defineProps<{
    count?: number
  }>(),
  {
    count: 3,
  },
)
</script>

<template>
  <div class="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
    <div
      v-for="index in count"
      :key="index"
      class="animate-pulse rounded-[28px] border border-[color:var(--line)] bg-white/80 p-5"
    >
      <div class="mb-4 aspect-[4/3] rounded-3xl bg-[color:var(--surface-muted)]" />
      <div class="h-4 w-2/3 rounded-full bg-[color:var(--surface-muted)]" />
      <div class="mt-3 h-3 w-full rounded-full bg-[color:var(--surface-muted)]" />
      <div class="mt-2 h-3 w-5/6 rounded-full bg-[color:var(--surface-muted)]" />
      <div class="mt-5 h-11 rounded-full bg-[color:var(--surface-muted)]" />
    </div>
  </div>
</template>
