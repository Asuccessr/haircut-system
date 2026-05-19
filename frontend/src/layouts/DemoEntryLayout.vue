<script setup lang="ts">
import { storeToRefs } from 'pinia'
import { RouterLink, RouterView, useRoute } from 'vue-router'

import { useAppStore } from '@/stores/app'

const route = useRoute()
const appStore = useAppStore()
const { roleEntries } = storeToRefs(appStore)
</script>

<template>
  <div class="min-h-screen">
    <div class="border-b border-[color:var(--line)] bg-[rgba(183,121,62,0.08)]">
      <div class="page-shell flex flex-col gap-3 py-3 text-sm text-[color:var(--copy)] sm:flex-row sm:items-center sm:justify-between">
        <p>演示模式：用户端可先游客浏览，预约、咨询和个人中心需要先注册或登录；商家端与管理端继续保留直达体验。</p>
        <div class="flex flex-wrap gap-2">
          <RouterLink
            v-for="entry in roleEntries"
            :key="entry.to"
            :to="entry.to"
            class="rounded-full px-4 py-2 font-semibold transition"
            :class="route.path.startsWith(entry.to) && entry.to !== '/' || route.path === entry.to ? 'bg-[color:var(--brand-deep)] text-white' : 'bg-white/80 text-[color:var(--brand-deep)]'"
          >
            {{ entry.label }}
          </RouterLink>
        </div>
      </div>
    </div>

    <RouterView />
  </div>
</template>
