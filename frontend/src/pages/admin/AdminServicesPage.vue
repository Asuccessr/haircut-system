<script setup lang="ts">
import { onMounted } from 'vue'

import DataTableShell from '@/components/common/DataTableShell.vue'
import { useDashboardStore } from '@/stores/dashboard'

const dashboardStore = useDashboardStore()

const columns = [
  { key: 'name', label: '服务名称' },
  { key: 'merchantName', label: '商家' },
  { key: 'categoryName', label: '分类' },
  { key: 'price', label: '价格', formatter: (row: Record<string, unknown>) => `¥${row.price}` },
  { key: 'status', label: '状态' },
]

onMounted(async () => {
  if (dashboardStore.adminServices.length === 0) {
    await dashboardStore.loadAdminWorkspace()
  }
})
</script>

<template>
  <DataTableShell
    title="服务管理"
    description="重点展示价格、分类与上架状态，方便平台审核与运营位筛选。"
    :columns="columns"
    :rows="dashboardStore.adminServices as unknown as Array<Record<string, unknown>>"
  />
</template>
