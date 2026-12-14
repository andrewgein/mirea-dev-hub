<script setup lang="ts">
import { ref } from 'vue'
import { LogOut } from 'lucide-vue-next'
import { gatewayApi } from '@/entities/session/gateway-api'
import { DropdownMenuItem } from '@/components/ui/dropdown-menu'

const loading = ref(false)
async function logout(event: Event) {
  event.preventDefault()
  if (loading.value) return
  loading.value = true
  try {
    await gatewayApi.logout()
  } catch (err) {
    window.alert(err instanceof Error ? err.message : 'Не удалось выйти из аккаунта')
    loading.value = false
  }
}
</script>

<template>
  <DropdownMenuItem :disabled="loading" @select="logout">
    <LogOut class="mr-2 size-4" aria-hidden="true" />
    {{ loading ? 'Выходим…' : 'Выйти' }}
  </DropdownMenuItem>
</template>
