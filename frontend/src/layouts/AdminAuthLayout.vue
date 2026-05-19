<script setup lang="ts">
import { RouterLink, RouterView } from 'vue-router'
</script>

<template>
  <div class="relative min-h-screen overflow-hidden bg-[linear-gradient(180deg,#f2f6fb_0%,#edf2f9_58%,#e7edf6_100%)]">
    <div class="pointer-events-none absolute inset-0">
      <div class="absolute -left-20 top-14 h-64 w-64 rounded-full bg-[rgba(30,64,175,0.12)] blur-3xl" />
      <div class="absolute right-0 top-0 h-72 w-72 rounded-full bg-[rgba(15,23,42,0.1)] blur-3xl" />
      <div class="absolute bottom-0 left-1/2 h-72 w-72 -translate-x-1/2 rounded-full bg-[rgba(37,99,235,0.08)] blur-3xl" />
    </div>

    <div class="relative z-10 page-shell flex min-h-screen flex-col py-6 sm:py-8">
      <div class="flex items-center justify-between">
        <RouterLink class="flex items-center gap-3" to="/admin/login">
          <div class="flex h-11 w-11 items-center justify-center rounded-2xl bg-[linear-gradient(135deg,#1d4ed8_0%,#1e3a8a_100%)] text-sm font-bold text-white">
            AD
          </div>
          <div>
            <p class="text-sm font-semibold tracking-[0.22em] text-[#1e3a8a]">ADMIN CONSOLE</p>
            <p class="text-xs text-slate-600">管理端独立认证</p>
          </div>
        </RouterLink>

        <RouterLink class="secondary-button" to="/">返回用户首页</RouterLink>
      </div>

      <main class="flex flex-1 items-center py-8 sm:py-10">
        <RouterView />
      </main>
    </div>
  </div>
</template>
