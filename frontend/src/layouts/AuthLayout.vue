<script setup lang="ts">
import { RouterLink, RouterView } from 'vue-router'
</script>

<template>
  <div class="relative min-h-screen overflow-hidden bg-[linear-gradient(180deg,#fbf7f1_0%,#f7f4ef_56%,#f2ece3_100%)]">
    <div class="pointer-events-none absolute inset-0">
      <div class="absolute -left-16 top-16 h-56 w-56 rounded-full bg-[rgba(183,121,62,0.16)] blur-3xl" />
      <div class="absolute right-0 top-0 h-72 w-72 rounded-full bg-[rgba(31,41,55,0.08)] blur-3xl" />
      <div class="absolute bottom-0 left-1/3 h-64 w-64 rounded-full bg-[rgba(140,90,43,0.12)] blur-3xl" />
    </div>

    <div class="relative z-10 page-shell flex min-h-screen flex-col py-6 sm:py-8">
      <div class="flex items-center justify-between">
        <RouterLink class="flex items-center gap-3" to="/">
          <div class="flex h-11 w-11 items-center justify-center rounded-2xl bg-[linear-gradient(135deg,var(--brand)_0%,var(--brand-deep)_100%)] text-sm font-bold text-white">
            HV
          </div>
          <div>
            <p class="text-sm font-semibold tracking-[0.22em] text-[color:var(--brand-deep)]">HAIRCUTVIEW</p>
            <p class="text-xs text-[color:var(--copy)]">浏览服务后，再完成登录或注册</p>
          </div>
        </RouterLink>

        <RouterLink class="secondary-button" to="/">返回首页</RouterLink>
      </div>

      <main class="flex flex-1 items-center py-8 sm:py-10">
        <RouterView />
      </main>
    </div>
  </div>
</template>
