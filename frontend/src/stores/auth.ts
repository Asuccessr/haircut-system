import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

import { AUTH_STORAGE_KEY } from '@/constants/auth'
import { loginUser, registerUser } from '@/api'
import type {
  AuthSession,
  LoginRequest,
  RegisterRequest,
} from '@/types/auth'

export const useAuthStore = defineStore('auth', () => {
  const session = ref<AuthSession | null>(null)
  const pendingRedirect = ref('')
  const registerSubmitting = ref(false)
  const loginSubmitting = ref(false)
  const lastRegisteredAccount = ref('')

  const isAuthenticated = computed(() => Boolean(session.value?.token))

  function persistSession(next: AuthSession | null) {
    if (typeof window === 'undefined') {
      return
    }

    if (!next) {
      window.localStorage.removeItem(AUTH_STORAGE_KEY)
      return
    }

    window.localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(next))
  }

  function hydrateSession() {
    if (typeof window === 'undefined') {
      return
    }

    const raw = window.localStorage.getItem(AUTH_STORAGE_KEY)
    if (!raw) {
      return
    }

    try {
      session.value = JSON.parse(raw) as AuthSession
    } catch {
      window.localStorage.removeItem(AUTH_STORAGE_KEY)
      session.value = null
    }
  }

  function captureRedirect(target: string) {
    pendingRedirect.value = target
  }

  function consumeRedirect(fallback = '/') {
    const next = pendingRedirect.value || fallback
    pendingRedirect.value = ''
    return next
  }

  async function submitRegister(payload: RegisterRequest) {
    registerSubmitting.value = true
    try {
      await registerUser(payload)
      lastRegisteredAccount.value = payload.phone || payload.email || payload.username
    } finally {
      registerSubmitting.value = false
    }
  }

  async function submitLogin(payload: LoginRequest) {
    loginSubmitting.value = true
    try {
      const result = await loginUser(payload)

      const nickname = payload.username || payload.phone || payload.email || '已登录用户'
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
