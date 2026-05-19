<script setup lang="ts">
defineProps<{
  title: string
  description: string
  actionLabel?: string
}>()

const emit = defineEmits<{
  action: []
}>()
</script>

<template>
  <div class="panel-card flex flex-col items-center justify-center px-6 py-10 text-center">
    <div class="mb-4 flex h-14 w-14 items-center justify-center rounded-full bg-[color:var(--surface-muted)] text-[color:var(--brand-deep)]">
      0
    </div>
    <h3 class="text-lg font-semibold text-[color:var(--ink)]">{{ title }}</h3>
    <p class="mt-2 max-w-md text-sm leading-7 text-[color:var(--copy)]">{{ description }}</p>
    <button v-if="actionLabel" class="secondary-button mt-5" type="button" @click="emit('action')">
      {{ actionLabel }}
    </button>
  </div>
</template>
