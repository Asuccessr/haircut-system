<script setup lang="ts">
import { Menu } from '@element-plus/icons-vue'
import { storeToRefs } from 'pinia'
import { computed } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'

import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'
import { buildLoginRoute } from '@/utils/auth'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()
const authStore = useAuthStore()
const { mobileNavOpen, roleEntries } = storeToRefs(appStore)
const { isAuthenticated, session } = storeToRefs(authStore)

const publicLinks = [
  { label: '首页', to: '/' },
  { label: '服务', to: '/services' },
  { label: 'AI 助手', to: '/ai-style' },
  { label: '个人中心', to: '/profile', requiresAuth: true },
  { label: '商家入驻', to: '/merchant-join', requiresAuth: true },
]

const redirectSource = computed(() =>
  route.path === '/login' || route.path === '/register' ? '' : route.fullPath,
)

const loginTarget = computed(() =>
  redirectSource.value
    ? buildLoginRoute(router, redirectSource.value)
    : { path: '/login' },
)

const registerTarget = computed(() => ({
  path: '/register',
  query: {
    redirect: redirectSource.value || undefined,
  },
}))

function resolveTarget(item: { to: string; requiresAuth?: boolean }) {
  if (item.requiresAuth && !isAuthenticated.value) {
    return buildLoginRoute(router, item.to)
  }

  return item.to
}

function isLinkActive(item: { to: string }) {
  return router.resolve(item.to).path === route.path
}

function closeMobileNav() {
  appStore.toggleMobileNav(false)
}

function logout() {
  authStore.logout()
  closeMobileNav()
  router.push('/')
}
</script>

<template>
  <header class="sticky top-0 z-40 border-b border-[color:var(--line)] bg-white/85 backdrop-blur">
    <div class="page-shell flex items-center justify-between gap-4 py-4">
      <RouterLink class="flex items-center gap-3" to="/">
        <div class="flex h-11 w-11 items-center justify-center rounded-2xl bg-[linear-gradient(135deg,var(--brand)_0%,var(--brand-deep)_100%)] text-sm font-bold text-white">
          HV
        </div>
        <div>
          <p class="text-sm font-semibold tracking-[0.22em] text-[color:var(--brand-deep)]">HAIRCUTVIEW</p>
          <p class="text-xs text-[color:var(--copy)]">轻奢风预约平台</p>
        </div>
      </RouterLink>

      <nav class="hidden items-center gap-6 lg:flex">
        <RouterLink
          v-for="item in publicLinks"
          :key="item.to"
          :to="resolveTarget(item)"
          class="text-sm font-medium transition hover:text-[color:var(--brand)]"
          :class="isLinkActive(item) ? 'text-[color:var(--brand-deep)]' : 'text-[color:var(--copy)]'"
        >
          {{ item.label }}
        </RouterLink>
      </nav>

      <div class="hidden items-center gap-3 lg:flex">
        <template v-if="isAuthenticated">
          <RouterLink class="secondary-button" to="/profile">
            {{ session?.nickname || '个人中心' }}
          </RouterLink>
          <button type="button" class="primary-button" @click="logout">退出登录</button>
        </template>
        <template v-else>
          <RouterLink class="secondary-button" :to="loginTarget">登录</RouterLink>
          <RouterLink class="primary-button" :to="registerTarget">注册</RouterLink>
        </template>
      </div>

      <button
        type="button"
        class="flex h-11 w-11 items-center justify-center rounded-2xl border border-[color:var(--line)] bg-white lg:hidden"
        aria-label="打开导航"
        @click="appStore.toggleMobileNav()"
      >
        <el-icon><Menu /></el-icon>
      </button>
    </div>

    <div v-if="mobileNavOpen" class="border-t border-[color:var(--line)] bg-white lg:hidden">
      <div class="page-shell space-y-4 py-4">
        <RouterLink
          v-for="item in publicLinks"
          :key="item.to"
          :to="resolveTarget(item)"
          class="block rounded-2xl px-4 py-3 text-sm font-medium text-[color:var(--ink)] hover:bg-[color:var(--surface-muted)]"
          @click="closeMobileNav"
        >
          {{ item.label }}
        </RouterLink>
        <div class="grid gap-2">
          <template v-if="isAuthenticated">
            <RouterLink
              class="rounded-2xl border border-[color:var(--line)] px-4 py-3 text-sm font-medium text-[color:var(--copy)]"
              to="/profile"
              @click="closeMobileNav"
            >
              进入个人中心
            </RouterLink>
            <button
              type="button"
              class="rounded-2xl bg-[color:var(--brand-deep)] px-4 py-3 text-sm font-medium text-white"
              @click="logout"
            >
              退出登录
            </button>
          </template>
          <template v-else>
            <RouterLink
              class="rounded-2xl border border-[color:var(--line)] px-4 py-3 text-sm font-medium text-[color:var(--copy)]"
              :to="loginTarget"
              @click="closeMobileNav"
            >
              登录
            </RouterLink>
            <RouterLink
              class="rounded-2xl bg-[color:var(--brand-deep)] px-4 py-3 text-center text-sm font-medium text-white"
              :to="registerTarget"
              @click="closeMobileNav"
            >
              注册
            </RouterLink>
          </template>
        </div>
        <div class="grid gap-2">
          <RouterLink
            v-for="entry in roleEntries"
            :key="entry.to"
            :to="entry.to"
            class="rounded-2xl border border-[color:var(--line)] px-4 py-3 text-sm font-medium text-[color:var(--copy)]"
            @click="closeMobileNav"
          >
            进入{{ entry.label }}
          </RouterLink>
        </div>
      </div>
    </div>
  </header>
</template>
