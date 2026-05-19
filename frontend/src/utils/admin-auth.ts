import type {
  AdminLoginFormErrors,
  AdminLoginFormModel,
  AdminLoginRequest,
  AdminRegisterFormErrors,
  AdminRegisterFormModel,
  AdminRegisterRequest,
} from '@/types/admin-auth'

export function buildAdminRegisterPayload(form: AdminRegisterFormModel): AdminRegisterRequest {
  return {
    username: form.username.trim() || undefined,
    nickname: form.nickname.trim() || undefined,
    phone: form.contactMode === 'phone' ? form.phone.trim() : undefined,
    email: form.contactMode === 'email' ? form.email.trim() : undefined,
    passwordHash: form.password,
    avatar: form.avatar.trim() || undefined,
    gender: form.gender,
  }
}

export function buildAdminLoginPayload(account: string, password: string): AdminLoginRequest {
  const normalized = account.trim()
  const payload: AdminLoginRequest = {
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

export function validateAdminRegisterForm(form: AdminRegisterFormModel) {
  const errors: AdminRegisterFormErrors = {}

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
  } else {
    if (!form.email.trim()) {
      errors.email = '请输入邮箱地址'
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) {
      errors.email = '请输入有效的邮箱地址'
    }
  }

  if (!form.password) {
    errors.password = '请输入密码'
  } else if (form.password.length < 6) {
    errors.password = '密码长度至少 6 位'
  }

  if (!form.confirmPassword) {
    errors.confirmPassword = '请再次输入密码'
  } else if (form.confirmPassword !== form.password) {
    errors.confirmPassword = '两次输入的密码不一致'
  }

  return errors
}

export function validateAdminLoginForm(form: AdminLoginFormModel) {
  const errors: AdminLoginFormErrors = {}

  if (!form.account.trim()) {
    errors.account = '请输入手机号、邮箱或用户名'
  }

  if (!form.password) {
    errors.password = '请输入密码'
  }

  return errors
}
