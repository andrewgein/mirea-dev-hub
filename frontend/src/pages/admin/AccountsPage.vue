<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { Search } from 'lucide-vue-next'
import { accountApi } from '@/entities/account/api'
import { ROLES, type Account, type Role } from '@/entities/account/types'
import { useRoles } from '@/entities/session/roles'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'

const { data: session, isPending: sessionPending, isAdmin } = useRoles()
const queryClient = useQueryClient()
const input = ref('')
const search = ref('')
const page = ref(0)
const size = 20
const account = ref<Account | null>(null)
const roles = ref<Role[]>([])
const saving = ref(false)
const error = ref('')
const message = ref('')
const roleLabels: Record<Role, string> = {
  USER: 'Пользователь', STUDENT: 'Студент', TEACHER: 'Преподаватель',
  EXPERT: 'Эксперт', ADMIN: 'Администратор',
}
const { data: accounts, isFetching, error: listError, refetch } = useQuery({
  queryKey: computed(() => ['admin-accounts', session.value?.id, search.value, page.value]),
  queryFn: () => accountApi.getAll(search.value, page.value, size),
  enabled: computed(() => isAdmin.value && !!session.value?.id),
  retry: false,
})
const dirty = computed(() => !!account.value &&
  ROLES.some(role => role !== 'USER' && roles.value.includes(role) !== account.value?.roles.includes(role)))
function closeAccount() {
  account.value = null; roles.value = []; error.value = ''; message.value = ''
}
watch([search, page], closeAccount)
watch(isAdmin, allowed => { if (!allowed) closeAccount() })
function applySearch() {
  page.value = 0; search.value = input.value.trim()
}
function selectAccount(item: Account) {
  account.value = item; roles.value = [...item.roles]; error.value = ''; message.value = ''
}
async function saveRoles() {
  if (!isAdmin.value || !account.value || saving.value || !dirty.value) return
  const id = account.value.id
  saving.value = true; error.value = ''; message.value = ''
  try {
    const updated = await accountApi.updateRoles(id, {
      roles: [...new Set<Role>(['USER', ...roles.value])],
    })
    if (account.value?.id === id) {
      account.value = updated; roles.value = [...updated.roles]; message.value = 'Роли сохранены.'
    }
    await queryClient.invalidateQueries({ queryKey: ['admin-accounts'] })
    if (id === session.value?.id) await queryClient.invalidateQueries({ queryKey: ['session'] })
  } catch (err) {
    error.value = err instanceof Error ? err.message : 'Не удалось обновить роли'
  } finally { saving.value = false }
}
</script>

<template>
  <section class="space-y-6">
    <h1 class="text-2xl font-semibold tracking-tight">Управление аккаунтами</h1>
    <p v-if="sessionPending" class="text-muted-foreground">Загрузка…</p>
    <Alert v-else-if="!isAdmin" variant="destructive">
      <AlertTitle>Недостаточно прав</AlertTitle>
      <AlertDescription>Доступно только администраторам.</AlertDescription>
    </Alert>
    <template v-else>
      <form class="flex flex-wrap gap-2" @submit.prevent="applySearch">
        <div class="relative min-w-48 flex-1">
          <Search class="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
          <Input v-model="input" aria-label="Поиск пользователей" placeholder="Логин или электронная почта" maxlength="255" class="pl-9" :disabled="saving" />
        </div>
        <Button type="submit" :disabled="saving">Найти</Button>
        <Button v-if="input || search" type="button" variant="ghost" :disabled="saving" @click="input = ''; applySearch()">Сбросить</Button>
      </form>
      <Alert v-if="listError" variant="destructive"><AlertDescription>{{ listError.message }} <Button size="sm" variant="ghost" @click="refetch()">Повторить</Button></AlertDescription></Alert>
      <p v-else-if="isFetching && !accounts" class="text-sm text-muted-foreground">Загрузка…</p>
      <p v-else-if="!accounts?.content.length" class="text-sm text-muted-foreground">Аккаунты не найдены.</p>
      <div v-else class="divide-y border-y">
        <button v-for="item in accounts.content" :key="item.id" type="button" class="flex w-full flex-wrap items-center justify-between gap-3 px-2 py-4 text-left hover:bg-muted/50" :class="{ 'bg-muted/50': account?.id === item.id }" :disabled="saving" @click="selectAccount(item)">
          <div class="min-w-0 space-y-1"><p class="break-all font-medium text-primary">{{ item.username }}</p><p class="break-all text-sm text-muted-foreground">{{ item.email }}</p><p v-if="!item.enabled" class="text-xs text-muted-foreground">Отключён</p></div>
          <div class="flex flex-wrap gap-1"><Badge v-for="role in item.roles.filter(r => r !== 'USER' || item.roles.length === 1)" :key="role" variant="secondary">{{ roleLabels[role] }}</Badge></div>
        </button>
      </div>
      <div v-if="accounts && (page > 0 || accounts.page.totalPages > 1)" class="flex items-center justify-between gap-2 text-sm">
        <Button variant="outline" size="sm" :disabled="page === 0 || saving || isFetching" @click="page--">Назад</Button>
        <span>{{ page + 1 }} / {{ Math.max(1, accounts.page.totalPages) }}</span>
        <Button variant="outline" size="sm" :disabled="page + 1 >= accounts.page.totalPages || saving || isFetching" @click="page++">Далее</Button>
      </div>
      <Card v-if="account">
        <CardHeader><div class="flex items-center justify-between gap-2"><CardTitle>{{ account.username }}</CardTitle><Button size="sm" variant="ghost" :disabled="saving" @click="closeAccount">Закрыть</Button></div></CardHeader>
        <CardContent class="space-y-4">
          <p>{{ account.email }}</p>
          <p class="text-sm text-muted-foreground">{{ account.enabled ? 'Активен' : 'Отключён' }}</p>
          <Alert v-if="error" variant="destructive"><AlertDescription>{{ error }}</AlertDescription></Alert>
          <Alert v-if="message"><AlertDescription>{{ message }}</AlertDescription></Alert>
          <fieldset class="space-y-3" :disabled="saving">
            <legend class="mb-2 font-medium">Роли</legend>
            <label v-for="role in ROLES" :key="role" class="flex items-center gap-2"><input v-model="roles" type="checkbox" :value="role" :disabled="role === 'USER'" />{{ roleLabels[role] }}</label>
          </fieldset>
          <Button :disabled="saving || !dirty" @click="saveRoles">Сохранить роли</Button>
        </CardContent>
      </Card>
    </template>
  </section>
</template>
