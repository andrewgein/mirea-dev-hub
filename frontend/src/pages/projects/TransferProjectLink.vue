<script setup lang="ts">
import type { Project } from '@/entities/project/types'
import ProjectTransferPanel from './ProjectTransferPanel.vue'

defineProps<{ project: Project }>()
</script>

<template>
  <ProjectTransferPanel :key="project.id" :project="project" mode="requester" />
</template>
