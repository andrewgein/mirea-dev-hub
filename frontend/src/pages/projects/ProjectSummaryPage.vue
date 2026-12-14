<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useProject } from '@/entities/project/project'
import { statusLabels } from '@/entities/project/types'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'

const route = useRoute()
const { data: project } = useProject(computed(() => String(route.params.id)))
</script>

<template>
  <Card><CardHeader><CardTitle as="h2" class="text-base">Обзор проекта</CardTitle></CardHeader><CardContent v-if="project" class="space-y-4"><div class="flex items-center justify-between gap-4 border-b pb-4"><div><p class="font-medium">Статус разработки</p><p class="mt-1 text-sm text-muted-foreground">Репозитории, требования и участники команды</p></div><Badge variant="secondary">{{ statusLabels[project.status] }}</Badge></div><p class="text-sm leading-6 text-muted-foreground">Используйте вкладки, чтобы перейти к репозиториям, требованиям и истории внедрения.</p></CardContent></Card>
</template>
