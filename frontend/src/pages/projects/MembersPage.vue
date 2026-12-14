<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { accessApi } from '@/entities/access/api'
import { usePermissions } from '@/entities/access/access'
import { projectRoles, roleLabels, type ProjectRole, type ProjectMember } from '@/entities/access/types'
import { profileApi } from '@/entities/profile/api'
import type { Profile } from '@/entities/profile/types'
import { useProject } from '@/entities/project/project'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'

const route = useRoute()
const id = computed(() => String(route.params.id ?? ''))
const client = useQueryClient()
const { data: project } = useProject(id)
const { hasPermission, isPending: permissionsPending, error: permissionsError } = usePermissions(id)
const canView = computed(() => hasPermission('VIEW_MEMBERS'))
const canManage = computed(() => hasPermission('MANAGE_MEMBERS'))
const { data: members, isPending: membersPending, error: membersError } = useQuery({
  queryKey: computed(() => ['members', id.value]),
  queryFn: () => accessApi.getMembers(id.value),
  enabled: canView,
  retry: false,
})
const userIds = computed(() => [...new Set([...(members.value ?? []).map(m => m.userId), ...(project.value?.ownerId ? [project.value.ownerId] : [])])].sort())
const { data: profiles } = useQuery({
  queryKey: computed(() => ['member-profiles', id.value, userIds.value]),
  queryFn: async () => {
    const results = await Promise.all(userIds.value.map(async userId => {
      try { return await profileApi.getById(userId) } catch { return null }
    }))
    return Object.fromEntries(results.filter((p): p is Profile => p !== null).map(p => [p.id, p])) as Record<string, Profile>
  },
  enabled: computed(() => canView.value && userIds.value.length > 0),
  staleTime: 60000,
})
function displayName(userId: string) {
  const p = profiles.value?.[userId]
  return p ? [p.lastName, p.firstName, p.middleName].filter(Boolean).join(' ') || p.username : userId
}
const lookup = ref('')
const lookupMode = ref<'username' | 'id'>('username')
const selected = ref<Profile | null>(null)
const role = ref<ProjectRole>('DEVELOPER')
const searching = ref(false)
const saving = ref(false)
const error = ref('')
const message = ref('')
const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i
watch([lookup, lookupMode], () => { selected.value = null })
async function findUser() {
  if (!canManage.value || searching.value || saving.value) return
  const value = lookup.value.trim()
  if (!value) return
  if (lookupMode.value === 'id' && !uuidPattern.test(value)) { error.value = 'Введите корректный UUID.'; return }
  const mode = lookupMode.value
  searching.value = true; error.value = ''; message.value = ''; selected.value = null
  try {
    const found = mode === 'id' ? await profileApi.getById(value) : await profileApi.getByUsername(value.toLowerCase())
    if (lookup.value.trim() !== value || lookupMode.value !== mode) return
    if (found.id === project.value?.ownerId) { error.value = 'Владелец уже имеет полный доступ к проекту.'; return }
    selected.value = found
    role.value = members.value?.find(m => m.userId === found.id)?.role ?? 'DEVELOPER'
  } catch (err) { error.value = err instanceof Error ? err.message : 'Пользователь не найден' }
  finally { searching.value = false }
}
async function changeMember(userId: string, nextRole: ProjectRole | null) {
  if (!canManage.value || saving.value || userId === project.value?.ownerId) return false
  const target = id.value
  saving.value = true; error.value = ''; message.value = ''
  try {
    if (nextRole === null) await accessApi.removeMember(target, userId)
    else await accessApi.setMember(target, userId, { role: nextRole })
    await Promise.all([
      client.invalidateQueries({ queryKey: ['members', target] }),
      client.invalidateQueries({ queryKey: ['permissions', target] }),
      client.invalidateQueries({ queryKey: ['member-profiles', target] }),
      client.invalidateQueries({ queryKey: ['projects'] }),
    ])
    message.value = nextRole === null ? 'Участник удалён.' : 'Роль участника сохранена.'
    return true
  } catch (err) { error.value = err instanceof Error ? err.message : 'Не удалось изменить участника'; return false }
  finally { saving.value = false }
}
async function addMember() {
  if (!selected.value) return
  if (await changeMember(selected.value.id, role.value)) { selected.value = null; lookup.value = '' }
}
async function updateRole(member: ProjectMember, event: Event) {
  const select = event.target as HTMLSelectElement
  const next = select.value as ProjectRole
  if (next === member.role) return
  if (!await changeMember(member.userId, next)) select.value = member.role
}
async function removeMember(member: ProjectMember) {
  if (window.confirm(`Удалить участника ${displayName(member.userId)} из проекта?`)) await changeMember(member.userId, null)
}
</script>

<template>
  <section class="space-y-5">
    <Card>
      <CardHeader><CardTitle>Участники проекта</CardTitle><CardDescription>Команда и права доступа к проекту</CardDescription></CardHeader>
      <CardContent class="space-y-4">
        <p v-if="permissionsPending" class="text-sm text-muted-foreground">Проверка прав доступа…</p>
        <Alert v-else-if="permissionsError" variant="destructive"><AlertTitle>Не удалось проверить права</AlertTitle><AlertDescription>{{ permissionsError.message }}</AlertDescription></Alert>
        <p v-else-if="!canView" class="text-sm text-muted-foreground">У вас нет права просматривать участников проекта.</p>
        <template v-else>
          <div v-if="project" class="flex flex-wrap items-center justify-between gap-3 border-b pb-3">
            <div class="min-w-0"><p class="break-all font-medium">{{ displayName(project.ownerId) }}</p><p v-if="profiles?.[project.ownerId]" class="text-sm text-muted-foreground">@{{ profiles[project.ownerId]?.username }}</p></div>
            <Badge>Владелец</Badge>
          </div>
          <p v-if="membersPending" class="text-sm text-muted-foreground">Загрузка участников…</p>
          <Alert v-else-if="membersError" variant="destructive"><AlertTitle>Не удалось загрузить участников</AlertTitle><AlertDescription>{{ membersError.message }}</AlertDescription></Alert>
          <p v-else-if="!members?.length" class="text-sm text-muted-foreground">Других участников пока нет.</p>
          <div v-for="member in members ?? []" :key="member.id" class="flex flex-wrap items-center justify-between gap-3 border-b pb-3">
            <div class="min-w-0 flex-1"><p class="break-all font-medium">{{ displayName(member.userId) }}</p><p v-if="profiles?.[member.userId]" class="text-sm text-muted-foreground">@{{ profiles[member.userId]?.username }}</p></div>
            <div v-if="canManage" class="flex flex-wrap gap-2">
              <select :aria-label="`Роль: ${displayName(member.userId)}`" :value="member.role" :disabled="saving" class="h-9 rounded-md border border-input bg-background px-2 text-sm" @change="updateRole(member, $event)"><option v-for="item in projectRoles" :key="item" :value="item">{{ roleLabels[item] }}</option></select>
              <Button variant="outline" size="sm" :disabled="saving" @click="removeMember(member)">Удалить</Button>
            </div>
            <Badge v-else variant="secondary">{{ roleLabels[member.role] }}</Badge>
          </div>
        </template>
      </CardContent>
    </Card>
    <Card v-if="canManage">
      <CardHeader><CardTitle>Добавить участника</CardTitle><CardDescription>Найдите пользователя по точному логину или UUID</CardDescription></CardHeader>
      <CardContent class="space-y-4">
        <form class="space-y-3" @submit.prevent="findUser">
          <Label for="member-lookup">Пользователь</Label>
          <div class="flex flex-wrap gap-2">
            <select v-model="lookupMode" aria-label="Способ поиска" :disabled="searching || saving" class="h-9 rounded-md border border-input bg-background px-2 text-sm"><option value="username">Логин</option><option value="id">UUID</option></select>
            <Input id="member-lookup" v-model="lookup" :placeholder="lookupMode === 'id' ? 'UUID пользователя' : 'Имя пользователя'" :disabled="searching || saving" class="min-w-32 flex-1" required />
            <Button type="submit" variant="outline" :disabled="searching || saving || !lookup.trim()">{{ searching ? 'Поиск…' : 'Найти' }}</Button>
          </div>
        </form>
        <form v-if="selected" class="space-y-3 rounded-md border p-3" @submit.prevent="addMember">
          <p class="font-medium">@{{ selected.username }}</p><p class="text-sm text-muted-foreground">{{ [selected.lastName, selected.firstName, selected.middleName].filter(Boolean).join(' ') }}</p>
          <Label for="member-role">Роль в проекте</Label>
          <select id="member-role" v-model="role" :disabled="saving" class="h-9 w-full rounded-md border border-input bg-background px-2 text-sm"><option v-for="item in projectRoles" :key="item" :value="item">{{ roleLabels[item] }}</option></select>
          <Button type="submit" :disabled="saving">{{ saving ? 'Сохранение…' : 'Назначить роль' }}</Button>
        </form>
        <p class="text-xs text-muted-foreground">Наблюдатель — чтение; разработчик — также запись в Git; сопровождающий — также редактирование проекта и управление репозиториями.</p>
      </CardContent>
    </Card>
    <Alert v-if="error" variant="destructive"><AlertTitle>Ошибка</AlertTitle><AlertDescription>{{ error }}</AlertDescription></Alert>
    <Alert v-if="message"><AlertDescription>{{ message }}</AlertDescription></Alert>
  </section>
</template>
