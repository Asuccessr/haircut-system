<script setup lang="ts">
import { storeToRefs } from 'pinia'
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import CouponCard from '@/components/business/CouponCard.vue'
import BackendPendingState from '@/components/common/BackendPendingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { useProfileStore } from '@/stores/profile'
import { formatCurrency } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const profileStore = useProfileStore()
const { profile, orders, coupons, aiRecords, appointments } = storeToRefs(profileStore)

const tabs = [
  { label: '个人资料', value: 'overview' },
  { label: '我的订单', value: 'orders' },
  { label: '优惠券', value: 'coupons' },
  { label: 'AI 记录', value: 'ai' },
  { label: '预约记录', value: 'appointments' },
]

const activeTab = computed(() => (route.query.tab as string) || 'overview')

onMounted(async () => {
  await profileStore.loadProfile()
})

function switchTab(tab: string) {
  router.push({
    path: '/profile',
    query: {
      tab,
    },
  })
}
</script>

<template>
  <section class="section-block">
    <div class="page-shell space-y-6">
      <BackendPendingState
        v-if="profileStore.pendingReason"
        :description="profileStore.pendingReason"
        feature-key="profile.base"
      />

      <article v-if="profile" class="surface-card p-6">
        <div class="grid gap-6 lg:grid-cols-[0.9fr_1.1fr]">
          <div class="rounded-[28px] bg-[linear-gradient(135deg,#1f2937_0%,#8c5a2b_45%,#f1ddc4_100%)] p-6 text-white">
            <div class="flex items-center gap-4">
              <div class="flex h-16 w-16 items-center justify-center rounded-full bg-white/15 text-xl font-semibold">
                {{ profile.avatarText }}
              </div>
              <div>
                <h1 class="text-3xl font-semibold">{{ profile.nickname }}</h1>
                <p class="mt-1 text-sm text-white/80">{{ profile.level }} · {{ profile.city }}</p>
              </div>
            </div>
            <p class="mt-5 max-w-xl text-sm leading-7 text-white/85">{{ profile.introduction }}</p>
          </div>

          <div class="grid gap-4 sm:grid-cols-3">
            <article class="rounded-[24px] border border-[color:var(--line)] bg-[color:var(--surface-muted)] p-4">
              <p class="text-sm text-[color:var(--copy)]">累计订单</p>
              <p class="mt-2 text-2xl font-semibold text-[color:var(--ink)]">{{ orders.length }}</p>
            </article>
            <article class="rounded-[24px] border border-[color:var(--line)] bg-[color:var(--surface-muted)] p-4">
              <p class="text-sm text-[color:var(--copy)]">可用优惠券</p>
              <p class="mt-2 text-2xl font-semibold text-[color:var(--ink)]">{{ coupons.length }}</p>
            </article>
            <article class="rounded-[24px] border border-[color:var(--line)] bg-[color:var(--surface-muted)] p-4">
              <p class="text-sm text-[color:var(--copy)]">AI 记录</p>
              <p class="mt-2 text-2xl font-semibold text-[color:var(--ink)]">{{ aiRecords.length }}</p>
            </article>
          </div>
        </div>

        <div class="mt-6 flex flex-wrap gap-2">
          <button
            v-for="tab in tabs"
            :key="tab.value"
            type="button"
            class="rounded-full border px-4 py-2 text-sm font-semibold"
            :class="activeTab === tab.value ? 'border-[color:var(--brand)] text-[color:var(--brand-deep)]' : 'border-[color:var(--line)] text-[color:var(--copy)]'"
            @click="switchTab(tab.value)"
          >
            {{ tab.label }}
          </button>
        </div>
      </article>

      <article v-if="profile && activeTab === 'overview'" class="surface-card p-6">
        <h2 class="text-xl font-semibold text-[color:var(--ink)]">风格偏好与常用地址</h2>
        <div class="mt-5 grid gap-6 lg:grid-cols-2">
          <div>
            <p class="text-sm font-semibold text-[color:var(--ink)]">常用风格</p>
            <div class="mt-3 flex flex-wrap gap-2">
              <span v-for="style in profile.preferredStyles" :key="style" class="tag-chip">{{ style }}</span>
            </div>
          </div>
          <div>
            <p class="text-sm font-semibold text-[color:var(--ink)]">常用地址</p>
            <div class="mt-3 space-y-3">
              <article
                v-for="item in profile.addresses"
                :key="item.id"
                class="rounded-[24px] border border-[color:var(--line)] bg-[color:var(--surface-muted)] p-4"
              >
                <div class="flex items-center justify-between">
                  <p class="font-semibold text-[color:var(--ink)]">{{ item.label }}</p>
                  <span v-if="item.isDefault" class="tag-chip">默认</span>
                </div>
                <p class="mt-2 text-sm text-[color:var(--copy)]">{{ item.contactName }} · {{ item.phone }}</p>
                <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">{{ item.address }}</p>
              </article>
            </div>
          </div>
        </div>
      </article>

      <article v-if="activeTab === 'orders'" class="surface-card p-6">
        <h2 class="text-xl font-semibold text-[color:var(--ink)]">我的订单</h2>
        <div class="mt-5 space-y-3">
          <article
            v-for="order in orders"
            :key="order.id"
            class="rounded-[24px] border border-[color:var(--line)] bg-white/80 p-4"
          >
            <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
              <div>
                <p class="font-semibold text-[color:var(--ink)]">{{ order.serviceName }}</p>
                <p class="mt-1 text-sm text-[color:var(--copy)]">{{ order.merchantName }} · {{ order.date }} {{ order.time }}</p>
              </div>
              <div class="text-right">
                <span class="tag-chip">{{ order.status }}</span>
                <p class="mt-2 text-lg font-semibold text-[color:var(--ink)]">{{ formatCurrency(order.payableAmount) }}</p>
              </div>
            </div>
          </article>
        </div>
      </article>

      <article v-if="activeTab === 'coupons'" class="space-y-4">
        <div class="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          <CouponCard v-for="coupon in coupons" :key="coupon.id" :coupon="coupon" />
        </div>
      </article>

      <article v-if="activeTab === 'ai'" class="surface-card p-6">
        <h2 class="text-xl font-semibold text-[color:var(--ink)]">我的 AI 记录</h2>
        <div class="mt-5 space-y-3">
          <article
            v-for="record in aiRecords"
            :key="record.id"
            class="rounded-[24px] border border-[color:var(--line)] bg-white/80 p-4"
          >
            <p class="font-semibold text-[color:var(--ink)]">{{ record.recommendedStyle }} · {{ record.recommendedColor }}</p>
            <p class="mt-2 text-sm text-[color:var(--copy)]">脸型判断：{{ record.faceShape }}</p>
            <p class="mt-1 text-sm text-[color:var(--copy)]">记录时间：{{ record.createdAt }}</p>
          </article>
        </div>
      </article>

      <article v-if="activeTab === 'appointments'" class="surface-card p-6">
        <h2 class="text-xl font-semibold text-[color:var(--ink)]">预约记录</h2>
        <div v-if="appointments.length" class="mt-5 space-y-3">
          <article
            v-for="item in appointments"
            :key="item.id"
            class="rounded-[24px] border border-[color:var(--line)] bg-white/80 p-4"
          >
            <p class="font-semibold text-[color:var(--ink)]">{{ item.serviceName }}</p>
            <p class="mt-2 text-sm text-[color:var(--copy)]">{{ item.merchantName }} · {{ item.scheduledAt }}</p>
            <span class="tag-chip mt-3">{{ item.status }}</span>
          </article>
        </div>
        <EmptyState
          v-else
          title="还没有预约记录"
          description="预约成功后会在这里集中展示。"
        />
      </article>
    </div>
  </section>
</template>
