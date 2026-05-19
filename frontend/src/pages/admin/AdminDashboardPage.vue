<script setup lang="ts">
import { onMounted } from 'vue'

import DashboardStatCard from '@/components/common/DashboardStatCard.vue'
import { useDashboardStore } from '@/stores/dashboard'

const dashboardStore = useDashboardStore()

onMounted(async () => {
  if (!dashboardStore.adminOverview) {
    await dashboardStore.loadAdminWorkspace()
  }
})
</script>

<template>
  <section class="space-y-6">
    <div class="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
      <DashboardStatCard
        v-for="stat in dashboardStore.adminOverview?.stats ?? []"
        :key="stat.label"
        :stat="stat"
      />
    </div>

    <article class="surface-card p-6">
      <h2 class="text-xl font-semibold text-[color:var(--ink)]">运营提醒</h2>
      <div class="mt-5 grid gap-4 lg:grid-cols-2">
        <article
          v-for="alert in dashboardStore.adminOverview?.alerts ?? []"
          :key="alert.id"
          class="rounded-[24px] border border-[color:var(--line)] bg-[color:var(--surface-muted)] p-5"
        >
          <div class="flex items-center justify-between">
            <p class="font-semibold text-[color:var(--ink)]">{{ alert.title }}</p>
            <span class="tag-chip">{{ alert.level }} 优先级</span>
          </div>
          <p class="mt-3 text-sm leading-7 text-[color:var(--copy)]">{{ alert.description }}</p>
        </article>
      </div>
    </article>
  </section>
</template>
