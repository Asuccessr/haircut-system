import { createRouter, createWebHistory } from 'vue-router'

import PublicLayout from '@/layouts/PublicLayout.vue'
import MerchantLayout from '@/layouts/MerchantLayout.vue'
import AdminLayout from '@/layouts/AdminWorkspaceLayout.vue'
import AuthLayout from '@/layouts/AuthLayout.vue'
import AdminAuthLayout from '@/layouts/AdminAuthLayout.vue'

const HomePage = () => import('@/pages/home/HomePage.vue')
const ServicesPage = () => import('@/pages/service/ServicesPage.vue')
const ServiceDetailPage = () => import('@/pages/service/ServiceDetailPage.vue')
const AIStylePage = () => import('@/pages/ai/AIStylePage.vue')
const CheckoutPage = () => import('@/pages/checkout/CheckoutPage.vue')
const ChatPage = () => import('@/pages/chat/ChatPage.vue')
const ProfilePage = () => import('@/pages/profile/ProfileInfoPage.vue')
const MerchantJoinPage = () => import('@/pages/merchant/MerchantJoinFlowPage.vue')
const LoginPage = () => import('@/pages/auth/LoginPage.vue')
const RegisterPage = () => import('@/pages/auth/RegisterPage.vue')
const AdminLoginPage = () => import('@/pages/admin-auth/AdminLoginPage.vue')
const AdminRegisterPage = () => import('@/pages/admin-auth/AdminRegisterPage.vue')
const MerchantDashboardPage = () => import('@/pages/merchant/MerchantDashboardPage.vue')
const MerchantServicesPage = () => import('@/pages/merchant/MerchantServicesRealPage.vue')
const MerchantCouponsPage = () => import('@/pages/merchant/MerchantCouponsPage.vue')
const MerchantAppointmentsPage = () => import('@/pages/merchant/MerchantAppointmentsPage.vue')
const MerchantOrdersPage = () => import('@/pages/merchant/MerchantOrdersPage.vue')
const MerchantReviewsPage = () => import('@/pages/merchant/MerchantReviewsPage.vue')
const MerchantSchedulesPage = () => import('@/pages/merchant/MerchantSchedulesPage.vue')
const MerchantMessagesPage = () => import('@/pages/merchant/MerchantMessagesPage.vue')
const MerchantProfilePage = () => import('@/pages/merchant/MerchantProfilePage.vue')
const AdminDashboardPage = () => import('@/pages/admin/AdminDashboardPage.vue')
const AdminCouponsPage = () => import('@/pages/admin/AdminCouponsPage.vue')
const AdminUsersPage = () => import('@/pages/admin/AdminUsersPage.vue')
const AdminMerchantsPage = () => import('@/pages/admin/AdminMerchantsPage.vue')
const AdminServicesPage = () => import('@/pages/admin/AdminCatalogServicesPage.vue')
const AdminAppointmentsPage = () => import('@/pages/admin/AdminAppointmentsPage.vue')
const AdminOrdersPage = () => import('@/pages/admin/AdminOrdersPage.vue')
const AdminReviewsPage = () => import('@/pages/admin/AdminReviewsPage.vue')
const AdminSettingsPage = () => import('@/pages/admin/AdminSettingsPage.vue')

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      component: AuthLayout,
      children: [{ path: '', name: 'login', component: LoginPage }],
    },
    {
      path: '/register',
      component: AuthLayout,
      children: [{ path: '', name: 'register', component: RegisterPage }],
    },
    {
      path: '/admin/login',
      component: AdminAuthLayout,
      children: [{ path: '', name: 'admin-login', component: AdminLoginPage }],
    },
    {
      path: '/admin/register',
      component: AdminAuthLayout,
      children: [{ path: '', name: 'admin-register', component: AdminRegisterPage }],
    },
    {
      path: '/',
      component: PublicLayout,
      children: [
        {
          path: '',
          name: 'home',
          component: HomePage,
        },
        { path: 'services', name: 'services', component: ServicesPage },
        { path: 'services/:id', name: 'service-detail', component: ServiceDetailPage },
        { path: 'ai-style', name: 'ai-style', component: AIStylePage },
        { path: 'checkout', name: 'checkout', component: CheckoutPage, meta: { requiresAuth: true } },
        { path: 'chat', name: 'chat', component: ChatPage, meta: { requiresAuth: true } },
        { path: 'profile', name: 'profile', component: ProfilePage, meta: { requiresAuth: true } },
        { path: 'merchant-join', name: 'merchant-join', component: MerchantJoinPage, meta: { requiresAuth: true } },
      ],
    },
    {
      path: '/merchant',
      component: MerchantLayout,
      meta: { requiresAuth: true },
      children: [
        { path: '', name: 'merchant-dashboard', component: MerchantDashboardPage },
        { path: 'services', name: 'merchant-services', component: MerchantServicesPage },
        { path: 'coupons', name: 'merchant-coupons', component: MerchantCouponsPage },
        { path: 'appointments', name: 'merchant-appointments', component: MerchantAppointmentsPage },
        { path: 'orders', name: 'merchant-orders', component: MerchantOrdersPage },
        { path: 'reviews', name: 'merchant-reviews', component: MerchantReviewsPage },
        { path: 'schedules', name: 'merchant-schedules', component: MerchantSchedulesPage },
        { path: 'messages', name: 'merchant-messages', component: MerchantMessagesPage },
        { path: 'profile', name: 'merchant-profile', component: MerchantProfilePage },
      ],
    },
    {
      path: '/admin',
      component: AdminLayout,
      meta: { requiresAdminAuth: true },
      children: [
        { path: '', name: 'admin-dashboard', component: AdminDashboardPage },
        { path: 'coupons', name: 'admin-coupons', component: AdminCouponsPage },
        { path: 'users', name: 'admin-users', component: AdminUsersPage },
        { path: 'merchants', name: 'admin-merchants', component: AdminMerchantsPage },
        { path: 'services', name: 'admin-services', component: AdminServicesPage },
        { path: 'appointments', name: 'admin-appointments', component: AdminAppointmentsPage },
        { path: 'orders', name: 'admin-orders', component: AdminOrdersPage },
        { path: 'reviews', name: 'admin-reviews', component: AdminReviewsPage },
        { path: 'settings', name: 'admin-settings', component: AdminSettingsPage },
      ],
    },
  ],
  scrollBehavior() {
    return { top: 0 }
  },
})
