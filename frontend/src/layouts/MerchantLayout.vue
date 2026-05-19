<script setup lang="ts">
import { RouterLink, RouterView, useRoute } from 'vue-router'

import BackendPendingState from '@/components/common/BackendPendingState.vue'
import { useDashboardStore } from '@/stores/dashboard'

const route = useRoute()
const dashboardStore = useDashboardStore()

const menu = [
  { label: '工作台', to: '/merchant' },
  { label: '服务管理', to: '/merchant/services' },
  { label: '优惠券', to: '/merchant/coupons' },
  { label: '预约管理', to: '/merchant/appointments' },
  { label: '交易订单', to: '/merchant/orders' },
  { label: '评价管理', to: '/merchant/reviews' },
  { label: '排班管理', to: '/merchant/schedules' },
  { label: '消息中心', to: '/merchant/messages' },
  { label: '店铺资料', to: '/merchant/profile' },
]
</script>

<template>
  <div class="page-shell section-block">
    <div class="grid gap-6 lg:grid-cols-[260px_minmax(0,1fr)]">
      <aside class="surface-card h-fit p-5">
        <p class="text-sm font-semibold tracking-[0.2em] text-[color:var(--brand-deep)]">MERCHANT</p>
        <h2 class="mt-3 text-2xl font-semibold text-[color:var(--ink)]">商家工作台</h2>
        <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">
          统一管理服务、优惠券、订单和咨询消息。
        </p>

        <nav class="mt-6 space-y-2">
          <RouterLink
            v-for="item in menu"
            :key="item.to"
            :to="item.to"
            class="block rounded-2xl px-4 py-3 text-sm font-medium transition"
            :class="route.path === item.to ? 'bg-[rgba(183,121,62,0.12)] text-[color:var(--brand-deep)]' : 'text-[color:var(--copy)] hover:bg-[color:var(--surface-muted)] hover:text-[color:var(--ink)]'"
          >
            {{ item.label }}
          </RouterLink>
        </nav>
      </aside>

      <div class="space-y-6">
        <header class="surface-card flex flex-col gap-3 p-5 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <p class="text-sm text-[color:var(--copy)]">今日目标</p>
            <h1 class="mt-1 text-2xl font-semibold text-[color:var(--ink)]">让服务发布、排期确认和消息回复更顺手</h1>
          </div>
          <RouterLink class="secondary-button" to="/">
            返回用户端首页
          </RouterLink>
        </header>

        <BackendPendingState
          v-if="dashboardStore.pendingReason"
          :description="dashboardStore.pendingReason"
          feature-key="merchant.workspace"
        />
        <RouterView />
      </div>
    </div>
  </div>
</template>
