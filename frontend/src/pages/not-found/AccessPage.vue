<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'

const route = useRoute()
const unavailable = computed(() => route.path === '/access-unavailable')
</script>

<template>
  <main class="mx-auto flex min-h-screen max-w-lg flex-col justify-center gap-4 px-6 py-10">
    <h1 class="text-xl font-semibold">{{ unavailable ? 'Не удалось проверить доступ' : 'Недостаточно прав' }}</h1>
    <p class="text-sm text-muted-foreground">
      {{ unavailable ? 'Сервис временно недоступен. Попробуйте открыть страницу позже.' : 'Страница не найдена.' }}
    </p>
    <RouterLink to="/projects" class="w-fit text-sm font-medium text-primary hover:underline">К проектам</RouterLink>
  </main>
</template>
