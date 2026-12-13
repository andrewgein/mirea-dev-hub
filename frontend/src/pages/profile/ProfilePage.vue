<script setup lang="ts">
import { CircleUserRound } from 'lucide-vue-next'
import PlaceholderCard from '../../shared/ui/PlaceholderCard.vue'
</script>

<template>
  <section class="space-y-6">
    <div>
      <h1 class="text-3xl font-semibold tracking-tight">Профиль</h1>
      <p class="mt-2 text-muted-foreground">Данные профиля и настройки аккаунта</p>
    </div>
    <PlaceholderCard
      :icon="CircleUserRound"
      title="Ваш профиль"
      description="Информация профиля будет загружена из profile-service."
    />
  </section>
</template>
