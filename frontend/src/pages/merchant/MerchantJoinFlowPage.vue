<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useHead } from '@unhead/vue'

import { getMerchantInfo, registerMerchant, uploadImageToOss } from '@/api'
import { isApiRequestError } from '@/api/errors'
import type { MerchantRegisterFormErrors, MerchantRegisterFormModel } from '@/types/models'
import type { UploadState } from '@/types/upload'
import { hasErrors } from '@/utils/auth'
import { buildMerchantRegisterPayload, validateMerchantRegisterForm } from '@/utils/merchant'

type CheckState = 'checking' | 'readyToRegister' | 'error'

const router = useRouter()

const checkState = ref<CheckState>('checking')
const checkMessage = ref('')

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
const logoUploadState = ref<UploadState>('idle')
const logoUploadMessage = ref('')

const isChecking = computed(() => checkState.value === 'checking')
const canShowForm = computed(() => checkState.value === 'readyToRegister' && !success.value)

useHead({
  title: '商家入驻 | HairCutView',
  meta: [
    {
      name: 'description',
      content: '登录后将先检查商家注册状态，已注册用户直接进入商家工作台，未注册用户继续提交入驻信息。',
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

async function checkMerchantStatus() {
  checkState.value = 'checking'
  checkMessage.value = ''

  /*
  const userId = authStore.session?.userId
  if (userId === undefined || userId === null) {
    checkState.value = 'error'
    checkMessage.value = '当前登录态缺少 userId，暂时无法判断商家注册状态，请重新登录后重试。'
    return
  }
  */

  try {
    await getMerchantInfo()
    await router.replace('/merchant')
  } catch (error) {
    if (isApiRequestError(error) && (error.status === 404 || error.code === 404)) {
      checkState.value = 'readyToRegister'
      return
    }

    checkState.value = 'error'
    checkMessage.value = error instanceof Error ? error.message : '查询商家状态失败，请稍后重试。'
  }
}

async function submitMerchantJoin() {
  if (!canShowForm.value) {
    return
  }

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
    submitMessage.value = error instanceof Error ? error.message : '提交失败，请稍后重试。'
  } finally {
    submitting.value = false
  }
}

async function uploadShopLogo(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) {
    return
  }

  logoUploadState.value = 'uploading'
  logoUploadMessage.value = ''
  try {
    form.shopLogo = await uploadImageToOss(file, 'MERCHANT_LOGO')
    logoUploadState.value = 'success'
    logoUploadMessage.value = 'Logo 上传成功'
  } catch (error) {
    logoUploadState.value = 'error'
    logoUploadMessage.value = error instanceof Error ? error.message : 'Logo 上传失败，可先不上传继续入驻。'
  } finally {
    input.value = ''
  }
}

onMounted(checkMerchantStatus)
</script>

<template>
  <section class="section-block">
    <div class="page-shell">
      <article v-if="isChecking" class="surface-card mx-auto max-w-3xl p-8 text-center sm:p-10">
        <span class="eyebrow">入驻状态检查中</span>
        <h1 class="mt-5 text-4xl font-semibold text-[color:var(--ink)]">正在确认你是否已注册商家</h1>
        <p class="mx-auto mt-4 max-w-2xl text-base leading-8 text-[color:var(--copy)]">
          已注册商家会直接跳转到商家工作台，未注册商家将继续填写入驻信息。
        </p>
      </article>

      <article v-else-if="checkState === 'error'" class="surface-card mx-auto max-w-3xl p-8 text-center sm:p-10">
        <span class="eyebrow">检查失败</span>
        <h1 class="mt-5 text-4xl font-semibold text-[color:var(--ink)]">暂时无法确认商家状态</h1>
        <p class="mx-auto mt-4 max-w-2xl text-base leading-8 text-[color:var(--copy)]">
          {{ checkMessage || '请稍后重试。' }}
        </p>
        <div class="mt-8 flex flex-wrap justify-center gap-3">
          <button class="primary-button" type="button" @click="checkMerchantStatus">重新检查</button>
          <RouterLink class="secondary-button" to="/login">重新登录</RouterLink>
        </div>
      </article>

      <div v-else-if="success" class="surface-card mx-auto max-w-3xl p-8 text-center sm:p-10">
        <span class="eyebrow">提交成功</span>
        <h1 class="mt-5 text-4xl font-semibold text-[color:var(--ink)]">商家入驻信息已提交</h1>
        <p class="mx-auto mt-4 max-w-2xl text-base leading-8 text-[color:var(--copy)]">
          你现在可以进入商家工作台继续完善服务信息与运营配置。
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
            未注册商家继续填写资料，
            <br>
            已注册商家直接进入后台。
          </h1>
          <p class="mt-6 max-w-2xl text-base leading-8 text-[color:var(--copy)]">
            本页面已接入“先查询、再分流”逻辑，避免重复注册并提升商家侧体验一致性。
          </p>
        </article>

        <article class="surface-card p-8 sm:p-10">
          <h2 class="text-3xl font-semibold text-[color:var(--ink)]">商家注册表单</h2>
          <p class="mt-3 text-sm leading-7 text-[color:var(--copy)]">
            提交后调用后端 `POST /merchant/add` 完成入驻登记。
          </p>

          <form class="mt-6 space-y-5" @submit.prevent="submitMerchantJoin">
            <label>
              <span class="app-label">店铺名称 *</span>
              <input v-model="form.shopName" class="app-input" type="text" placeholder="请输入店铺名称">
              <p v-if="errors.shopName" class="mt-2 text-sm text-[color:var(--danger)]">{{ errors.shopName }}</p>
            </label>

            <div>
              <span class="app-label">店铺 Logo（可选）</span>
              <div class="rounded-2xl border border-[color:var(--line)] bg-[color:var(--surface-muted)] p-4">
                <div class="flex flex-wrap items-center gap-4">
                  <img
                    v-if="form.shopLogo"
                    :src="form.shopLogo"
                    alt="店铺 Logo 预览"
                    class="h-16 w-16 rounded-2xl object-cover"
                  >
                  <div v-else class="flex h-16 w-16 items-center justify-center rounded-2xl bg-white text-sm text-[color:var(--copy)]">
                    Logo
                  </div>
                  <label class="secondary-button cursor-pointer">
                    <input class="sr-only" type="file" accept="image/jpeg,image/png,image/webp" :disabled="logoUploadState === 'uploading'" @change="uploadShopLogo">
                    {{ logoUploadState === 'uploading' ? '上传中...' : '上传 Logo' }}
                  </label>
                </div>
                <p v-if="logoUploadMessage" class="mt-3 text-sm text-[color:var(--copy)]">{{ logoUploadMessage }}</p>
              </div>
            </div>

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
                placeholder="可补充擅长风格、服务特色等"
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
