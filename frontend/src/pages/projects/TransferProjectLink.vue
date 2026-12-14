<script setup lang="ts">
import { computed } from 'vue'
import { useSession } from '@/entities/session/session'
import type { Project } from '@/entities/project/types'
import { Button } from '@/components/ui/button'

const props = defineProps<{ project: Project }>()
const { data: session } = useSession()
const eligible = computed(() => Boolean(
  session.value?.roles?.includes('STUDENT') && session.value.id !== props.project.ownerId &&
  props.project.status === 'SUSPENDED' && props.project.visibility === 'UNIVERSITY',
))
</script>

<template>
  <div v-if="eligible" class="flex flex-wrap items-center gap-3">
    <Button as-child variant="outline">
      <RouterLink :to="{ path: '/transfers', query: { projectId: project.id } }">Подать заявку на передачу</RouterLink>
    </Button>
    <span class="text-sm text-muted-foreground">Запросите право продолжить разработку проекта.</span>
  </div>
</template>
