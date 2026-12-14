import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

const routes: RouteRecordRaw[] = [
  { path: '/', component: () => import('../pages/home/HomePage.vue') },
  { path: '/register', component: () => import('../pages/register/RegisterPage.vue') },
  { path: '/projects', component: () => import('../pages/projects/ProjectCatalogPage.vue') },
  { path: '/projects/mine', component: () => import('../pages/projects/ProjectCatalogPage.vue'), meta: { mine: true } },
  { path: '/search', component: () => import('../pages/projects/ProjectCatalogPage.vue'), meta: { globalSearch: true } },
  { path: '/projects/new', component: () => import('../pages/projects/NewProjectPage.vue') },
  {
    path: '/projects/:id',
    component: () => import('../pages/projects/ProjectOverviewPage.vue'),
    children: [
      { path: '', component: () => import('../pages/projects/ProjectSummaryPage.vue') },
      {
        path: 'implementation',
        component: () => import('../pages/projects/ProjectImplementationPage.vue'),
        children: [
          { path: '', component: () => import('../pages/projects/RequirementsPage.vue') },
          { path: 'requirements', component: () => import('../pages/projects/RequirementsPage.vue') },
          { path: 'assessments', component: () => import('../pages/projects/AssessmentsPage.vue') },
          { path: 'history', component: () => import('../pages/projects/ImplementationPage.vue') },
        ],
      },
      { path: 'members', component: () => import('../pages/projects/MembersPage.vue') },
      { path: 'settings', component: () => import('../pages/projects/ProjectSettingsPage.vue') },
    ],
  },
  { path: '/notifications', component: () => import('../pages/notifications/NotificationsPage.vue') },
  { path: '/profile', component: () => import('../pages/profile/ProfilePage.vue') },
  { path: '/transfers', component: () => import('../pages/transfers/TransfersPage.vue') },
  { path: '/admin/accounts', component: () => import('../pages/admin/AccountsPage.vue') },
  { path: '/:pathMatch(.*)*', component: () => import('../pages/not-found/NotFoundPage.vue') },
]

export const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})
