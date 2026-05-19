import type { Pinia } from 'pinia'
import type { RouteLocationRaw, Router } from 'vue-router'

import { useAuthStore } from '@/stores/auth'
import { useAdminAuthStore } from '@/stores/admin-auth'

export function buildAuthRedirectLocation(fullPath: string): RouteLocationRaw {
  return {
    path: '/login',
    query: {
      redirect: fullPath,
    },
  }
}

export function buildAdminAuthRedirectLocation(fullPath: string): RouteLocationRaw {
  return {
    path: '/admin/login',
    query: {
      redirect: fullPath,
    },
  }
}

export function resolveAuthGuard(
  to: Pick<Parameters<Router['beforeEach']>[0] extends (to: infer T, ...args: never[]) => unknown ? T : never, 'fullPath' | 'meta'> & {
    meta: {
      requiresAuth?: boolean
      requiresAdminAuth?: boolean
    }
  },
  isAuthenticated: boolean,
  isAdminAuthenticated: boolean,
) {
  if (to.meta.requiresAdminAuth && !isAdminAuthenticated) {
    return buildAdminAuthRedirectLocation(to.fullPath)
  }

  if (to.meta.requiresAuth && !isAuthenticated) {
    return buildAuthRedirectLocation(to.fullPath)
  }

  return true
}

export function installAuthGuard(router: Router, pinia: Pinia) {
  const guardedRouter = router as Router & { __authGuardInstalled?: boolean }

  if (guardedRouter.__authGuardInstalled) {
    return
  }

  guardedRouter.__authGuardInstalled = true

  router.beforeEach((to) => {
    const authStore = useAuthStore(pinia)
    const adminAuthStore = useAdminAuthStore(pinia)
    const result = resolveAuthGuard(to, authStore.isAuthenticated, adminAuthStore.isAuthenticated)

    if (result !== true) {
      if ((result as { path?: string }).path === '/admin/login') {
        adminAuthStore.captureRedirect(to.fullPath)
      } else {
        authStore.captureRedirect(to.fullPath)
      }
    }

    return result
  })
}
