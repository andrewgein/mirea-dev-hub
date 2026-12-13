<script setup lang="ts">
import { KeyRound } from 'lucide-vue-next'
import PlaceholderCard from '../../shared/ui/PlaceholderCard.vue'
</script>

<template>
  <section class="space-y-6">
    <div>
      <h1 class="text-3xl font-semibold tracking-tight">Пароль Git</h1>
      <p class="mt-2 text-muted-foreground">Управление доступом Git-аккаунта</p>
    </div>
    <PlaceholderCard
      :icon="KeyRound"
      title="Выпуск пароля Git"
      description="Новый пароль будет показан один раз после подтверждения. Этот экран подключается к repository-service."
    />
  </section>
</template>
