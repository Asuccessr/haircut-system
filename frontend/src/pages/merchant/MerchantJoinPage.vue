<script setup lang="ts">
import { reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { useHead } from '@unhead/vue'

import { registerMerchant } from '@/api'
import { hasErrors } from '@/utils/auth'
import {
  buildMerchantRegisterPayload,
  validateMerchantRegisterForm,
} from '@/utils/merchant'
import type { MerchantRegisterFormErrors, MerchantRegisterFormModel } from '@/types/models'

const form = reactive<MerchantRegisterFormModel>({
  shopName: '',
  shopLogo: '',
  contactName: '',
  contactPhone: '',
  shopAddress: '',
  businessHours: '',
  description: '',
})

const errors = reactive<MerchantRegisterFormErrors>({})
const submitting = ref(false)
const success = ref(false)
const submitMessage = ref('')

useHead({
  title: '商家入驻 | HairCutView',
  meta: [
    {
      name: 'description',
      content: '提交店铺基础信息并完成商家入驻申请，审核通过后可进入商家工作台管理服务与订单。',
    },
  ],
})

function resetErrors() {
  errors.shopName = undefined
  errors.contactName = undefined
  errors.contactPhone = undefined
  errors.shopAddress = undefined
  errors.businessHours = undefined
  submitMessage.value = ''
}

async function submitMerchantJoin() {
  resetErrors()

  const nextErrors = validateMerchantRegisterForm(form)
  Object.assign(errors, nextErrors)
  if (hasErrors(nextErrors)) {
    return
  }

  submitting.value = true
  try {
    await registerMerchant(buildMerchantRegisterPayload(form))
    success.value = true
  } catch (error) {
    submitMessage.value = error instanceof Error ? error.message : '提交失败，请稍后重试'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section class="section-block">
    <div class="page-shell">
      <div v-if="success" class="surface-card mx-auto max-w-3xl p-8 text-center sm:p-10">
        <span class="eyebrow">提交成功</span>
        <h1 class="mt-5 text-4xl font-semibold text-[color:var(--ink)]">商家入驻申请已提交</h1>
        <p class="mx-auto mt-4 max-w-2xl text-base leading-8 text-[color:var(--copy)]">
          我们已收到你的店铺资料。你可以先进入商家工作台继续完善内容，也可以回到首页继续浏览平台功能。
        </p>
        <div class="mt-8 flex flex-wrap justify-center gap-3">
          <RouterLink class="primary-button" to="/merchant">进入商家工作台</RouterLink>
          <RouterLink class="secondary-button" to="/">返回首页</RouterLink>
        </div>
      </div>

      <div v-else class="grid gap-8 lg:grid-cols-[1.05fr_0.95fr]">
        <article class="surface-card p-8 sm:p-10">
          <span class="eyebrow">Merchant Onboarding</span>
          <h1 class="heading-display mt-6 text-5xl leading-none text-[color:var(--ink)] sm:text-6xl">
            把第一批基础资料填对，
            <br>
            入驻流程就会更顺。
          </h1>
          <p class="mt-6 max-w-2xl text-base leading-8 text-[color:var(--copy)]">
            商家入驻会关联你当前登录的用户账号。提交店铺基础资料后，可进入商家后台管理服务、订单和客户咨询。
          </p>

          <div class="mt-8 grid gap-4 sm:grid-cols-3">
            <article class="rounded-[24px] border border-[color:var(--line)] bg-white/75 p-5">
              <p class="text-xs font-semibold uppercase tracking-[0.18em] text-[color:var(--brand-deep)]">步骤 1</p>
              <h2 class="mt-3 text-lg font-semibold text-[color:var(--ink)]">填写店铺信息</h2>
              <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">店名、联系人、地址和营业时段尽量完整。</p>
            </article>
            <article class="rounded-[24px] border border-[color:var(--line)] bg-white/75 p-5">
              <p class="text-xs font-semibold uppercase tracking-[0.18em] text-[color:var(--brand-deep)]">步骤 2</p>
              <h2 class="mt-3 text-lg font-semibold text-[color:var(--ink)]">提交入驻申请</h2>
              <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">系统将按你当前登录账号写入商家档案。</p>
            </article>
            <article class="rounded-[24px] border border-[color:var(--line)] bg-white/75 p-5">
              <p class="text-xs font-semibold uppercase tracking-[0.18em] text-[color:var(--brand-deep)]">步骤 3</p>
              <h2 class="mt-3 text-lg font-semibold text-[color:var(--ink)]">进入商家工作台</h2>
              <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">后续可继续发布服务、管理订单与咨询。</p>
            </article>
          </div>
        </article>

        <article class="surface-card p-8 sm:p-10">
          <h2 class="text-3xl font-semibold text-[color:var(--ink)]">商家注册表单</h2>
          <p class="mt-3 text-sm leading-7 text-[color:var(--copy)]">
            带星号字段为必填项，提交后会调用后端 `POST /merchant/add` 完成入驻登记。
          </p>

          <form class="mt-6 space-y-5" @submit.prevent="submitMerchantJoin">
            <label>
              <span class="app-label">店铺名称 *</span>
              <input v-model="form.shopName" class="app-input" type="text" placeholder="请输入店铺名称">
              <p v-if="errors.shopName" class="mt-2 text-sm text-[color:var(--danger)]">{{ errors.shopName }}</p>
            </label>

            <label>
              <span class="app-label">店铺 Logo（可选）</span>
              <input v-model="form.shopLogo" class="app-input" type="text" placeholder="可填图片 URL，后续可继续完善">
            </label>

            <div class="grid gap-5 sm:grid-cols-2">
              <label>
                <span class="app-label">联系人 *</span>
                <input v-model="form.contactName" class="app-input" type="text" placeholder="请输入联系人姓名">
                <p v-if="errors.contactName" class="mt-2 text-sm text-[color:var(--danger)]">{{ errors.contactName }}</p>
              </label>
              <label>
                <span class="app-label">联系电话 *</span>
                <input
                  v-model="form.contactPhone"
                  class="app-input"
                  type="tel"
                  inputmode="numeric"
                  placeholder="请输入 11 位手机号"
                >
                <p v-if="errors.contactPhone" class="mt-2 text-sm text-[color:var(--danger)]">{{ errors.contactPhone }}</p>
              </label>
            </div>

            <label>
              <span class="app-label">店铺地址 *</span>
              <input v-model="form.shopAddress" class="app-input" type="text" placeholder="请输入详细店铺地址">
              <p v-if="errors.shopAddress" class="mt-2 text-sm text-[color:var(--danger)]">{{ errors.shopAddress }}</p>
            </label>

            <label>
              <span class="app-label">营业时间 *</span>
              <input v-model="form.businessHours" class="app-input" type="text" placeholder="例如：10:00 - 21:30">
              <p v-if="errors.businessHours" class="mt-2 text-sm text-[color:var(--danger)]">{{ errors.businessHours }}</p>
            </label>

            <label>
              <span class="app-label">店铺简介（可选）</span>
              <textarea
                v-model="form.description"
                class="app-textarea"
                placeholder="请简要介绍店铺定位、擅长风格和服务特色"
              />
            </label>

            <button class="primary-button w-full" type="submit" :disabled="submitting">
              {{ submitting ? '提交中...' : '提交商家入驻申请' }}
            </button>
          </form>

          <div
            v-if="submitMessage"
            class="mt-5 rounded-[24px] border border-[rgba(220,38,38,0.2)] bg-[rgba(220,38,38,0.06)] p-4 text-sm leading-7 text-[color:var(--copy)]"
          >
            {{ submitMessage }}
          </div>
        </article>
      </div>
    </div>
  </section>
</template>
