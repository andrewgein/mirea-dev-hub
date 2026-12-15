import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import type { Role } from '@/entities/account/types'
import type { ProjectPermission } from '@/entities/access/types'
import { accountApi } from '@/entities/account/api'
import { accessApi } from '@/entities/access/api'
import { ADMIN_ROLES, PROJECT_CREATOR_ROLES, REVIEWER_ROLES, canOpenProjectSettings, canReadReview, hasAnyRole } from '@/entities/access/policy'
import { ApiError, login } from '@/shared/api/client'
import { queryClient } from './query-client'

declare module 'vue-router' {
  interface RouteMeta {
    public?: boolean
    roles?: readonly Role[]
    projectAccess?: boolean
    reviewQueue?: boolean
    projectSection?: 'code' | 'review' | 'stage' | 'members' | 'settings'
  }
}

const routes: RouteRecordRaw[] = [
  { path: '/', component: () => import('../pages/home/HomePage.vue'), meta: { public: true } },
  { path: '/register', component: () => import('../pages/register/RegisterPage.vue'), meta: { public: true } },
  { path: '/projects', component: () => import('../pages/projects/ProjectCatalogPage.vue') },
  { path: '/projects/mine', component: () => import('../pages/projects/ProjectCatalogPage.vue'), meta: { mine: true } },
  { path: '/projects/review', component: () => import('../pages/projects/ProjectCatalogPage.vue'), meta: { reviewQueue: true, roles: REVIEWER_ROLES } },
  { path: '/search', component: () => import('../pages/projects/ProjectCatalogPage.vue'), meta: { globalSearch: true } },
  { path: '/projects/new', component: () => import('../pages/projects/NewProjectPage.vue'), meta: { roles: PROJECT_CREATOR_ROLES } },
  {
    path: '/projects/:id',
    component: () => import('../pages/projects/ProjectOverviewPage.vue'),
    meta: { projectAccess: true },
    children: [
      { path: '', component: () => import('../pages/projects/ProjectSummaryPage.vue'), meta: { projectSection: 'code' } },
      {
        path: 'implementation',
        component: () => import('../pages/projects/ProjectImplementationPage.vue'),
        children: [
          { path: '', component: () => import('../pages/projects/RequirementsPage.vue'), meta: { projectSection: 'review' } },
          { path: 'requirements', component: () => import('../pages/projects/RequirementsPage.vue'), meta: { projectSection: 'review' } },
          { path: 'assessments', component: () => import('../pages/projects/AssessmentsPage.vue'), meta: { projectSection: 'review' } },
          { path: 'history', component: () => import('../pages/projects/ImplementationPage.vue'), meta: { projectSection: 'stage' } },
        ],
      },
      { path: 'members', component: () => import('../pages/projects/MembersPage.vue'), meta: { projectSection: 'members' } },
      { path: 'settings', component: () => import('../pages/projects/ProjectSettingsPage.vue'), meta: { projectSection: 'settings' } },
    ],
  },
  { path: '/notifications', component: () => import('../pages/notifications/NotificationsPage.vue') },
  { path: '/profile', component: () => import('../pages/profile/ProfilePage.vue') },
  { path: '/transfers', component: () => import('../pages/transfers/TransfersPage.vue'), meta: { roles: ADMIN_ROLES } },
  { path: '/admin/accounts', component: () => import('../pages/admin/AccountsPage.vue'), meta: { roles: ADMIN_ROLES } },
  { path: '/access-denied', component: () => import('../pages/not-found/AccessPage.vue'), meta: { public: true } },
  { path: '/access-unavailable', component: () => import('../pages/not-found/AccessPage.vue'), meta: { public: true } },
  { path: '/:pathMatch(.*)*', component: () => import('../pages/not-found/NotFoundPage.vue') },
]

export const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

// UX guard only: service-side authorization remains authoritative.
router.beforeEach(async to => {
  if (to.meta.public) return true
  try {
    const account = await queryClient.fetchQuery({
      queryKey: ['session'],
      queryFn: () => accountApi.getMe(false),
      staleTime: 0,
      retry: false,
    })
    if (to.meta.roles && !hasAnyRole(account.roles, to.meta.roles)) {
      return { path: '/access-denied', replace: true }
    }
    // Experts start in the review queue; administrators retain the registry.
    if (to.path === '/projects' && account.roles.includes('EXPERT') && !account.roles.includes('ADMIN')) {
      return { path: '/projects/review', replace: true }
    }
    if (!to.meta.projectAccess) return true
    const projectId = String(to.params.id ?? '')
    const permissions = await queryClient.fetchQuery({
      queryKey: ['permissions', projectId],
      queryFn: () => accessApi.getPermissions(projectId, false),
      staleTime: 0,
      retry: false,
    })
    const has = (permission: ProjectPermission) => permissions.includes(permission)
    if (!has('READ_PROJECT')) return { path: '/access-denied', replace: true }
    const base = `/projects/${encodeURIComponent(projectId)}`
    const reviewer = hasAnyRole(account.roles, REVIEWER_ROLES)
    switch (to.meta.projectSection) {
      case 'members':
        if (!has('VIEW_MEMBERS')) return { path: '/access-denied', replace: true }
        break
      case 'settings':
        if (!canOpenProjectSettings(has)) return { path: '/access-denied', replace: true }
        break
      case 'review':
        if (!canReadReview(has, reviewer)) return { path: `${base}/implementation/history`, replace: true }
        break
      case 'code':
        if (!has('READ_REPOSITORY') && (to.query.tab || to.query.ref || to.query.path || to.query.repository || to.query.file || to.query.commit)) {
          return { path: base, replace: true }
        }
        break
    }
    return true
  } catch (error) {
    if (error instanceof ApiError) {
      if (error.status === 401) {
        login()
        return false
      }
      if ([400, 403, 404].includes(error.status)) return { path: '/access-denied', replace: true }
    }
    return { path: '/access-unavailable', replace: true }
  }
})
