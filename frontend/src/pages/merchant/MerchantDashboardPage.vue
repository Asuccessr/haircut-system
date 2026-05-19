<script setup lang="ts">
import { onMounted } from 'vue'

import DashboardStatCard from '@/components/common/DashboardStatCard.vue'
import DataTableShell from '@/components/common/DataTableShell.vue'
import { useDashboardStore } from '@/stores/dashboard'

const dashboardStore = useDashboardStore()

onMounted(async () => {
  if (!dashboardStore.merchantOverview) {
    await dashboardStore.loadMerchantWorkspace()
  }
})

const orderColumns = [
  { key: 'serviceName', label: '服务名称' },
  { key: 'merchantName', label: '商家' },
  { key: 'date', label: '日期' },
  { key: 'status', label: '状态' },
]
</script>

<template>
  <section class="space-y-6">
    <div class="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
      <DashboardStatCard
        v-for="stat in dashboardStore.merchantOverview?.stats ?? []"
        :key="stat.label"
        :stat="stat"
      />
    </div>

    <div class="grid gap-6 xl:grid-cols-[1.05fr_0.95fr]">
      <DataTableShell
        title="待处理预约"
        description="优先处理改期、待确认和晚间高峰时段订单。"
        :columns="orderColumns"
        :rows="dashboardStore.merchantOverview?.pendingOrders ?? []"
      />

      <section class="surface-card p-5">
        <h3 class="text-lg font-semibold text-[color:var(--ink)]">快捷操作</h3>
        <div class="mt-5 grid gap-3 sm:grid-cols-2">
          <button
            v-for="item in dashboardStore.merchantOverview?.quickActions ?? []"
            :key="item"
            type="button"
            class="rounded-[24px] border border-[color:var(--line)] bg-[color:var(--surface-muted)] px-4 py-4 text-left text-sm font-semibold text-[color:var(--ink)]"
          >
            {{ item }}
          </button>
        </div>

        <h3 class="mt-8 text-lg font-semibold text-[color:var(--ink)]">消息摘要</h3>
        <div class="mt-4 space-y-3">
          <article
            v-for="session in dashboardStore.merchantOverview?.sessions ?? []"
            :key="session.id"
            class="rounded-[24px] border border-[color:var(--line)] bg-white/80 p-4"
          >
            <div class="flex items-center justify-between">
              <p class="font-semibold text-[color:var(--ink)]">{{ session.merchantName }}</p>
              <span class="tag-chip">{{ session.updatedAt }}</span>
            </div>
            <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">{{ session.lastMessage }}</p>
          </article>
        </div>
      </section>
    </div>
  </section>
</template>
