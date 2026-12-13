<script setup lang="ts">
import { ShieldUser } from 'lucide-vue-next'
import PlaceholderCard from '../../shared/ui/PlaceholderCard.vue'
</script>

<template>
  <section class="space-y-6">
    <div>
      <h1 class="text-3xl font-semibold tracking-tight">Управление аккаунтами</h1>
      <p class="mt-2 text-muted-foreground">Поиск пользователей и назначение ролей</p>
    </div>
    <PlaceholderCard
      :icon="ShieldUser"
      title="Управление доступом"
      description="Поиск и управление ролями аккаунтов будет доступно администраторам."
    />
  </section>
</template>
