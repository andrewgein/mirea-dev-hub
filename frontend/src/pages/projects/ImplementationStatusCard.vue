<script setup lang="ts">
import { toRef } from 'vue'
import { RouterLink } from 'vue-router'
import { useImplementation } from '@/entities/implementation/implementation'
import { implementationStatusLabels } from '@/entities/implementation/types'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'

const props = defineProps<{ projectId: string }>()
const { data, isPending, error, refetch } = useImplementation(toRef(props, 'projectId'))
</script>

<template>
  <Card>
    <CardHeader><CardTitle as="h2" class="text-base">Внедрение проекта</CardTitle></CardHeader>
    <CardContent class="space-y-3 text-sm">
      <p v-if="isPending" class="text-muted-foreground">Загрузка стадии…</p>
      <div v-else-if="error" class="space-y-2">
        <p class="text-muted-foreground">Не удалось загрузить стадию.</p>
        <Button size="sm" variant="outline" @click="refetch()">Повторить</Button>
      </div>
      <template v-else-if="data">
        <Badge variant="secondary" class="whitespace-normal">{{ implementationStatusLabels[data.status] }}</Badge>
        <p v-if="data.updatedAt" class="text-muted-foreground">Обновлено: {{ new Date(data.updatedAt).toLocaleString('ru-RU') }}</p>
        <Button as-child variant="outline" size="sm" class="w-full"><RouterLink :to="`/projects/${projectId}/implementation/history`">Подробнее</RouterLink></Button>
      </template>
    </CardContent>
  </Card>
</template>
