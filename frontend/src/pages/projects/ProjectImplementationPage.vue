<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { usePermissions } from '@/entities/access/access'
import { canReadReview } from '@/entities/access/policy'
import { useRoles } from '@/entities/session/roles'
import { useImplementation } from '@/entities/implementation/implementation'
import ImplementationPage from './ImplementationPage.vue'
import RequirementsPage from './RequirementsPage.vue'
import AssessmentsPage from './AssessmentsPage.vue'

const route = useRoute()
const projectId = computed(() => String(route.params.id ?? ''))
const { hasPermission, isPending: permissionsPending } = usePermissions(projectId)
const { isReviewer, isPending: sessionPending } = useRoles()
const { data: current, error: loadError } = useImplementation(projectId)
const canRead = computed(() => canReadReview(hasPermission, isReviewer.value))
const showReview = computed(() => !sessionPending.value && !permissionsPending.value && canRead.value && !!current.value && !loadError.value && current.value.status !== 'NOT_REVIEWED')
const requirementDetail = computed(() => showReview.value && typeof route.query.requirement === 'string' && !!route.query.requirement)
</script>

<template>
  <section class="min-w-0 space-y-4">
    <RequirementsPage v-if="requirementDetail" />
    <template v-else>
      <ImplementationPage />
      <template v-if="showReview">
        <RequirementsPage />
        <AssessmentsPage />
        <ImplementationPage history-only />
      </template>
    </template>
  </section>
</template>
