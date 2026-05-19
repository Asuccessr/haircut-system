<script setup lang="ts">
import { Calendar, MagicStick, Promotion, TrendCharts } from '@element-plus/icons-vue'
import { storeToRefs } from 'pinia'
import { computed, onMounted, reactive } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useHead } from '@unhead/vue'

import CouponCard from '@/components/business/CouponCard.vue'
import MerchantCard from '@/components/business/MerchantCard.vue'
import ServiceCard from '@/components/business/ServiceCard.vue'
import BackendPendingState from '@/components/common/BackendPendingState.vue'
import SearchBar from '@/components/common/SearchBar.vue'
import SkeletonCard from '@/components/common/SkeletonCard.vue'
import { useServicesStore } from '@/stores/services'
import { todayIso } from '@/utils/date'
import { buildServiceQuery } from '@/utils/query'

const router = useRouter()
const servicesStore = useServicesStore()
const { home, categories, loading } = storeToRefs(servicesStore)

const search = reactive({
  keyword: '',
  category: '',
  date: todayIso(),
  homeService: false,
})

const displayedPopularSearches = computed(() => (home.value?.popularSearches ?? []).slice(0, 4))
const featuredCategories = computed(() => (home.value?.categories ?? []).slice(0, 3))

useHead({
  title: 'HairCutView | 精选理发预约与 AI 风格灵感',
  meta: [
    {
      name: 'description',
      content: '从首页搜索、服务浏览到在线预约与商家咨询，HairCutView 将理发服务决策链路压缩成一步到位。',
    },
    {
      property: 'og:title',
      content: 'HairCutView | AI 理发预约平台',
    },
    {
      property: 'og:description',
      content: '精选商家、上门服务、优惠券与 AI 风格灵感入口，一站式完成理发预约。',
    },
  ],
})

onMounted(async () => {
  await servicesStore.loadHome()
})

function submitSearch() {
  router.push({
    path: '/services',
    query: buildServiceQuery({
      keyword: search.keyword,
      category: search.category,
      homeService: search.homeService,
      page: 1,
    }),
  })
}

function applyPopularSearch(keyword: string) {
  search.keyword = keyword
  submitSearch()
}
</script>

<template>
  <section class="section-block">
    <div class="page-shell grid gap-8 lg:grid-cols-[1.15fr_0.85fr] lg:items-center">
      <div class="space-y-6">
        <span class="eyebrow">AI 理发预约平台</span>
        <div class="space-y-4">
          <h1 class="heading-display text-5xl leading-none text-[color:var(--ink)] sm:text-6xl">
            找到适合你的发型，
            <br>
            也找到合适的发型师
          </h1>
          <p class="max-w-2xl text-lg leading-8 text-[color:var(--copy)]">
            支持到店与上门服务，把精选服务、真实评价、优惠券和 AI 发型灵感入口放进同一条顺滑预约链路。
          </p>
        </div>

        <div class="flex flex-wrap gap-3">
          <RouterLink class="primary-button" to="/services">立即浏览服务</RouterLink>
          <RouterLink class="secondary-button" to="/ai-style">先试试 AI 发型灵感</RouterLink>
        </div>

        <div class="grid gap-4 sm:grid-cols-3">
          <article
            v-for="item in home?.heroStats ?? []"
            :key="item.label"
            class="rounded-[24px] border border-[color:var(--line)] bg-white/75 px-5 py-4"
          >
            <p class="text-sm text-[color:var(--copy)]">{{ item.label }}</p>
            <p class="mt-2 text-2xl font-semibold text-[color:var(--ink)]">{{ item.value }}</p>
          </article>
        </div>
      </div>

      <div class="surface-card overflow-hidden p-6">
        <div class="rounded-[30px] bg-[linear-gradient(135deg,#1f2937_0%,#8c5a2b_46%,#f3d8b6_100%)] p-6 text-white">
          <div class="grid gap-4 sm:grid-cols-2">
            <div class="rounded-[26px] bg-white/10 p-5 backdrop-blur">
              <p class="text-xs font-semibold uppercase tracking-[0.22em] text-white/70">Style Match</p>
              <p class="mt-3 text-xl font-semibold">轻法式层次剪</p>
              <p class="mt-2 text-sm leading-7 text-white/80">适合通勤与日常出片，搭配冷棕色系更显轮廓干净。</p>
            </div>
            <div class="rounded-[26px] bg-[rgba(255,255,255,0.88)] p-5 text-[color:var(--ink)]">
              <p class="text-xs font-semibold uppercase tracking-[0.22em] text-[color:var(--brand-deep)]">Quick Insight</p>
              <p class="mt-3 text-lg font-semibold">本周高频需求</p>
              <ul class="mt-3 space-y-3 text-sm leading-7 text-[color:var(--copy)]">
                <li class="flex items-center gap-2"><el-icon><TrendCharts /></el-icon>显白发色与层次剪组合热度上升</li>
                <li class="flex items-center gap-2"><el-icon><Calendar /></el-icon>晚间 19:00 - 21:00 是最高预约时段</li>
                <li class="flex items-center gap-2"><el-icon><Promotion /></el-icon>新客券会在结算页自动带出</li>
              </ul>
            </div>
          </div>
        </div>
      </div>
    </div>
  </section>

  <section class="page-shell">
    <SearchBar
      :categories="categories"
      :keyword="search.keyword"
      :category="search.category"
      :date="search.date"
      :home-service="search.homeService"
      submit-label="立即预约"
      @submit="submitSearch"
      @update:keyword="search.keyword = $event"
      @update:category="search.category = $event"
      @update:date="search.date = $event"
      @update:home-service="search.homeService = $event"
    />
  </section>

  <section v-if="servicesStore.pendingReason" class="page-shell">
    <BackendPendingState
      :description="servicesStore.pendingReason"
      feature-key="home.index"
    />
  </section>

  <section class="section-block">
    <div class="page-shell grid gap-6 lg:grid-cols-[0.75fr_1.25fr]">
      <article class="surface-card p-6">
        <div class="flex items-center justify-between gap-3">
          <div>
            <p class="text-sm font-semibold uppercase tracking-[0.2em] text-[color:var(--brand-deep)]">热门搜索</p>
            <p class="mt-2 text-sm text-[color:var(--copy)]">保留最常用的入口，让首页更利落，也更方便直接进入服务列表。</p>
          </div>
          <RouterLink class="soft-link text-sm font-semibold" to="/services">查看全部服务</RouterLink>
        </div>

        <div class="mt-5 flex flex-wrap gap-3">
          <button
            v-for="item in displayedPopularSearches"
            :key="item"
            type="button"
            data-testid="popular-search-chip"
            class="rounded-full border border-[color:var(--line)] bg-white px-4 py-2 text-sm font-medium text-[color:var(--ink)] transition hover:border-[color:var(--brand)]"
            @click="applyPopularSearch(item)"
          >
            {{ item }}
          </button>
        </div>

        <div class="mt-8">
          <div class="flex items-center justify-between gap-3">
            <p class="text-sm font-semibold uppercase tracking-[0.18em] text-[color:var(--brand-deep)]">精选分类</p>
            <RouterLink
              class="text-sm font-medium text-[color:var(--copy)] transition hover:text-[color:var(--brand-deep)]"
              :to="{ path: '/services', query: buildServiceQuery({ page: 1 }) }"
            >
              更多分类
            </RouterLink>
          </div>
          <div class="mt-4 grid gap-3 sm:grid-cols-3">
            <RouterLink
              v-for="category in featuredCategories"
              :key="category.id"
              data-testid="featured-category-link"
              class="flex min-h-24 flex-col justify-between rounded-2xl border border-[color:var(--line)] bg-[color:var(--surface-muted)] px-4 py-4 transition hover:border-[color:var(--brand)] hover:bg-white"
              :to="{ path: '/services', query: buildServiceQuery({ category: category.id, page: 1 }) }"
            >
              <p class="text-lg font-semibold text-[color:var(--ink)]">{{ category.icon }} {{ category.name }}</p>
              <p class="mt-3 text-sm font-medium text-[color:var(--copy)]">直达该分类</p>
            </RouterLink>
          </div>
        </div>
      </article>

      <article class="surface-card overflow-hidden p-6">
        <div class="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <p class="text-sm font-semibold uppercase tracking-[0.2em] text-[color:var(--brand-deep)]">AI 风格入口</p>
            <h2 class="mt-2 text-3xl font-semibold text-[color:var(--ink)]">不是科技蓝实验室，而是像一位懂审美的发型顾问</h2>
          </div>
          <RouterLink class="secondary-button" to="/ai-style">查看 AI 入口</RouterLink>
        </div>
        <div class="mt-6 grid gap-4 lg:grid-cols-3">
          <article class="rounded-[26px] bg-[linear-gradient(180deg,#fff6ea_0%,#ffffff_100%)] p-5">
            <el-icon class="text-[color:var(--brand-deep)]"><MagicStick /></el-icon>
            <h3 class="mt-4 text-lg font-semibold text-[color:var(--ink)]">脸型灵感</h3>
            <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">首期展示 AI 判断与风格建议的完整路径，让用户先理解这项能力。</p>
          </article>
          <article class="rounded-[26px] bg-[linear-gradient(180deg,#fffaf4_0%,#ffffff_100%)] p-5">
            <el-icon class="text-[color:var(--brand-deep)]"><TrendCharts /></el-icon>
            <h3 class="mt-4 text-lg font-semibold text-[color:var(--ink)]">风格卡片</h3>
            <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">用生活方式语境解释适合的人群、场景和打理难度，而不是冷冰冰标签。</p>
          </article>
          <article class="rounded-[26px] bg-[linear-gradient(180deg,#fdf5ef_0%,#ffffff_100%)] p-5">
            <el-icon class="text-[color:var(--brand-deep)]"><Calendar /></el-icon>
            <h3 class="mt-4 text-lg font-semibold text-[color:var(--ink)]">一键跳转预约</h3>
            <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">结果页最终回到服务预约，确保差异化能力也服务于转化。</p>
          </article>
        </div>
      </article>
    </div>
  </section>

  <section class="section-block">
    <div class="page-shell space-y-6">
      <div class="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <p class="text-sm font-semibold uppercase tracking-[0.2em] text-[color:var(--brand-deep)]">热门服务</p>
          <h2 class="mt-2 text-3xl font-semibold text-[color:var(--ink)]">把图片、价格、时长和上门能力一次说清楚</h2>
        </div>
        <RouterLink class="soft-link text-sm font-semibold" to="/services">查看全部服务</RouterLink>
      </div>

      <SkeletonCard v-if="loading" :count="3" />
      <div v-else class="grid gap-5 md:grid-cols-2 xl:grid-cols-3">
        <ServiceCard v-for="service in home?.hotServices ?? []" :key="service.id" :service="service" />
      </div>
    </div>
  </section>

  <section class="section-block">
    <div class="page-shell space-y-6">
      <div>
        <p class="text-sm font-semibold uppercase tracking-[0.2em] text-[color:var(--brand-deep)]">热门商家</p>
        <h2 class="mt-2 text-3xl font-semibold text-[color:var(--ink)]">商家卡片优先展示评分、擅长风格与服务响应速度</h2>
      </div>
      <div class="grid gap-5 xl:grid-cols-2">
        <MerchantCard v-for="merchant in home?.featuredMerchants ?? []" :key="merchant.id" :merchant="merchant" />
      </div>
    </div>
  </section>

  <section class="section-block">
    <div class="page-shell space-y-6">
      <div class="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <p class="text-sm font-semibold uppercase tracking-[0.2em] text-[color:var(--brand-deep)]">优惠券</p>
          <h2 class="mt-2 text-3xl font-semibold text-[color:var(--ink)]">让优惠呈现得克制，但足够明确</h2>
        </div>
        <RouterLink class="soft-link text-sm font-semibold" to="/profile">进入个人中心</RouterLink>
      </div>
      <div class="flex gap-4 overflow-x-auto pb-2">
        <CouponCard v-for="coupon in home?.coupons ?? []" :key="coupon.id" :coupon="coupon" />
      </div>
    </div>
  </section>

  <section class="section-block">
    <div class="page-shell grid gap-6 lg:grid-cols-[1fr_1fr]">
      <article class="surface-card p-6">
        <p class="text-sm font-semibold uppercase tracking-[0.2em] text-[color:var(--brand-deep)]">预约流程</p>
        <div class="mt-6 space-y-4">
          <article
            v-for="(step, index) in home?.steps ?? []"
            :key="step.title"
            class="flex gap-4 rounded-[24px] border border-[color:var(--line)] bg-white/70 p-4"
          >
            <div class="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-[rgba(183,121,62,0.12)] text-sm font-semibold text-[color:var(--brand-deep)]">
              0{{ index + 1 }}
            </div>
            <div>
              <h3 class="text-lg font-semibold text-[color:var(--ink)]">{{ step.title }}</h3>
              <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">{{ step.description }}</p>
            </div>
          </article>
        </div>
      </article>

      <article class="surface-card p-6">
        <p class="text-sm font-semibold uppercase tracking-[0.2em] text-[color:var(--brand-deep)]">常见问题</p>
        <div class="mt-6 space-y-4">
          <article
            v-for="faq in home?.faqs ?? []"
            :key="faq.question"
            class="rounded-[24px] border border-[color:var(--line)] bg-white/75 p-5"
          >
            <h3 class="text-lg font-semibold text-[color:var(--ink)]">{{ faq.question }}</h3>
            <p class="mt-2 text-sm leading-7 text-[color:var(--copy)]">{{ faq.answer }}</p>
          </article>
        </div>
      </article>
    </div>
  </section>
</template>
