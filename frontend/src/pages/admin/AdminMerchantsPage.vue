<script setup lang="ts">
import { onMounted } from 'vue'

import DataTableShell from '@/components/common/DataTableShell.vue'
import { useDashboardStore } from '@/stores/dashboard'

const dashboardStore = useDashboardStore()

const columns = [
  { key: 'name', label: '商家名称' },
  { key: 'district', label: '区域' },
  { key: 'services', label: '服务数' },
  { key: 'rating', label: '评分' },
  { key: 'status', label: '状态' },
]

onMounted(async () => {
  if (dashboardStore.adminMerchants.length === 0) {
    await dashboardStore.loadAdminWorkspace()
  }
})
</script>

<template>
  <DataTableShell
    title="商家管理"
    description="聚合审核状态、服务数量和用户评分，帮助平台快速筛出需要关注的商家。"
    :columns="columns"
    :rows="dashboardStore.adminMerchants as unknown as Array<Record<string, unknown>>"
  >
    <template #actions="{ row }">
      <button class="text-sm font-semibold text-[color:var(--brand-deep)]" type="button">
        {{ row.status === '待审核' ? '通过审核' : '查看详情' }}
      </button>
    </template>
  </DataTableShell>
</template>
