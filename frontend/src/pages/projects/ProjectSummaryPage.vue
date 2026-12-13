<script setup lang="ts">
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
</script>

<template>
  <Card>
    <CardHeader>
      <CardTitle as="h2" class="text-base">Обзор проекта</CardTitle>
    </CardHeader>
    <CardContent class="space-y-4">
      <div class="flex items-center justify-between gap-4 border-b pb-4">
        <div>
          <p class="font-medium">Разработка проекта</p>
          <p class="mt-1 text-sm text-muted-foreground">Репозитории, требования и участники команды</p>
        </div>
        <span class="rounded-full bg-primary/10 px-2.5 py-1 text-xs font-medium text-primary">
          Активен
        </span>
      </div>
      <p class="text-sm leading-6 text-muted-foreground">
        Используйте вкладки, чтобы перейти к репозиториям, требованиям и истории внедрения.
      </p>
    </CardContent>
  </Card>
</template>
