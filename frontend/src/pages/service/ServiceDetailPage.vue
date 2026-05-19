<script setup lang="ts">
import { Calendar, Phone, Place, Star } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { storeToRefs } from 'pinia'
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useHead } from '@unhead/vue'

import { claimCoupon, getCouponClaimRequest } from '@/api'
import BookingPanel from '@/components/business/BookingPanel.vue'
import BackendPendingState from '@/components/common/BackendPendingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import SkeletonCard from '@/components/common/SkeletonCard.vue'
import { useAuthStore } from '@/stores/auth'
import { useBookingStore } from '@/stores/booking'
import { useServicesStore } from '@/stores/services'
import type { AvailableCouponTemplate, CouponClaimActionState } from '@/types/models'
import { formatCurrency, formatDuration } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const servicesStore = useServicesStore()
const bookingStore = useBookingStore()

const { availableCoupons, couponErrorMessage, couponLoading, detail, reviews, reviewStat, portfolio, detailLoading } =
  storeToRefs(servicesStore)
const { draft, availableSlots } = storeToRefs(bookingStore)
const claimingCouponId = ref('')
const couponClaimPollDelayMs = 700
const couponClaimPollMaxAttempts = 6

const serviceId = computed(() => route.params.id as string)

async function loadPage() {
  await servicesStore.loadServiceDetail(serviceId.value)
  if (servicesStore.detail) {
    await bookingStore.initializeForService(servicesStore.detail, {
      date: (route.query.date as string) || bookingStore.draft.date,
    })
  }
}

useHead(() => {
  if (!detail.value) {
    return { title: '服务详情 | HairCutView' }
  }

  return {
    title: `${detail.value.name} | ${detail.value.merchantName} | HairCutView`,
    meta: [
      {
        name: 'description',
        content: `${detail.value.shortDescription} 价格 ${formatCurrency(detail.value.price)}，支持在线预约与咨询商家。`,
      },
      {
        property: 'og:title',
        content: `${detail.value.name} | HairCutView`,
      },
      {
        property: 'og:description',
        content: detail.value.description,
      },
    ],
    script: [
      {
        key: 'local-business',
        type: 'application/ld+json',
        innerHTML: JSON.stringify({
          '@context': 'https://schema.org',
          '@type': 'LocalBusiness',
          name: detail.value.merchant.name,
          address: detail.value.merchant.address,
          telephone: detail.value.merchant.phone,
          openingHours: detail.value.merchant.openHours,
          aggregateRating: {
            '@type': 'AggregateRating',
            ratingValue: detail.value.merchant.rating,
            reviewCount: detail.value.merchant.reviewCount,
          },
        }),
      },
    ],
  }
})

onMounted(loadPage)
watch(serviceId, loadPage)

function isImageGallery(item?: string) {
  if (!item) {
    return false
  }

  return /^(https?:\/\/|data:image\/|\/)/i.test(item)
}

function galleryClass(item?: string) {
  if (!item || isImageGallery(item)) {
    return 'bg-[color:var(--surface-muted)] bg-cover bg-center bg-no-repeat'
  }

  return `bg-gradient-to-br ${item}`
}

function galleryStyle(item?: string) {
  if (!item || !isImageGallery(item)) {
    return undefined
  }

  return {
    backgroundImage: `url(${item})`,
  }
}

async function updateDate(value: string) {
  if (!detail.value) return
  await bookingStore.loadSlots(detail.value.id, value)
}

function updateField(key: 'time' | 'deliveryMode' | 'address' | 'note', value: string) {
  bookingStore.setField(key as never, value as never)
}

function goCheckout() {
  router.push({
    path: '/checkout',
    query: {
      serviceId: serviceId.value,
      date: bookingStore.draft.date,
      time: bookingStore.draft.time,
    },
  })
}

function goChat() {
  if (!detail.value) return
  router.push({
    path: '/chat',
    query: {
      merchantId: detail.value.merchantId,
      serviceId: detail.value.id,
    },
  })
}

function messageOf(error: unknown, fallbackMessage: string) {
  return error instanceof Error ? error.message : fallbackMessage
}

function formatCouponRate(rate: number) {
  const discount = rate * 10
  return Number.isInteger(discount) ? `${discount} 折` : `${discount.toFixed(1)} 折`
}

function couponDiscountText(coupon: AvailableCouponTemplate) {
  if (coupon.couponType === 1) {
    return `满 ${formatCurrency(coupon.thresholdAmount)} 减 ${formatCurrency(coupon.discountAmount)}`
  }

  if (coupon.couponType === 2) {
    return coupon.thresholdAmount > 0
      ? `满 ${formatCurrency(coupon.thresholdAmount)} 享 ${formatCouponRate(coupon.discountRate)}`
      : formatCouponRate(coupon.discountRate)
  }

  if (coupon.thresholdAmount > 0) {
    return `满 ${formatCurrency(coupon.thresholdAmount)} 减 ${formatCurrency(coupon.discountAmount)}`
  }

  return `立减 ${formatCurrency(coupon.discountAmount)}`
}

function formatDateTimeText(value?: string) {
  if (!value) {
    return '--'
  }

  const parsed = new Date(value)
  if (Number.isNaN(parsed.getTime())) {
    return value.replace('T', ' ').slice(0, 16)
  }

  return parsed.toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}

function couponValidityText(coupon: AvailableCouponTemplate) {
  if (coupon.validType === 3 && coupon.validDays > 0) {
    return `领取后 ${coupon.validDays} 天内有效`
  }

  if (coupon.startTime || coupon.endTime) {
    return `${formatDateTimeText(coupon.startTime)} - ${formatDateTimeText(coupon.endTime)}`
  }

  return '有效期以领取后展示为准'
}

function couponStockText(coupon: AvailableCouponTemplate) {
  if (coupon.totalStock < 0) {
    return '不限量'
  }

  return `剩余 ${Math.max(0, coupon.remainingStock)} 张`
}

function couponIssueModeText(coupon: AvailableCouponTemplate) {
  return coupon.issueMode === 'SECKILL' ? '限量秒杀' : '普通领取'
}

function couponActionState(coupon: AvailableCouponTemplate): CouponClaimActionState {
  if (!authStore.isAuthenticated) {
    return 'login'
  }

  return coupon.isClaimed ? 'claimed' : 'claim'
}

function couponActionLabel(coupon: AvailableCouponTemplate) {
  const state = couponActionState(coupon)
  if (state === 'login') {
    return '登录后领取'
  }
  if (state === 'claimed') {
    return '已领取'
  }
  if (claimingCouponId.value === coupon.templateId) {
    return '领取中...'
  }
  return '立即领取'
}

function isCouponActionDisabled(coupon: AvailableCouponTemplate) {
  return couponActionState(coupon) === 'claimed' || claimingCouponId.value === coupon.templateId
}

async function handleCouponAction(coupon: AvailableCouponTemplate) {
  const state = couponActionState(coupon)
  if (state === 'claimed') {
    return
  }

  if (state === 'login') {
    authStore.captureRedirect(route.fullPath)
    await router.push({
      path: '/login',
      query: {
        redirect: route.fullPath,
      },
    })
    return
  }

  claimingCouponId.value = coupon.templateId
  try {
    const submitResult = await claimCoupon(coupon.templateId)
    if (submitResult.requestStatus === 'FAILED') {
      throw new Error(submitResult.message || '领取优惠券失败，请稍后重试。')
    }

    if (submitResult.requestStatus === 'PROCESSING' && submitResult.requestId) {
      const finalResult = await waitForCouponClaim(submitResult.requestId)
      if (finalResult.requestStatus === 'FAILED') {
        throw new Error(finalResult.message || '领取优惠券失败，请稍后重试。')
      }
    }

    ElMessage.success(coupon.issueMode === 'SECKILL' ? '秒杀优惠券领取成功' : '优惠券已领取')
    await servicesStore.loadAvailableCoupons(detail.value?.merchantId || coupon.merchantId)
  } catch (error) {
    ElMessage.error(messageOf(error, '领取优惠券失败，请稍后重试。'))
  } finally {
    claimingCouponId.value = ''
  }
}

async function waitForCouponClaim(requestId: string) {
  for (let attempt = 0; attempt < couponClaimPollMaxAttempts; attempt += 1) {
    if (attempt > 0) {
      await new Promise((resolve) => window.setTimeout(resolve, couponClaimPollDelayMs))
    }

    const result = await getCouponClaimRequest(requestId)
    if (result.requestStatus !== 'PROCESSING') {
      return result
    }
  }

  throw new Error('领券请求仍在处理中，请稍后到“我的优惠券”查看结果。')
}
</script>

<template>
  <section class="section-block">
    <div class="page-shell">
      <SkeletonCard v-if="detailLoading" :count="2" />

      <BackendPendingState
        v-else-if="servicesStore.pendingReason"
        :description="servicesStore.pendingReason"
        feature-key="services.detail"
      />

      <EmptyState
        v-else-if="!detail"
        title="服务暂时不可用"
        description="可能已下架或数据尚未准备完成，可以先返回服务列表继续浏览。"
        action-label="返回服务列表"
        @action="router.push('/services')"
      />

      <div v-else class="grid gap-6 xl:grid-cols-[1.2fr_0.95fr_360px]">
        <div class="space-y-5">
          <div class="surface-card overflow-hidden">
            <div class="grid gap-3 p-3 sm:grid-cols-[1.4fr_0.6fr]">
              <div
                class="aspect-[4/3] rounded-[28px] p-6"
                :class="galleryClass(detail.gallery[0])"
                :style="galleryStyle(detail.gallery[0])"
              >
                <span class="tag-chip bg-white/85">{{ detail.highlight }}</span>
              </div>
              <div class="grid gap-3">
                <div
                  v-for="(item, index) in detail.gallery.slice(1)"
                  :key="`${item}-${index}`"
                  class="rounded-[26px]"
                  :class="galleryClass(item)"
                  :style="galleryStyle(item)"
                />
              </div>
            </div>
          </div>

          <div class="surface-card p-6">
            <span class="eyebrow">{{ detail.categoryName }}</span>
            <h1 class="mt-4 text-4xl font-semibold text-[color:var(--ink)]">{{ detail.name }}</h1>
            <p class="mt-4 text-base leading-8 text-[color:var(--copy)]">{{ detail.description }}</p>

            <div class="mt-6 grid gap-4 sm:grid-cols-3">
              <article class="rounded-[24px] border border-[color:var(--line)] bg-[color:var(--surface-muted)] p-4">
                <p class="text-sm text-[color:var(--copy)]">价格</p>
                <p class="mt-2 text-2xl font-semibold text-[color:var(--ink)]">{{ formatCurrency(detail.price) }}</p>
              </article>
              <article class="rounded-[24px] border border-[color:var(--line)] bg-[color:var(--surface-muted)] p-4">
                <p class="text-sm text-[color:var(--copy)]">时长</p>
                <p class="mt-2 text-2xl font-semibold text-[color:var(--ink)]">{{ formatDuration(detail.durationMinutes) }}</p>
              </article>
              <article class="rounded-[24px] border border-[color:var(--line)] bg-[color:var(--surface-muted)] p-4">
                <p class="text-sm text-[color:var(--copy)]">服务方式</p>
                <p class="mt-2 text-2xl font-semibold text-[color:var(--ink)]">
                  {{ detail.supportsHomeService ? '到店 / 上门' : '到店' }}
                </p>
              </article>
            </div>

            <div class="mt-8 grid gap-6 lg:grid-cols-2">
              <article>
                <h2 class="text-lg font-semibold text-[color:var(--ink)]">适合人群</h2>
                <ul class="mt-4 space-y-3 text-sm leading-7 text-[color:var(--copy)]">
                  <li v-for="item in detail.idealFor" :key="item">• {{ item }}</li>
                </ul>
              </article>
              <article>
                <h2 class="text-lg font-semibold text-[color:var(--ink)]">服务流程</h2>
                <ol class="mt-4 space-y-3 text-sm leading-7 text-[color:var(--copy)]">
                  <li v-for="(item, index) in detail.processSteps" :key="item">{{ index + 1 }}. {{ item }}</li>
                </ol>
              </article>
            </div>
          </div>
        </div>

        <div class="space-y-5">
          <article class="surface-card p-6">
            <div class="flex items-start justify-between gap-3">
              <div>
                <p class="text-sm font-semibold uppercase tracking-[0.2em] text-[color:var(--brand-deep)]">商家信息</p>
                <h2 class="mt-3 text-2xl font-semibold text-[color:var(--ink)]">{{ detail.merchant.name }}</h2>
              </div>
              <div class="rounded-full bg-[color:var(--surface-muted)] px-4 py-2 text-sm font-semibold text-[color:var(--brand-deep)]">
                {{ detail.merchant.distanceLabel }}
              </div>
            </div>

            <div class="mt-5 space-y-3 text-sm text-[color:var(--copy)]">
              <p class="flex items-center gap-2"><el-icon><Star /></el-icon>{{ detail.merchant.rating.toFixed(1) }} 分 · {{ detail.merchant.reviewCount }} 条评价</p>
              <p class="flex items-center gap-2"><el-icon><Place /></el-icon>{{ detail.merchant.address }}</p>
              <p class="flex items-center gap-2"><el-icon><Calendar /></el-icon>{{ detail.merchant.openHours }}</p>
              <p class="flex items-center gap-2"><el-icon><Phone /></el-icon>{{ detail.merchant.phone }}</p>
            </div>

            <div class="mt-5 flex flex-wrap gap-2">
              <span v-for="item in detail.merchant.specialties" :key="item" class="tag-chip">{{ item }}</span>
            </div>

            <p class="mt-5 text-sm leading-7 text-[color:var(--copy)]">{{ detail.merchant.shortBio }}</p>

            <div class="mt-6 grid gap-3">
              <RouterLink class="secondary-button justify-center" to="/ai-style">
                不确定适合什么发型？先做 AI 测脸型
              </RouterLink>
              <button class="primary-button justify-center" type="button" @click="goChat">
                咨询商家
              </button>
            </div>
          </article>

          <article class="surface-card p-6">
            <div class="flex items-start justify-between gap-3">
              <div>
                <h2 class="text-lg font-semibold text-[color:var(--ink)]">店铺优惠券</h2>
                <p class="mt-1 text-sm text-[color:var(--copy)]">先看可领优惠，再决定要不要直接下单。</p>
              </div>
              <span class="rounded-full bg-[color:var(--surface-muted)] px-4 py-2 text-sm font-semibold text-[color:var(--brand-deep)]">
                {{ availableCoupons.length }} 张可领
              </span>
            </div>

            <div v-if="couponLoading" class="mt-5 grid gap-3">
              <div
                v-for="item in 2"
                :key="item"
                class="h-32 animate-pulse rounded-[24px] bg-[color:var(--surface-muted)]"
              />
            </div>

            <p
              v-else-if="couponErrorMessage"
              class="mt-5 rounded-[24px] border border-[rgba(220,38,38,0.14)] bg-[rgba(220,38,38,0.06)] px-4 py-3 text-sm leading-7 text-[color:var(--copy)]"
            >
              {{ couponErrorMessage }}
            </p>

            <div v-else-if="availableCoupons.length" class="mt-5 grid gap-3">
              <article
                v-for="coupon in availableCoupons"
                :key="coupon.templateId"
                class="rounded-[24px] border border-[color:var(--line)] bg-white/75 p-4"
              >
                <div class="flex flex-col gap-4 md:flex-row md:items-start md:justify-between">
                  <div>
                    <p class="text-sm text-[color:var(--copy)]">{{ couponStockText(coupon) }}</p>
                    <h3 class="mt-2 text-xl font-semibold text-[color:var(--ink)]">{{ coupon.title }}</h3>
                    <p class="mt-3 text-lg font-semibold text-[color:var(--brand-deep)]">{{ couponDiscountText(coupon) }}</p>
                  </div>

                  <button
                    class="primary-button justify-center px-4 py-2 text-sm"
                    type="button"
                    :disabled="isCouponActionDisabled(coupon)"
                    @click="handleCouponAction(coupon)"
                  >
                    {{ couponActionLabel(coupon) }}
                  </button>
                </div>

                <div class="mt-4 grid gap-2 text-sm text-[color:var(--copy)]">
                  <p>有效期：{{ couponValidityText(coupon) }}</p>
                  <p>限领：每人 {{ Math.max(1, coupon.receiveLimitPerUser) }} 张</p>
                  <p>发放：{{ couponIssueModeText(coupon) }}</p>
                </div>
              </article>
            </div>

            <p v-else class="mt-5 text-sm leading-7 text-[color:var(--copy)]">
              当前店铺暂未配置可领取优惠券，先看看服务详情和预约时段也不错。
            </p>
          </article>

          <article class="surface-card p-6">
            <div class="flex items-start justify-between gap-3">
              <div>
                <h2 class="text-lg font-semibold text-[color:var(--ink)]">用户评价</h2>
                <p v-if="reviewStat" class="mt-1 text-sm text-[color:var(--copy)]">
                  平均 {{ reviewStat.avgScore.toFixed(1) }} 星 · {{ reviewStat.reviewCount }} 条评价 · {{ reviewStat.mediaReviewCount }} 条有图
                </p>
              </div>
            </div>
            <div v-if="reviews.length" class="mt-5 space-y-4">
              <article
                v-for="review in reviews"
                :key="review.id"
                class="rounded-[24px] border border-[color:var(--line)] bg-white/75 p-4"
              >
                <div class="flex items-start justify-between gap-3">
                  <div>
                    <p class="font-semibold text-[color:var(--ink)]">{{ review.title }}</p>
                    <p class="mt-1 text-sm text-[color:var(--copy)]">{{ review.userName }} · {{ review.createdAt }}</p>
                  </div>
                  <span class="tag-chip">{{ review.rating.toFixed(1) }} 分</span>
                </div>
                <p class="mt-3 text-sm leading-7 text-[color:var(--copy)]">{{ review.content }}</p>
                <div v-if="review.mediaUrls?.length" class="mt-3 flex flex-wrap gap-2">
                  <img v-for="url in review.mediaUrls" :key="url" :src="url" alt="评价图片" class="h-16 w-16 rounded-2xl object-cover">
                </div>
                <p v-if="review.replyContent" class="mt-3 rounded-2xl bg-[color:var(--surface-muted)] p-3 text-sm text-[color:var(--copy)]">
                  商家回复：{{ review.replyContent }}
                </p>
              </article>
            </div>
            <p v-else class="mt-5 text-sm leading-7 text-[color:var(--copy)]">
              暂无用户评价。订单完成后，用户评价会在这里展示。
            </p>
          </article>

          <article class="surface-card p-6">
            <h2 class="text-lg font-semibold text-[color:var(--ink)]">作品集</h2>
            <div v-if="portfolio.length" class="mt-5 grid gap-4 sm:grid-cols-2">
              <article v-for="item in portfolio" :key="item.id" class="rounded-[24px] border border-[color:var(--line)] p-3">
                <div class="aspect-square rounded-[20px] bg-gradient-to-br" :class="item.imageGradient" />
                <div class="pt-3">
                  <p class="font-semibold text-[color:var(--ink)]">{{ item.title }}</p>
                  <p class="mt-1 text-sm text-[color:var(--copy)]">{{ item.note }}</p>
                  <span class="tag-chip mt-3">{{ item.styleTag }}</span>
                </div>
              </article>
            </div>
            <p v-else class="mt-5 text-sm leading-7 text-[color:var(--copy)]">
              作品集接口正在联调中，后续会展示真实发型案例。
            </p>
          </article>
        </div>

        <div class="space-y-4">
          <article
            v-if="!authStore.isAuthenticated"
            class="surface-card p-5 text-sm leading-7 text-[color:var(--copy)]"
          >
            现在可以先看服务详情、作品集和可预约时段。
            <span class="font-semibold text-[color:var(--brand-deep)]">真正提交预约或咨询商家时，系统会引导你先登录或注册。</span>
          </article>

          <BookingPanel
            :service="detail"
            :draft="draft"
            :available-slots="availableSlots"
            @submit="goCheckout"
            @update:date="updateDate"
            @update:time="updateField('time', $event)"
            @update:delivery-mode="updateField('deliveryMode', $event)"
            @update:address="updateField('address', $event)"
            @update:note="updateField('note', $event)"
          />
        </div>
      </div>
    </div>
  </section>
</template>
