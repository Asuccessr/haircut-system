<script setup lang="ts">
import { computed } from 'vue'
import { ElMessageBox } from 'element-plus'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'

import BackendPendingState from '@/components/common/BackendPendingState.vue'
import { useAdminAuthStore } from '@/stores/admin-auth'
import { useDashboardStore } from '@/stores/dashboard'

const route = useRoute()
const router = useRouter()
const dashboardStore = useDashboardStore()
const adminAuthStore = useAdminAuthStore()

const menu = [
  { label: '平台概览', to: '/admin' },
  { label: '平台优惠券', to: '/admin/coupons' },
  { label: '用户管理', to: '/admin/users' },
  { label: '商家管理', to: '/admin/merchants' },
  { label: '服务审核', to: '/admin/services' },
  { label: '预约管理', to: '/admin/appointments' },
  { label: '交易订单', to: '/admin/orders' },
  { label: '评价治理', to: '/admin/reviews' },
  { label: '平台配置', to: '/admin/settings' },
]

const showPendingState = computed(() =>
  dashboardStore.pendingReason
  && route.name !== 'admin-services'
  && route.name !== 'admin-reviews'
  && route.name !== 'admin-coupons',
)

async function logoutAdmin() {
  try {
    await ElMessageBox.confirm('确定要退出管理端账号吗？', '退出登录', {
      confirmButtonText: '退出登录',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }

  adminAuthStore.logout()
  router.push('/admin/login')
}
</script>

<template>
  <div class="page-shell section-block">
    <div class="grid gap-6 lg:grid-cols-[260px_minmax(0,1fr)]">
      <aside class="surface-card h-fit p-5">
        <p class="text-sm font-semibold tracking-[0.2em] text-[color:var(--brand-deep)]">ADMIN</p>
        <h2 class="mt-3 text-2xl font-semibold text-[color:var(--ink)]">平台管理端</h2>
        <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">
          审核商家服务，管理平台运行数据。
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
            <p class="text-sm text-[color:var(--copy)]">平台运行中</p>
            <h1 class="mt-1 text-2xl font-semibold text-[color:var(--ink)]">服务审核与运营管理</h1>
          </div>
          <div class="flex flex-wrap gap-2">
            <RouterLink class="secondary-button" to="/">返回用户端首页</RouterLink>
            <button class="primary-button" type="button" @click="logoutAdmin">退出登录</button>
          </div>
        </header>

        <BackendPendingState
          v-if="showPendingState"
          :description="dashboardStore.pendingReason || undefined"
          feature-key="admin.workspace"
        />
        <RouterView />
      </div>
    </div>
  </div>
</template>
