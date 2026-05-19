<script setup lang="ts">
import { onMounted } from 'vue'

import DataTableShell from '@/components/common/DataTableShell.vue'
import { useDashboardStore } from '@/stores/dashboard'

const dashboardStore = useDashboardStore()

const columns = [
  { key: 'nickname', label: '用户昵称' },
  { key: 'city', label: '城市' },
  { key: 'orders', label: '订单数' },
  { key: 'status', label: '状态' },
]

onMounted(async () => {
  if (dashboardStore.adminUsers.length === 0) {
    await dashboardStore.loadAdminWorkspace()
  }
})
</script>

<template>
  <DataTableShell
    title="用户管理"
    description="先聚焦基础状态、城市与订单数据，后续再扩展更细粒度的运营标签。"
    :columns="columns"
    :rows="dashboardStore.adminUsers as unknown as Array<Record<string, unknown>>"
  />
</template>
