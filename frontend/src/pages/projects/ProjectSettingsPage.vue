<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import ProjectTransferPanel from './ProjectTransferPanel.vue'
import { useQueryClient } from '@tanstack/vue-query'
import { projectApi } from '@/entities/project/api'
import { usePermissions } from '@/entities/access/access'
import { useProject } from '@/entities/project/project'
import { projectTypes, projectStatuses, projectVisibilities, typeLabels, statusLabels, visibilityLabels, type Project, type UpdateProjectRequest } from '@/entities/project/types'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'

const route = useRoute()
const id = computed(() => String(route.params.id))
const queryClient = useQueryClient()
const { data: project, isLoading, error: loadError } = useProject(id)
const { hasPermission, error: permissionsError } = usePermissions(id)
const canEdit = computed(() => hasPermission('EDIT_PROJECT'))
const canArchive = computed(() => hasPermission('ARCHIVE_PROJECT'))
const canChangeVisibility = computed(() => hasPermission('CHANGE_VISIBILITY'))
const allowedStatuses = computed(() => canArchive.value ? projectStatuses : project.value?.status === 'ARCHIVED' ? ['ARCHIVED'] as const : projectStatuses.filter(s => s !== 'ARCHIVED'))
const form = ref<UpdateProjectRequest | null>(null)
const saving = ref(false)
const error = ref('')
const message = ref('')
const confirming = ref(false)
function values(p: Project): UpdateProjectRequest {
  return { name: p.name, description: p.description, type: p.type, status: p.status, visibility: p.visibility }
}
const dirty = computed(() => !!form.value && !!project.value && JSON.stringify(form.value) !== JSON.stringify(values(project.value)))
function reset() {
  form.value = project.value ? values(project.value) : null
  confirming.value = false
  error.value = ''
  message.value = ''
}
watch(id, () => { form.value = null; error.value = ''; message.value = ''; confirming.value = false })
watch(project, (p, previous) => {
  if (p && (!form.value || !previous || p.id !== previous.id || JSON.stringify(form.value) === JSON.stringify(values(previous)))) form.value = values(p)
}, { immediate: true })
async function apply(archive = false) {
  if (!form.value || saving.value || (!archive && !form.value.name.trim())) return
  if (archive ? !canArchive.value : !canEdit.value) return
  if (!archive && project.value) {
    if (!canChangeVisibility.value && form.value.visibility !== project.value.visibility) return
    if (!canArchive.value && form.value.status !== project.value.status && (form.value.status === 'ARCHIVED' || project.value.status === 'ARCHIVED')) return
  }
  saving.value = true
  error.value = ''
  message.value = ''
  const target = id.value
  try {
    const updated = archive
      ? await projectApi.archive(target)
      : await projectApi.update(target, { ...form.value, name: form.value.name.trim(), description: form.value.description.trim() })
    queryClient.setQueryData(['project', target], updated)
    void queryClient.invalidateQueries({ queryKey: ['projects'] })
    if (id.value === target) {
      form.value = values(updated)
      confirming.value = false
      message.value = archive ? 'Проект архивирован.' : 'Изменения сохранены.'
    }
  } catch (err) {
    if (id.value === target) error.value = err instanceof Error ? err.message : 'Не удалось изменить проект'
  } finally { saving.value = false }
}
</script>

<template>
  <section class="space-y-5">
    <Card><CardHeader><CardTitle>Настройки проекта</CardTitle><CardDescription>Основные сведения, статус и видимость</CardDescription></CardHeader><CardContent>
      <p v-if="isLoading" class="text-sm text-muted-foreground">Загрузка…</p>
      <Alert v-else-if="loadError" variant="destructive"><AlertTitle>Не удалось загрузить проект</AlertTitle><AlertDescription>{{ loadError.message }}</AlertDescription></Alert>
      <form v-else-if="form" class="space-y-4" @submit.prevent="apply()">
        <p v-if="permissionsError" class="text-sm text-destructive">Не удалось проверить права доступа.</p>
        <p v-else-if="!canEdit" class="text-sm text-muted-foreground">Редактирование недоступно.</p>
        <fieldset :disabled="saving || !canEdit" class="space-y-4">
          <div class="space-y-2"><Label for="edit-name">Название</Label><Input id="edit-name" v-model="form.name" required maxlength="255" /></div>
          <div class="space-y-2"><Label for="edit-description">Описание</Label><Textarea id="edit-description" v-model="form.description" rows="5" maxlength="10000" /></div>
          <div class="space-y-2"><Label for="edit-type">Тип</Label><select id="edit-type" v-model="form.type" class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm"><option v-for="item in projectTypes" :key="item" :value="item">{{ typeLabels[item] }}</option></select></div>
          <div class="space-y-2"><Label for="edit-status">Статус</Label><select id="edit-status" v-model="form.status" class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm"><option v-for="item in allowedStatuses" :key="item" :value="item">{{ statusLabels[item] }}</option></select></div>
          <div class="space-y-2"><Label for="edit-visibility">Видимость</Label><select id="edit-visibility" v-model="form.visibility" :disabled="!canChangeVisibility" class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm"><option v-for="item in projectVisibilities" :key="item" :value="item">{{ visibilityLabels[item] }}</option></select></div>
        </fieldset>
        <div class="flex flex-wrap gap-2"><Button type="submit" :disabled="saving || !canEdit || !dirty || !form.name.trim()">Сохранить</Button><Button type="button" variant="outline" :disabled="saving || !dirty" @click="reset">Отменить изменения</Button></div>
      </form>
      <Alert v-if="error" variant="destructive" class="mt-4"><AlertTitle>Ошибка</AlertTitle><AlertDescription>{{ error }}</AlertDescription></Alert>
      <Alert v-if="message" class="mt-4"><AlertDescription>{{ message }}</AlertDescription></Alert>
    </CardContent></Card>
    <Card v-if="canArchive && project && project.status !== 'ARCHIVED'"><CardHeader><CardTitle>Архивирование</CardTitle><CardDescription>Перевод проекта в архив. Репозитории не удаляются этой операцией.</CardDescription></CardHeader><CardContent>
      <Button v-if="!confirming" variant="destructive" :disabled="saving || dirty" @click="confirming = true">Архивировать проект</Button>
      <div v-else class="space-y-3"><p class="text-sm">Подтвердите архивирование проекта.</p><div class="flex gap-2"><Button variant="destructive" :disabled="saving || dirty" @click="apply(true)">Подтвердить</Button><Button variant="outline" :disabled="saving" @click="confirming = false">Отмена</Button></div></div>
      <p v-if="dirty" class="mt-2 text-xs text-muted-foreground">Сначала сохраните или отмените изменения.</p>
    </CardContent></Card>
    <ProjectTransferPanel v-if="project" :key="project.id" :project="project" mode="owner" />
  </section>
</template>
