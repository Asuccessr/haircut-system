import 'element-plus/es/components/icon/style/css'
import 'element-plus/es/components/dialog/style/css'
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
import 'element-plus/es/components/table/style/css'
import 'element-plus/es/components/table-column/style/css'

import { createHead } from '@unhead/vue/client'
import { ElIcon, ElTable, ElTableColumn } from 'element-plus'
import { createPinia } from 'pinia'
import { createApp } from 'vue'

import App from './App.vue'
import { registerAdminUnauthorizedHandler, registerUnauthorizedHandler } from './api/client'
import { installAuthGuard } from './router/auth-guard'
import { router } from './router'
import { useAdminAuthStore } from './stores/admin-auth'
import { useAuthStore } from './stores/auth'
import './styles/main.css'

const app = createApp(App)
const pinia = createPinia()
const authStore = useAuthStore(pinia)
const adminAuthStore = useAdminAuthStore(pinia)

authStore.hydrateSession()
adminAuthStore.hydrateSession()

registerUnauthorizedHandler(() => {
  const currentPath = router.currentRoute.value.fullPath
  authStore.logout()
  if (router.currentRoute.value.path !== '/login') {
    authStore.captureRedirect(currentPath)
    router.push({
      path: '/login',
      query: {
        redirect: currentPath,
        reason: 'expired',
      },
    })
  }
})

registerAdminUnauthorizedHandler(() => {
  const currentPath = router.currentRoute.value.fullPath
  adminAuthStore.logout()
  if (router.currentRoute.value.path !== '/admin/login') {
    adminAuthStore.captureRedirect(currentPath)
    router.push({
      path: '/admin/login',
      query: {
        redirect: currentPath,
        reason: 'expired',
      },
    })
  }
})

installAuthGuard(router, pinia)

app.use(pinia)
app.use(createHead())
app.use(router)
app.component(ElIcon.name!, ElIcon)
app.component(ElTable.name!, ElTable)
app.component(ElTableColumn.name!, ElTableColumn)

app.mount('#app')
