<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useQueryClient } from '@tanstack/vue-query'
import { ArrowLeft, FolderPlus } from 'lucide-vue-next'
import { projectApi } from '@/entities/project/api'
import { useRoles } from '@/entities/session/roles'
import { projectTypes, projectVisibilities, typeLabels, visibilityLabels, visibilityDescriptions, type ProjectType, type ProjectVisibility } from '@/entities/project/types'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'

const router = useRouter()
const { canCreateProject } = useRoles()
const queryClient = useQueryClient()
const name = ref('')
const description = ref('')
const type = ref<ProjectType>('COURSEWORK')
const visibility = ref<ProjectVisibility>('UNIVERSITY')
const error = ref('')
const saving = ref(false)

async function submit() {
  if (!canCreateProject.value || saving.value || !name.value.trim()) return
  saving.value = true
  error.value = ''
  try {
    const project = await projectApi.create({ name: name.value.trim(), description: description.value.trim(), type: type.value, visibility: visibility.value })
    queryClient.setQueryData(['project', project.id], project)
    void queryClient.invalidateQueries({ queryKey: ['projects'] })
    await router.push(`/projects/${project.id}`)
  } catch (err) {
    error.value = err instanceof Error ? err.message : 'Не удалось создать проект'
  } finally { saving.value = false }
}
</script>

<template>
  <section class="mx-auto max-w-3xl space-y-6">
    <Button as-child variant="ghost" class="-ml-3 gap-2 text-muted-foreground">
      <RouterLink to="/projects"><ArrowLeft class="size-4" /> К реестру проектов</RouterLink>
    </Button>
    <Card>
      <CardHeader>
        <div class="mb-2 grid size-11 place-items-center rounded-xl bg-primary/10 text-primary"><FolderPlus class="size-5" /></div>
        <CardTitle as="h1" class="text-2xl">Новый проект</CardTitle>
        <CardDescription>Создайте проект и начните командную разработку</CardDescription>
      </CardHeader>
      <CardContent>
        <form class="space-y-6" @submit.prevent="submit">
          <div class="space-y-2"><Label for="name">Название проекта</Label><Input id="name" v-model="name" required maxlength="255" placeholder="Например, расписание аудиторий" /></div>
          <div class="space-y-2"><Label for="description">Описание</Label><Textarea id="description" v-model="description" rows="5" maxlength="10000" /></div>
          <div class="grid gap-5 sm:grid-cols-2">
            <div class="space-y-2"><Label for="type">Тип проекта</Label><select id="type" v-model="type" class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm"><option v-for="item in projectTypes" :key="item" :value="item">{{ typeLabels[item] }}</option></select></div>
            <div class="space-y-2"><Label for="visibility">Видимость</Label><select id="visibility" v-model="visibility" class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm"><option v-for="item in projectVisibilities" :key="item" :value="item">{{ visibilityLabels[item] }}</option></select><p class="text-xs text-muted-foreground">{{ visibilityDescriptions[visibility] }}</p></div>
          </div>
          <Alert v-if="error" variant="destructive"><AlertTitle>Проект не создан</AlertTitle><AlertDescription>{{ error }}</AlertDescription></Alert>
          <div class="flex justify-end gap-3 border-t pt-5"><Button as-child variant="outline"><RouterLink to="/projects">Отмена</RouterLink></Button><Button type="submit" :disabled="!canCreateProject || saving || !name.trim()">{{ saving ? 'Создание…' : 'Создать проект' }}</Button></div>
        </form>
      </CardContent>
    </Card>
  </section>
</template>
