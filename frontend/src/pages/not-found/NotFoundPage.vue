<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { ArrowLeft } from 'lucide-vue-next'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
</script>

<template>
  <section class="grid min-h-[60vh] place-items-center">
    <Card class="w-full max-w-md border-border/80 shadow-sm">
      <CardContent class="flex flex-col items-center px-6 py-8 text-center sm:px-10 sm:py-10">
        <p class="text-6xl leading-none font-semibold tracking-[-0.06em] text-primary sm:text-7xl">404</p>
        <h1 class="mt-3 text-2xl font-semibold tracking-tight">Страница не найдена</h1>
        <Button as-child class="mt-6 w-full gap-2 sm:w-auto">
          <RouterLink to="/projects">
            <ArrowLeft class="size-4" aria-hidden="true" />
            Вернуться к проектам
          </RouterLink>
        </Button>
      </CardContent>
    </Card>
  </section>
</template>
