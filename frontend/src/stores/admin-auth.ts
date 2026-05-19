import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

import { ADMIN_AUTH_STORAGE_KEY } from '@/constants/auth'
import { adminLogin, adminRegister } from '@/api'
import type { AdminAuthSession, AdminLoginRequest, AdminRegisterRequest } from '@/types/admin-auth'

export const useAdminAuthStore = defineStore('admin-auth', () => {
  const session = ref<AdminAuthSession | null>(null)
  const pendingRedirect = ref('')
  const registerSubmitting = ref(false)
  const loginSubmitting = ref(false)
  const lastRegisteredAccount = ref('')

  const isAuthenticated = computed(() => Boolean(session.value?.token))

  function persistSession(next: AdminAuthSession | null) {
    if (typeof window === 'undefined') {
      return
    }

    if (!next) {
      window.localStorage.removeItem(ADMIN_AUTH_STORAGE_KEY)
      return
    }

    window.localStorage.setItem(ADMIN_AUTH_STORAGE_KEY, JSON.stringify(next))
  }

  function hydrateSession() {
    if (typeof window === 'undefined') {
      return
    }

    const raw = window.localStorage.getItem(ADMIN_AUTH_STORAGE_KEY)
    if (!raw) {
      return
    }

    try {
      session.value = JSON.parse(raw) as AdminAuthSession
    } catch {
      window.localStorage.removeItem(ADMIN_AUTH_STORAGE_KEY)
      session.value = null
    }
  }

  function captureRedirect(target: string) {
    pendingRedirect.value = target
  }

  function consumeRedirect(fallback = '/admin') {
    const next = pendingRedirect.value || fallback
    pendingRedirect.value = ''
    return next
  }

  async function submitRegister(payload: AdminRegisterRequest) {
    registerSubmitting.value = true
    try {
      await adminRegister(payload)
      lastRegisteredAccount.value = payload.phone || payload.email || payload.username || ''
    } finally {
      registerSubmitting.value = false
    }
  }

  async function submitLogin(payload: AdminLoginRequest) {
    loginSubmitting.value = true
    try {
      const result = await adminLogin(payload)
      const nickname = payload.username || payload.phone || payload.email || '管理员'
      session.value = {
        token: result.token,
        userId: result.userId,
        nickname,
      }
      persistSession(session.value)
      return result
    } finally {
      loginSubmitting.value = false
    }
  }

  function logout() {
    session.value = null
    pendingRedirect.value = ''
    persistSession(null)
  }

  return {
    session,
    pendingRedirect,
    registerSubmitting,
    loginSubmitting,
    lastRegisteredAccount,
    isAuthenticated,
    hydrateSession,
    captureRedirect,
    consumeRedirect,
    submitRegister,
    submitLogin,
    logout,
  }
})
