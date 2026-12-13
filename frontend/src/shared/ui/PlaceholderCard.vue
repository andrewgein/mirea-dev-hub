<script setup lang="ts">
import type { Component } from 'vue'
import { Card, CardContent } from '@/components/ui/card'

defineProps<{
  description: string
  icon: Component
  title: string
}>()
</script>

<template>
  <Card>
    <CardContent class="flex min-h-64 flex-col items-center justify-center gap-3 p-8 text-center">
      <span class="grid size-12 place-items-center rounded-full bg-muted text-muted-foreground">
        <component :is="icon" class="size-6" aria-hidden="true" />
      </span>
      <h2 class="font-semibold">{{ title }}</h2>
      <p class="max-w-md text-sm leading-6 text-muted-foreground">{{ description }}</p>
    </CardContent>
  </Card>
</template>
