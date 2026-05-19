<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useHead } from '@unhead/vue'

import { useAuthStore } from '@/stores/auth'
import type { RegisterFormErrors, RegisterFormModel } from '@/types/auth'
import { buildRegisterPayload, hasErrors, validateRegisterForm } from '@/utils/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const form = reactive<RegisterFormModel>({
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

const errors = reactive<RegisterFormErrors>({})
const submitMessage = ref('')

const redirectPath = computed(() => (typeof route.query.redirect === 'string' ? route.query.redirect : ''))

useHead({
  title: '注册 | HairCutView',
  meta: [
    {
      name: 'description',
      content: '注册 HairCutView 账号后即可领取优惠券、咨询商家并继续完成理发预约。',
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

  const nextErrors = validateRegisterForm(form)
  Object.assign(errors, nextErrors)

  if (hasErrors(nextErrors)) {
    return
  }

  try {
    await authStore.submitRegister(buildRegisterPayload(form))

    router.push({
      path: '/login',
      query: {
        registered: '1',
        account: authStore.lastRegisteredAccount,
        redirect: redirectPath.value || undefined,
      },
    })
  } catch (error) {
    submitMessage.value =
      error instanceof Error ? error.message : '注册失败，请检查网关服务是否已启动，并确认 10010 端口可访问。'
  }
}
</script>

<template>
  <section class="grid w-full gap-8 lg:grid-cols-[1.05fr_0.95fr]">
    <div class="surface-card overflow-hidden p-8 sm:p-10">
      <div class="inline-flex rounded-full border border-[color:var(--line)] bg-white/80 px-4 py-2 text-xs font-semibold uppercase tracking-[0.22em] text-[color:var(--brand-deep)]">
        注册后再继续使用功能
      </div>

      <h1 class="heading-display mt-6 text-5xl leading-none text-[color:var(--ink)] sm:text-6xl">
        先建立信任，
        <br>
        再继续预约与咨询。
      </h1>

      <p class="mt-6 max-w-2xl text-base leading-8 text-[color:var(--copy)]">
        你现在可以先浏览站点，再在真正需要下单或联系商家时完成注册。首期我们优先接好了注册接口，方便尽早和后端联调。
      </p>

      <div class="mt-8 grid gap-4 sm:grid-cols-3">
        <article class="rounded-[24px] border border-[color:var(--line)] bg-white/70 p-5">
          <p class="text-xs font-semibold uppercase tracking-[0.18em] text-[color:var(--brand-deep)]">真实接后端</p>
          <p class="mt-3 text-lg font-semibold text-[color:var(--ink)]">网关转发</p>
          <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">前端调用 `/api/user/register`，再由开发代理转发到 10010 网关。</p>
        </article>
        <article class="rounded-[24px] border border-[color:var(--line)] bg-white/70 p-5">
          <p class="text-xs font-semibold uppercase tracking-[0.18em] text-[color:var(--brand-deep)]">字段对齐</p>
          <p class="mt-3 text-lg font-semibold text-[color:var(--ink)]">直接映射 DTO</p>
          <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">密码会映射到 `passwordHash` 字段，原始值交给后端再编码入库。</p>
        </article>
        <article class="rounded-[24px] border border-[color:var(--line)] bg-white/70 p-5">
          <p class="text-xs font-semibold uppercase tracking-[0.18em] text-[color:var(--brand-deep)]">后续可扩展</p>
          <p class="mt-3 text-lg font-semibold text-[color:var(--ink)]">登录已打通</p>
          <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">注册后可直接前往登录页，成功后回到目标页面继续完成预约和咨询。</p>
        </article>
      </div>

      <div v-if="redirectPath" class="mt-8 rounded-[24px] border border-[rgba(183,121,62,0.24)] bg-[rgba(183,121,62,0.1)] p-5 text-sm leading-7 text-[color:var(--copy)]">
        当前注册完成后，系统会把你带回
        <span class="font-semibold text-[color:var(--brand-deep)]">{{ redirectPath }}</span>
        对应的功能入口。
      </div>
    </div>

    <div class="surface-card p-8 sm:p-10">
      <div class="max-w-xl">
        <p class="text-sm font-semibold uppercase tracking-[0.22em] text-[color:var(--brand-deep)]">创建账号</p>
        <h2 class="mt-3 text-3xl font-semibold text-[color:var(--ink)]">注册只保留必要信息</h2>
        <p class="mt-3 text-sm leading-7 text-[color:var(--copy)]">
          浏览站点不需要登录，但一旦你想继续预约、咨询商家或进入个人中心，就需要先创建账号。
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
              :class="form.contactMode === 'phone' ? 'border-[color:var(--brand)] bg-[rgba(183,121,62,0.1)] text-[color:var(--brand-deep)]' : 'border-[color:var(--line)] bg-white text-[color:var(--ink)]'"
              @click="setContactMode('phone')"
            >
              手机号注册
            </button>
            <button
              type="button"
              class="rounded-2xl border px-4 py-3 text-sm font-semibold transition"
              :class="form.contactMode === 'email' ? 'border-[color:var(--brand)] bg-[rgba(183,121,62,0.1)] text-[color:var(--brand-deep)]' : 'border-[color:var(--line)] bg-white text-[color:var(--ink)]'"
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
            <input v-model="form.avatar" class="app-input" type="text" placeholder="可稍后在个人中心补充">
          </label>
        </div>

        <button class="primary-button w-full" type="submit" :disabled="authStore.registerSubmitting">
          {{ authStore.registerSubmitting ? '提交中...' : '注册并继续' }}
        </button>
      </form>

      <div v-if="submitMessage" class="mt-5 rounded-[24px] border border-[rgba(220,38,38,0.2)] bg-[rgba(220,38,38,0.06)] p-4 text-sm leading-7 text-[color:var(--copy)]">
        {{ submitMessage }}
      </div>

      <div class="mt-6 flex flex-col gap-3 text-sm text-[color:var(--copy)] sm:flex-row sm:items-center sm:justify-between">
        <p>
          已有账号？
          <RouterLink
            class="font-semibold text-[color:var(--brand-deep)]"
            :to="{
              path: '/login',
              query: {
                redirect: redirectPath || undefined,
              },
            }"
          >
            去登录
          </RouterLink>
        </p>
        <RouterLink class="font-semibold text-[color:var(--brand-deep)]" to="/">继续先浏览</RouterLink>
      </div>
    </div>
  </section>
</template>
