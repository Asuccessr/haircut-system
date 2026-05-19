<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import EmptyState from '@/components/common/EmptyState.vue'
import BackendPendingState from '@/components/common/BackendPendingState.vue'
import SearchBar from '@/components/common/SearchBar.vue'
import SkeletonCard from '@/components/common/SkeletonCard.vue'
import ServiceCard from '@/components/business/ServiceCard.vue'
import { useServicesStore } from '@/stores/services'
import { buildServiceQuery, parseServiceQuery } from '@/utils/query'

const route = useRoute()
const router = useRouter()
const servicesStore = useServicesStore()

const searchForm = reactive({
  keyword: '',
  category: '',
  homeService: false,
})

const mobileFiltersOpen = ref(false)

const sortOptions = [
  { label: '热门优先', value: 'popular' },
  { label: '评分优先', value: 'rating' },
  { label: '价格从低到高', value: 'price_asc' },
  { label: '价格从高到低', value: 'price_desc' },
]

const totalPages = computed(() =>
  Math.max(1, Math.ceil(servicesStore.result.total / servicesStore.result.pageSize)),
)

function pushQuery(next: Partial<ReturnType<typeof parseServiceQuery>>) {
  const current = parseServiceQuery(route.query)
  router.push({
    path: '/services',
    query: buildServiceQuery({
      ...current,
      ...next,
      page: next.page ?? 1,
    }),
  })
}

watch(
  () => route.query,
  async (query) => {
    const parsed = parseServiceQuery(query)
    searchForm.keyword = parsed.keyword ?? ''
    searchForm.category = parsed.category ?? ''
    searchForm.homeService = Boolean(parsed.homeService)
    servicesStore.syncQuery(parsed)
    if (servicesStore.categories.length === 0) {
      await servicesStore.loadCategories()
    }
    await servicesStore.loadServices(parsed)
  },
  { immediate: true },
)

onMounted(async () => {
  if (servicesStore.categories.length === 0) {
    await servicesStore.loadCategories()
  }
})
</script>

<template>
  <section class="section-block">
    <div class="page-shell space-y-6">
      <div class="space-y-3">
        <span class="eyebrow">服务列表</span>
        <h1 class="text-4xl font-semibold text-[color:var(--ink)]">筛选、比较、确认，尽量不让用户多想一步</h1>
        <p class="max-w-3xl text-base leading-8 text-[color:var(--copy)]">
          列表页围绕“找到合适服务”展开，筛选条件直接映射到 URL，刷新后也能保留当前选择。
        </p>
      </div>

      <SearchBar
        :categories="servicesStore.categories"
        :keyword="searchForm.keyword"
        :category="searchForm.category"
        :home-service="searchForm.homeService"
        compact
        :show-date="false"
        submit-label="筛选服务"
        @submit="
          pushQuery({
            keyword: searchForm.keyword,
            category: searchForm.category,
            homeService: searchForm.homeService,
          })
        "
        @update:keyword="searchForm.keyword = $event"
        @update:category="searchForm.category = $event"
        @update:home-service="searchForm.homeService = $event"
      />

      <div class="grid gap-6 lg:grid-cols-[280px_minmax(0,1fr)]">
        <aside class="hidden h-fit space-y-4 lg:block">
          <article class="surface-card p-5">
            <h2 class="text-lg font-semibold text-[color:var(--ink)]">筛选器</h2>
            <label class="mt-5 block">
              <span class="app-label">排序方式</span>
              <select
                :value="servicesStore.query.sort"
                class="app-select"
                @change="pushQuery({ sort: ($event.target as HTMLSelectElement).value as never })"
              >
                <option v-for="option in sortOptions" :key="option.value" :value="option.value">
                  {{ option.label }}
                </option>
              </select>
            </label>

            <div class="mt-5">
              <span class="app-label">服务分类</span>
              <div class="flex flex-wrap gap-2">
                <button
                  type="button"
                  class="rounded-full border px-3 py-2 text-sm font-medium"
                  :class="!servicesStore.query.category ? 'border-[color:var(--brand)] text-[color:var(--brand-deep)]' : 'border-[color:var(--line)] text-[color:var(--copy)]'"
                  @click="pushQuery({ category: '' })"
                >
                  全部
                </button>
                <button
                  v-for="category in servicesStore.categories"
                  :key="category.id"
                  type="button"
                  class="rounded-full border px-3 py-2 text-sm font-medium"
                  :class="servicesStore.query.category === category.id ? 'border-[color:var(--brand)] text-[color:var(--brand-deep)]' : 'border-[color:var(--line)] text-[color:var(--copy)]'"
                  @click="pushQuery({ category: category.id })"
                >
                  {{ category.name }}
                </button>
              </div>
            </div>

            <label class="mt-5 flex items-center justify-between rounded-2xl border border-[color:var(--line)] bg-[color:var(--surface-muted)] px-4 py-3">
              <span>
                <span class="block text-sm font-semibold text-[color:var(--ink)]">仅看支持上门</span>
                <span class="mt-1 block text-xs text-[color:var(--copy)]">适合节奏紧凑的预约需求</span>
              </span>
              <input
                :checked="servicesStore.query.homeService"
                class="h-5 w-5 accent-[color:var(--brand)]"
                type="checkbox"
                @change="pushQuery({ homeService: ($event.target as HTMLInputElement).checked })"
              >
            </label>
          </article>
        </aside>

        <div class="space-y-5">
          <div class="flex flex-wrap items-center justify-between gap-3">
            <div>
              <p class="text-sm text-[color:var(--copy)]">共 {{ servicesStore.result.total }} 个服务</p>
              <p class="mt-1 text-lg font-semibold text-[color:var(--ink)]">当前筛选已同步到 URL，可直接分享或刷新继续浏览</p>
            </div>
            <button class="secondary-button lg:hidden" type="button" @click="mobileFiltersOpen = true">
              打开筛选
            </button>
          </div>

          <BackendPendingState
            v-if="servicesStore.pendingReason"
            :description="servicesStore.pendingReason"
            feature-key="services.list"
          />

          <SkeletonCard v-else-if="servicesStore.loading" :count="6" />

          <EmptyState
            v-else-if="servicesStore.result.items.length === 0"
            title="没有找到符合条件的服务"
            description="可以清空关键词、关闭上门筛选，或切换到其他分类重新查看。"
            action-label="清空筛选"
            @action="pushQuery({ keyword: '', category: '', homeService: false, merchantId: '' })"
          />

          <div v-else class="grid gap-5 md:grid-cols-2 xl:grid-cols-3">
            <ServiceCard v-for="service in servicesStore.result.items" :key="service.id" :service="service" />
          </div>

          <div class="flex items-center justify-center gap-3">
            <button
              type="button"
              class="secondary-button"
              :disabled="servicesStore.result.page <= 1"
              @click="pushQuery({ page: servicesStore.result.page - 1 })"
            >
              上一页
            </button>
            <span class="text-sm font-medium text-[color:var(--copy)]">
              第 {{ servicesStore.result.page }} / {{ totalPages }} 页
            </span>
            <button
              type="button"
              class="secondary-button"
              :disabled="servicesStore.result.page >= totalPages"
              @click="pushQuery({ page: servicesStore.result.page + 1 })"
            >
              下一页
            </button>
          </div>
        </div>
      </div>
    </div>

    <div
      v-if="mobileFiltersOpen"
      class="fixed inset-0 z-50 flex items-end bg-black/30 p-4 lg:hidden"
      @click.self="mobileFiltersOpen = false"
    >
      <div class="surface-card w-full rounded-[32px] p-5">
        <div class="flex items-center justify-between">
          <h2 class="text-lg font-semibold text-[color:var(--ink)]">移动端筛选</h2>
          <button type="button" class="text-sm text-[color:var(--copy)]" @click="mobileFiltersOpen = false">
            关闭
          </button>
        </div>
        <label class="mt-5 block">
          <span class="app-label">排序方式</span>
          <select
            :value="servicesStore.query.sort"
            class="app-select"
            @change="pushQuery({ sort: ($event.target as HTMLSelectElement).value as never })"
          >
            <option v-for="option in sortOptions" :key="option.value" :value="option.value">
              {{ option.label }}
            </option>
          </select>
        </label>
        <label class="mt-5 flex items-center justify-between rounded-2xl border border-[color:var(--line)] bg-[color:var(--surface-muted)] px-4 py-3">
          <span class="text-sm font-semibold text-[color:var(--ink)]">仅看支持上门</span>
          <input
            :checked="servicesStore.query.homeService"
            class="h-5 w-5 accent-[color:var(--brand)]"
            type="checkbox"
            @change="pushQuery({ homeService: ($event.target as HTMLInputElement).checked })"
          >
        </label>
      </div>
    </div>
  </section>
</template>
