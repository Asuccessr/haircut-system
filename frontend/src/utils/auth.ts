import type { RouteLocationRaw, Router } from 'vue-router'

import type {
  LoginRequest,
  LoginFormErrors,
  LoginFormModel,
  RegisterFormErrors,
  RegisterFormModel,
  RegisterRequest,
} from '@/types/auth'

export function buildLoginRoute(router: Router, target: RouteLocationRaw | string) {
  const redirect = typeof target === 'string' ? target : router.resolve(target).fullPath

  return {
    path: '/login',
    query: {
      redirect,
    },
  }
}

export function buildRegisterPayload(form: RegisterFormModel): RegisterRequest {
  return {
    username: form.username.trim(),
    nickname: form.nickname.trim(),
    phone: form.contactMode === 'phone' ? form.phone.trim() : undefined,
    email: form.contactMode === 'email' ? form.email.trim() : undefined,
    passwordHash: form.password,
    avatar: form.avatar.trim() || undefined,
    gender: form.gender,
  }
}

export function buildLoginPayload(account: string, password: string): LoginRequest {
  const normalized = account.trim()
  const payload: LoginRequest = {
    passwordHash: password,
  }

  if (/^1\d{10}$/.test(normalized)) {
    payload.phone = normalized
    return payload
  }

  if (/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(normalized)) {
    payload.email = normalized
    return payload
  }

  payload.username = normalized
  return payload
}

export function validateRegisterForm(form: RegisterFormModel) {
  const errors: RegisterFormErrors = {}

  if (!form.username.trim()) {
    errors.username = '请输入用户名'
  }

  if (!form.nickname.trim()) {
    errors.nickname = '请输入昵称'
  }

  if (form.contactMode === 'phone') {
    if (!form.phone.trim()) {
      errors.phone = '请输入手机号'
    } else if (!/^1\d{10}$/.test(form.phone.trim())) {
      errors.phone = '请输入有效的 11 位手机号'
    }
  } else if (form.contactMode === 'email') {
    if (!form.email.trim()) {
      errors.email = '请输入邮箱地址'
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) {
      errors.email = '请输入有效的邮箱地址'
    }
  }

  if (!form.password) {
    errors.password = '请输入密码'
  } else if (form.password.length < 6) {
    errors.password = '密码长度至少为 6 位'
  }

  if (!form.confirmPassword) {
    errors.confirmPassword = '请再次输入密码'
  } else if (form.confirmPassword !== form.password) {
    errors.confirmPassword = '两次输入的密码不一致'
  }

  return errors
}

export function validateLoginForm(form: LoginFormModel) {
  const errors: LoginFormErrors = {}

  if (!form.account.trim()) {
    errors.account = '请输入手机号、邮箱或用户名'
  }

  if (!form.password) {
    errors.password = '请输入密码'
  }

  return errors
}

export function hasErrors<T extends object>(errors: T) {
  return Object.values(errors).some((value) => Boolean(value))
}
