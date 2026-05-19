<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useHead } from '@unhead/vue'

import { useAuthStore } from '@/stores/auth'
import type { LoginFormErrors, LoginFormModel } from '@/types/auth'
import { buildLoginPayload, hasErrors, validateLoginForm } from '@/utils/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const form = reactive<LoginFormModel>({
  account: '',
  password: '',
})

const errors = reactive<LoginFormErrors>({})
const submitMessage = ref('')

const redirectPath = computed(() => (typeof route.query.redirect === 'string' ? route.query.redirect : ''))
const registeredAccount = computed(() => (typeof route.query.account === 'string' ? route.query.account : ''))
const showRegisteredBanner = computed(() => route.query.registered === '1')
const showExpiredBanner = computed(() => route.query.reason === 'expired')

useHead({
  title: '登录 | HairCutView',
  meta: [
    {
      name: 'description',
      content: '登录 HairCutView 后可继续预约、咨询商家和查看个人订单。',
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

  const nextErrors = validateLoginForm(form)
  Object.assign(errors, nextErrors)

  if (hasErrors(nextErrors)) {
    return
  }

  try {
    await authStore.submitLogin(buildLoginPayload(form.account, form.password))
    const nextPath = redirectPath.value || authStore.consumeRedirect('/')
    await router.replace(nextPath)
  } catch (error) {
    submitMessage.value = error instanceof Error ? error.message : '登录失败，请稍后重试'
  }
}

function goRegister() {
  router.push({
    path: '/register',
    query: {
      redirect: redirectPath.value || undefined,
    },
  })
}
</script>

<template>
  <section class="grid w-full gap-8 lg:grid-cols-[1.05fr_0.95fr]">
    <div class="surface-card overflow-hidden p-8 sm:p-10">
      <div class="inline-flex rounded-full border border-[color:var(--line)] bg-white/80 px-4 py-2 text-xs font-semibold uppercase tracking-[0.22em] text-[color:var(--brand-deep)]">
        登录后继续完成预约
      </div>

      <h1 class="heading-display mt-6 text-5xl leading-none text-[color:var(--ink)] sm:text-6xl">
        先把喜欢的服务看清楚，
        <br>
        再把下单这一步走顺。
      </h1>

      <p class="mt-6 max-w-2xl text-base leading-8 text-[color:var(--copy)]">
        HairCutView 保留游客浏览体验，但咨询商家、领取优惠券、提交预约和查看个人记录，都需要先完成登录或注册。
      </p>

      <div class="mt-8 grid gap-4 sm:grid-cols-3">
        <article class="rounded-[24px] border border-[color:var(--line)] bg-white/70 p-5">
          <p class="text-xs font-semibold uppercase tracking-[0.18em] text-[color:var(--brand-deep)]">步骤一</p>
          <h2 class="mt-3 text-lg font-semibold text-[color:var(--ink)]">先浏览</h2>
          <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">首页、服务列表、详情页和 AI 入口都可以先看。</p>
        </article>
        <article class="rounded-[24px] border border-[color:var(--line)] bg-white/70 p-5">
          <p class="text-xs font-semibold uppercase tracking-[0.18em] text-[color:var(--brand-deep)]">步骤二</p>
          <h2 class="mt-3 text-lg font-semibold text-[color:var(--ink)]">决定服务</h2>
          <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">对价格、作品、时段和商家风格先形成判断。</p>
        </article>
        <article class="rounded-[24px] border border-[color:var(--line)] bg-white/70 p-5">
          <p class="text-xs font-semibold uppercase tracking-[0.18em] text-[color:var(--brand-deep)]">步骤三</p>
          <h2 class="mt-3 text-lg font-semibold text-[color:var(--ink)]">完成认证</h2>
          <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">登录成功后，系统会自动带你回到原页面继续完成下单。</p>
        </article>
      </div>

      <div v-if="redirectPath" class="mt-8 rounded-[24px] border border-[rgba(183,121,62,0.24)] bg-[rgba(183,121,62,0.1)] p-5 text-sm leading-7 text-[color:var(--copy)]">
        你刚才尝试访问的是
        <span class="font-semibold text-[color:var(--brand-deep)]">{{ redirectPath }}</span>
        ，登录成功后会自动回到该页面。
      </div>
    </div>

    <div class="surface-card p-8 sm:p-10">
      <div class="max-w-xl">
        <p class="text-sm font-semibold uppercase tracking-[0.22em] text-[color:var(--brand-deep)]">登录账号</p>
        <h2 class="mt-3 text-3xl font-semibold text-[color:var(--ink)]">继续你的预约流程</h2>
        <p class="mt-3 text-sm leading-7 text-[color:var(--copy)]">
          登录接口已接入后端，认证通过后会自动回到你之前访问的功能页面，直接继续业务流程。
        </p>
      </div>

      <div v-if="showRegisteredBanner" class="mt-6 rounded-[24px] border border-[rgba(22,163,74,0.2)] bg-[rgba(22,163,74,0.08)] p-4 text-sm leading-7 text-[color:var(--copy)]">
        注册成功。你现在可以使用刚刚注册的账号继续登录。
      </div>
      <div v-if="showExpiredBanner" class="mt-6 rounded-[24px] border border-[rgba(217,119,6,0.22)] bg-[rgba(217,119,6,0.08)] p-4 text-sm leading-7 text-[color:var(--copy)]">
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

        <button class="primary-button w-full" type="submit" :disabled="authStore.loginSubmitting">
          {{ authStore.loginSubmitting ? '提交中...' : '登录并继续' }}
        </button>
      </form>

      <div v-if="submitMessage" class="mt-5 rounded-[24px] border border-[rgba(220,38,38,0.2)] bg-[rgba(220,38,38,0.06)] p-4 text-sm leading-7 text-[color:var(--copy)]">
        {{ submitMessage }}
      </div>

      <div class="mt-6 flex flex-col gap-3 text-sm text-[color:var(--copy)] sm:flex-row sm:items-center sm:justify-between">
        <p>
          还没有账号？
          <button type="button" class="font-semibold text-[color:var(--brand-deep)]" @click="goRegister">立即注册</button>
        </p>
        <RouterLink
          class="font-semibold text-[color:var(--brand-deep)]"
          :to="{
            path: '/register',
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
