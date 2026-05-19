<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useHead } from '@unhead/vue'

import { useAdminAuthStore } from '@/stores/admin-auth'
import type { AdminLoginFormErrors, AdminLoginFormModel } from '@/types/admin-auth'
import { buildAdminLoginPayload, validateAdminLoginForm } from '@/utils/admin-auth'
import { hasErrors } from '@/utils/auth'

const route = useRoute()
const router = useRouter()
const adminAuthStore = useAdminAuthStore()

const form = reactive<AdminLoginFormModel>({
  account: '',
  password: '',
})
const errors = reactive<AdminLoginFormErrors>({})
const submitMessage = ref('')

const redirectPath = computed(() => (typeof route.query.redirect === 'string' ? route.query.redirect : ''))
const registeredAccount = computed(() => (typeof route.query.account === 'string' ? route.query.account : ''))
const showRegisteredBanner = computed(() => route.query.registered === '1')
const showExpiredBanner = computed(() => route.query.reason === 'expired')

useHead({
  title: '管理员登录 | HairCutView',
  meta: [
    {
      name: 'description',
      content: '登录 HairCutView 管理端，进行服务审核与平台运营管理。',
    },
  ],
})

watch(
  () => registeredAccount.value,
  (value) => {
    if (value) {
      form.account = value
    }
  },
  { immediate: true },
)

function resetErrors() {
  errors.account = undefined
  errors.password = undefined
  submitMessage.value = ''
}

async function submitLogin() {
  resetErrors()
  const nextErrors = validateAdminLoginForm(form)
  Object.assign(errors, nextErrors)
  if (hasErrors(nextErrors)) {
    return
  }

  try {
    await adminAuthStore.submitLogin(buildAdminLoginPayload(form.account, form.password))
    const nextPath = redirectPath.value || adminAuthStore.consumeRedirect('/admin')
    await router.replace(nextPath)
  } catch (error) {
    submitMessage.value = error instanceof Error ? error.message : '管理员登录失败，请稍后重试。'
  }
}

function goRegister() {
  router.push({
    path: '/admin/register',
    query: {
      redirect: redirectPath.value || undefined,
    },
  })
}
</script>

<template>
  <section class="grid w-full gap-8 lg:grid-cols-[1.05fr_0.95fr]">
    <div class="surface-card overflow-hidden p-8 sm:p-10">
      <div class="inline-flex rounded-full border border-slate-200 bg-white/90 px-4 py-2 text-xs font-semibold uppercase tracking-[0.22em] text-[#1e3a8a]">
        管理端认证入口
      </div>

      <h1 class="mt-6 text-5xl font-semibold leading-none text-slate-900 sm:text-6xl">
        平台运营与审核
        <br>
        从这里进入。
      </h1>

      <p class="mt-6 max-w-2xl text-base leading-8 text-slate-600">
        该入口仅用于管理员。登录后可进入服务审核工作台，完成审核通过、驳回与状态跟踪。
      </p>

      <div v-if="redirectPath" class="mt-8 rounded-[24px] border border-[rgba(30,58,138,0.22)] bg-[rgba(30,58,138,0.08)] p-5 text-sm leading-7 text-slate-700">
        登录成功后将自动回到：
        <span class="font-semibold text-[#1e3a8a]">{{ redirectPath }}</span>
      </div>
    </div>

    <div class="surface-card p-8 sm:p-10">
      <div class="max-w-xl">
        <p class="text-sm font-semibold uppercase tracking-[0.22em] text-[#1e3a8a]">Admin Login</p>
        <h2 class="mt-3 text-3xl font-semibold text-slate-900">登录管理控制台</h2>
        <p class="mt-3 text-sm leading-7 text-slate-600">
          支持手机号、邮箱、用户名登录。成功后会维持独立管理员会话，不影响用户端登录状态。
        </p>
      </div>

      <div v-if="showRegisteredBanner" class="mt-6 rounded-[24px] border border-[rgba(22,163,74,0.2)] bg-[rgba(22,163,74,0.08)] p-4 text-sm leading-7 text-slate-700">
        管理员注册成功，请使用注册账号登录。
      </div>
      <div v-if="showExpiredBanner" class="mt-6 rounded-[24px] border border-[rgba(217,119,6,0.22)] bg-[rgba(217,119,6,0.08)] p-4 text-sm leading-7 text-slate-700">
        登录已过期，请重新登录。
      </div>

      <form class="mt-6 space-y-5" @submit.prevent="submitLogin">
        <label>
          <span class="app-label">手机号 / 邮箱 / 用户名</span>
          <input
            v-model="form.account"
            class="app-input"
            type="text"
            autocomplete="username"
            placeholder="请输入手机号、邮箱或用户名"
          >
          <p v-if="errors.account" class="mt-2 text-sm text-[color:var(--danger)]">{{ errors.account }}</p>
        </label>

        <label>
          <span class="app-label">密码</span>
          <input
            v-model="form.password"
            class="app-input"
            type="password"
            autocomplete="current-password"
            placeholder="请输入密码"
          >
          <p v-if="errors.password" class="mt-2 text-sm text-[color:var(--danger)]">{{ errors.password }}</p>
        </label>

        <button class="primary-button w-full" type="submit" :disabled="adminAuthStore.loginSubmitting">
          {{ adminAuthStore.loginSubmitting ? '登录中...' : '登录管理端' }}
        </button>
      </form>

      <div v-if="submitMessage" class="mt-5 rounded-[24px] border border-[rgba(220,38,38,0.2)] bg-[rgba(220,38,38,0.06)] p-4 text-sm leading-7 text-slate-700">
        {{ submitMessage }}
      </div>

      <div class="mt-6 flex flex-col gap-3 text-sm text-slate-600 sm:flex-row sm:items-center sm:justify-between">
        <p>
          还没有管理员账号？
          <button type="button" class="font-semibold text-[#1e3a8a]" @click="goRegister">立即注册</button>
        </p>
        <RouterLink
          class="font-semibold text-[#1e3a8a]"
          :to="{
            path: '/admin/register',
            query: {
              redirect: redirectPath || undefined,
            },
          }"
        >
          去注册页
        </RouterLink>
      </div>
    </div>
  </section>
</template>
