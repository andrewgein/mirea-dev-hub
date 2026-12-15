<script setup lang="ts">
import type { Project } from '@/entities/project/types'
import { useRoles } from '@/entities/session/roles'
import ProjectTransferPanel from './ProjectTransferPanel.vue'

defineProps<{ project: Project }>()
const { data: session, isAdmin } = useRoles()
</script>

<template>
  <ProjectTransferPanel :key="project.id" :project="project" mode="requester" />
  <ProjectTransferPanel
    v-if="isAdmin && session && project.ownerId !== session.id && project.visibility === 'UNIVERSITY' && project.status === 'SUSPENDED'"
    :key="`${project.id}-admin`" :project="project" mode="owner" hide-empty
  />
</template>
