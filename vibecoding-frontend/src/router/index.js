import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    name: 'home',
    component: () => import('@/views/HomeView.vue')
  },
  {
    path: '/result',
    name: 'result',
    component: () => import('@/views/ResultView.vue')
  },
  {
    path: '/er-diagram',
    name: 'erDiagram',
    component: () => import('@/views/ErDiagramView.vue')
  },
  {
    path: '/api-doc',
    name: 'apiDoc',
    component: () => import('@/views/ApiDocView.vue')
  },
  {
    path: '/code',
    name: 'code',
    component: () => import('@/views/CodeView.vue')
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router
