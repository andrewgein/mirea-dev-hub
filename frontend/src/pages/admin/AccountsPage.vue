<script setup lang="ts">
import { computed, ref } from 'vue'
import { useQueryClient } from '@tanstack/vue-query'
import { accountApi } from '@/entities/account/api'
import { ROLES, type Account, type Role } from '@/entities/account/types'
import { useSession } from '@/entities/session/session'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'

const { data: session, isPending: sessionPending } = useSession()
const queryClient = useQueryClient()
const isAdmin = computed(() => session.value?.roles.includes('ADMIN') === true)
const accountId = ref('')
const account = ref<Account | null>(null)
const roles = ref<Role[]>([])
const loading = ref(false)
const error = ref('')
const message = ref('')

const roleLabels: Record<Role, string> = {
  USER: 'Пользователь',
  STUDENT: 'Студент',
  TEACHER: 'Преподаватель',
  EXPERT: 'Эксперт',
  ADMIN: 'Администратор',
}

async function findAccount() {
  if (!isAdmin.value || loading.value) return
  const id = accountId.value.trim()
  account.value = null
  roles.value = []
  error.value = ''
  message.value = ''

  if (!/^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/i.test(id)) {
    error.value = 'Введите корректный UUID пользователя.'
    return
  }

  loading.value = true
  try {
    account.value = await accountApi.getById(id)
    roles.value = [...account.value.roles]
  } catch (err) {
    error.value = err instanceof Error ? err.message : 'Не удалось найти аккаунт'
  } finally {
    loading.value = false
  }
}

async function saveRoles() {
  if (!isAdmin.value || !account.value || loading.value) return
  loading.value = true
  error.value = ''
  message.value = ''
  try {
    account.value = await accountApi.updateRoles(account.value.id, {
      roles: [...new Set<Role>(['USER', ...roles.value])],
    })
    roles.value = [...account.value.roles]
    message.value = 'Роли сохранены.'
    if (account.value.id === session.value?.id) {
      await queryClient.invalidateQueries({ queryKey: ['session'] })
    }
  } catch (err) {
    error.value = err instanceof Error ? err.message : 'Не удалось обновить роли'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="space-y-6">
    <div>
      <h1 class="text-2xl font-semibold tracking-tight">Управление аккаунтами</h1>
      <p class="mt-2 text-muted-foreground">Поиск пользователей и назначение ролей</p>
    </div>
    <p v-if="sessionPending" class="text-muted-foreground">Загрузка…</p>
    <Alert v-else-if="!isAdmin" variant="destructive">
      <AlertTitle>Недостаточно прав</AlertTitle>
      <AlertDescription>Доступно только администраторам.</AlertDescription>
    </Alert>
    <template v-else>
      <Card>
        <CardHeader><CardTitle>Поиск аккаунта</CardTitle></CardHeader>
        <CardContent>
          <form class="space-y-3" @submit.prevent="findAccount">
            <Label for="account-id">UUID пользователя</Label>
            <div class="flex gap-2">
              <Input id="account-id" v-model="accountId" :disabled="loading" required />
              <Button type="submit" :disabled="loading">Найти</Button>
            </div>
          </form>
        </CardContent>
      </Card>
      <Alert v-if="error" variant="destructive">
        <AlertTitle>Ошибка</AlertTitle><AlertDescription>{{ error }}</AlertDescription>
      </Alert>
      <Alert v-if="message"><AlertDescription>{{ message }}</AlertDescription></Alert>
      <Card v-if="account">
        <CardHeader><CardTitle>{{ account.username }}</CardTitle></CardHeader>
        <CardContent class="space-y-4">
          <p>{{ account.email }}</p>
          <p class="text-sm text-muted-foreground">{{ account.enabled ? 'Активен' : 'Отключён' }}</p>
          <fieldset class="space-y-3" :disabled="loading">
            <legend class="mb-2 font-medium">Роли</legend>
            <label v-for="role in ROLES" :key="role" class="flex items-center gap-2">
              <input v-model="roles" type="checkbox" :value="role" :disabled="role === 'USER'" />
              {{ roleLabels[role] }}
            </label>
          </fieldset>
          <Button :disabled="loading" @click="saveRoles">Сохранить роли</Button>
        </CardContent>
      </Card>
    </template>
  </section>
</template>
