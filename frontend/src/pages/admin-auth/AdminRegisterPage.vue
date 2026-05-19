<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useHead } from '@unhead/vue'

import { useAdminAuthStore } from '@/stores/admin-auth'
import type { AdminRegisterFormErrors, AdminRegisterFormModel } from '@/types/admin-auth'
import { buildAdminRegisterPayload, validateAdminRegisterForm } from '@/utils/admin-auth'
import { hasErrors } from '@/utils/auth'

const route = useRoute()
const router = useRouter()
const adminAuthStore = useAdminAuthStore()

const form = reactive<AdminRegisterFormModel>({
  username: '',
  nickname: '',
  contactMode: 'phone',
  phone: '',
  email: '',
  password: '',
  confirmPassword: '',
  avatar: '',
  gender: 0,
})

const errors = reactive<AdminRegisterFormErrors>({})
const submitMessage = ref('')
const redirectPath = computed(() => (typeof route.query.redirect === 'string' ? route.query.redirect : ''))

useHead({
  title: '管理员注册 | HairCutView',
  meta: [
    {
      name: 'description',
      content: '注册 HairCutView 管理员账号，完成管理端独立认证接入。',
    },
  ],
})

function resetErrors() {
  errors.username = undefined
  errors.nickname = undefined
  errors.phone = undefined
  errors.email = undefined
  errors.password = undefined
  errors.confirmPassword = undefined
  submitMessage.value = ''
}

function setContactMode(mode: 'phone' | 'email') {
  form.contactMode = mode
  if (mode === 'phone') {
    form.email = ''
    errors.email = undefined
  } else {
    form.phone = ''
    errors.phone = undefined
  }
}

async function submitRegister() {
  resetErrors()
  const nextErrors = validateAdminRegisterForm(form)
  Object.assign(errors, nextErrors)
  if (hasErrors(nextErrors)) {
    return
  }

  try {
    await adminAuthStore.submitRegister(buildAdminRegisterPayload(form))
    await router.push({
      path: '/admin/login',
      query: {
        registered: '1',
        account: adminAuthStore.lastRegisteredAccount,
        redirect: redirectPath.value || undefined,
      },
    })
  } catch (error) {
    submitMessage.value = error instanceof Error ? error.message : '管理员注册失败，请稍后重试。'
  }
}
</script>

<template>
  <section class="grid w-full gap-8 lg:grid-cols-[1.05fr_0.95fr]">
    <div class="surface-card overflow-hidden p-8 sm:p-10">
      <div class="inline-flex rounded-full border border-slate-200 bg-white/90 px-4 py-2 text-xs font-semibold uppercase tracking-[0.22em] text-[#1e3a8a]">
        管理端注册
      </div>

      <h1 class="mt-6 text-5xl font-semibold leading-none text-slate-900 sm:text-6xl">
        建立管理员身份，
        <br>
        再进入审核流程。
      </h1>

      <p class="mt-6 max-w-2xl text-base leading-8 text-slate-600">
        该注册入口会绑定管理员角色，登录后使用独立管理会话访问 `/admin` 路由，不会覆盖用户端登录态。
      </p>

      <div v-if="redirectPath" class="mt-8 rounded-[24px] border border-[rgba(30,58,138,0.22)] bg-[rgba(30,58,138,0.08)] p-5 text-sm leading-7 text-slate-700">
        当前注册完成后，将继续跳转至：
        <span class="font-semibold text-[#1e3a8a]">{{ redirectPath }}</span>
      </div>
    </div>

    <div class="surface-card p-8 sm:p-10">
      <div class="max-w-xl">
        <p class="text-sm font-semibold uppercase tracking-[0.22em] text-[#1e3a8a]">Admin Register</p>
        <h2 class="mt-3 text-3xl font-semibold text-slate-900">创建管理员账号</h2>
        <p class="mt-3 text-sm leading-7 text-slate-600">
          字段与后端 `UserRegistDTO` 对齐，密码提交到 `passwordHash` 字段，由后端统一编码。
        </p>
      </div>

      <form class="mt-6 space-y-5" @submit.prevent="submitRegister">
        <div class="grid gap-5 sm:grid-cols-2">
          <label>
            <span class="app-label">用户名</span>
            <input v-model="form.username" class="app-input" type="text" autocomplete="username" placeholder="请输入用户名">
            <p v-if="errors.username" class="mt-2 text-sm text-[color:var(--danger)]">{{ errors.username }}</p>
          </label>

          <label>
            <span class="app-label">昵称</span>
            <input v-model="form.nickname" class="app-input" type="text" placeholder="请输入昵称">
            <p v-if="errors.nickname" class="mt-2 text-sm text-[color:var(--danger)]">{{ errors.nickname }}</p>
          </label>
        </div>

        <div>
          <span class="app-label">注册方式</span>
          <div class="grid grid-cols-2 gap-3">
            <button
              type="button"
              class="rounded-2xl border px-4 py-3 text-sm font-semibold transition"
              :class="form.contactMode === 'phone' ? 'border-[#1d4ed8] bg-[rgba(29,78,216,0.1)] text-[#1e3a8a]' : 'border-[color:var(--line)] bg-white text-[color:var(--ink)]'"
              @click="setContactMode('phone')"
            >
              手机号注册
            </button>
            <button
              type="button"
              class="rounded-2xl border px-4 py-3 text-sm font-semibold transition"
              :class="form.contactMode === 'email' ? 'border-[#1d4ed8] bg-[rgba(29,78,216,0.1)] text-[#1e3a8a]' : 'border-[color:var(--line)] bg-white text-[color:var(--ink)]'"
              @click="setContactMode('email')"
            >
              邮箱注册
            </button>
          </div>
        </div>

        <label v-if="form.contactMode === 'phone'">
          <span class="app-label">手机号</span>
          <input v-model="form.phone" class="app-input" type="tel" inputmode="numeric" autocomplete="tel" placeholder="请输入 11 位手机号">
          <p v-if="errors.phone" class="mt-2 text-sm text-[color:var(--danger)]">{{ errors.phone }}</p>
        </label>

        <label v-else>
          <span class="app-label">邮箱</span>
          <input v-model="form.email" class="app-input" type="email" autocomplete="email" placeholder="请输入邮箱地址">
          <p v-if="errors.email" class="mt-2 text-sm text-[color:var(--danger)]">{{ errors.email }}</p>
        </label>

        <div class="grid gap-5 sm:grid-cols-2">
          <label>
            <span class="app-label">密码</span>
            <input v-model="form.password" class="app-input" type="password" autocomplete="new-password" placeholder="至少 6 位">
            <p v-if="errors.password" class="mt-2 text-sm text-[color:var(--danger)]">{{ errors.password }}</p>
          </label>

          <label>
            <span class="app-label">确认密码</span>
            <input v-model="form.confirmPassword" class="app-input" type="password" autocomplete="new-password" placeholder="请再次输入密码">
            <p v-if="errors.confirmPassword" class="mt-2 text-sm text-[color:var(--danger)]">{{ errors.confirmPassword }}</p>
          </label>
        </div>

        <div class="grid gap-5 sm:grid-cols-2">
          <label>
            <span class="app-label">性别</span>
            <select v-model="form.gender" class="app-select">
              <option :value="0">保密 / 未填写</option>
              <option :value="1">男</option>
              <option :value="2">女</option>
            </select>
          </label>

          <label>
            <span class="app-label">头像地址（可选）</span>
            <input v-model="form.avatar" class="app-input" type="text" placeholder="可稍后补充">
          </label>
        </div>

        <button class="primary-button w-full" type="submit" :disabled="adminAuthStore.registerSubmitting">
          {{ adminAuthStore.registerSubmitting ? '提交中...' : '注册管理员账号' }}
        </button>
      </form>

      <div v-if="submitMessage" class="mt-5 rounded-[24px] border border-[rgba(220,38,38,0.2)] bg-[rgba(220,38,38,0.06)] p-4 text-sm leading-7 text-slate-700">
        {{ submitMessage }}
      </div>

      <div class="mt-6 flex flex-col gap-3 text-sm text-slate-600 sm:flex-row sm:items-center sm:justify-between">
        <p>
          已有管理员账号？
          <RouterLink
            class="font-semibold text-[#1e3a8a]"
            :to="{
              path: '/admin/login',
              query: {
                redirect: redirectPath || undefined,
              },
            }"
          >
            去登录
          </RouterLink>
        </p>
        <RouterLink class="font-semibold text-[#1e3a8a]" to="/">返回首页</RouterLink>
      </div>
    </div>
  </section>
</template>
