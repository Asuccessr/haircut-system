<script setup lang="ts">
import { computed, useSlots } from 'vue'

export interface DataTableColumn {
  key: string
  label: string
  width?: string | number
  formatter?: (row: Record<string, unknown>) => string | number
}

const props = withDefaults(
  defineProps<{
    title: string
    description?: string
    columns: DataTableColumn[]
    rows: Array<Record<string, unknown>>
    rowKey?: string
  }>(),
  {
    description: '',
    rowKey: 'id',
  },
)

const slots = useSlots()
const hasActions = computed(() => Boolean(slots.actions))
</script>

<template>
  <section class="surface-card p-5">
    <div class="mb-4 flex items-start justify-between gap-4">
      <div>
        <h3 class="text-lg font-semibold text-[color:var(--ink)]">{{ title }}</h3>
        <p v-if="description" class="mt-1 text-sm text-[color:var(--copy)]">{{ description }}</p>
      </div>
      <slot name="toolbar" />
    </div>

    <el-table :data="rows" :row-key="rowKey" class="w-full">
      <el-table-column
        v-for="column in columns"
        :key="column.key"
        :label="column.label"
        :prop="column.key"
        :width="column.width"
      >
        <template #default="{ row }">
          {{ column.formatter ? column.formatter(row) : row[column.key] }}
        </template>
      </el-table-column>
      <el-table-column v-if="hasActions" label="操作" width="160">
        <template #default="{ row }">
          <slot name="actions" :row="row" />
        </template>
      </el-table-column>
    </el-table>
  </section>
</template>
