import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

export const useAppStore = defineStore('app', () => {
  const mobileNavOpen = ref(false)

  const roleEntries = computed(() => [
    { label: '用户端', to: '/' },
    { label: '商家端', to: '/merchant' },
    { label: '管理端', to: '/admin' },
  ])

  function toggleMobileNav(next?: boolean) {
    mobileNavOpen.value = typeof next === 'boolean' ? next : !mobileNavOpen.value
  }

  return {
    mobileNavOpen,
    roleEntries,
    toggleMobileNav,
  }
})
