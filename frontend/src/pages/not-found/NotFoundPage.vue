<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { ArrowLeft, CircleHelp } from 'lucide-vue-next'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
</script>

<template>
  <section class="grid min-h-[60vh] place-items-center">
    <Card class="w-full max-w-lg">
      <CardContent class="flex flex-col items-center p-10 text-center">
        <span class="grid size-14 place-items-center rounded-2xl bg-muted text-muted-foreground">
          <CircleHelp class="size-7" aria-hidden="true" />
        </span>
        <p class="mt-6 text-sm font-medium text-primary">Ошибка 404</p>
        <h1 class="mt-2 text-2xl font-semibold tracking-tight">Страница не найдена</h1>
        <p class="mt-2 text-sm text-muted-foreground">
          Возможно, ссылка устарела или страница была перемещена.
        </p>
        <Button as-child variant="outline" class="mt-6 gap-2">
          <RouterLink to="/projects">
            <ArrowLeft class="size-4" aria-hidden="true" />
            Вернуться к проектам
          </RouterLink>
        </Button>
      </CardContent>
    </Card>
  </section>
</template>
