import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

const routes: RouteRecordRaw[] = [
  { path: '/', name: 'home', component: () => import('../views/HomeView.vue') },
  { path: '/login', name: 'login', component: () => import('../views/LoginView.vue') },
  { path: '/register', name: 'register', component: () => import('../views/RegisterView.vue') },
  { path: '/chat/love/sync', name: 'love-sync', component: () => import('../views/LoveSyncView.vue') },
  { path: '/chat/love/sse', name: 'love-sse', component: () => import('../views/LoveSseView.vue') },
  { path: '/chat/manus', name: 'manus', component: () => import('../views/ManusView.vue') },
  { path: '/tools', name: 'tools', component: () => import('../views/ToolsView.vue') },
  { path: '/health', name: 'health', component: () => import('../views/HealthView.vue') },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

export default router
