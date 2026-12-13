<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowLeft, FolderPlus } from 'lucide-vue-next'
import { api, ApiError } from '../../shared/api/client'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'

const router = useRouter()
const name = ref('')
const description = ref('')
const type = ref('COURSE_WORK')
const visibility = ref('UNIVERSITY')
const error = ref('')
const saving = ref(false)

async function submit() {
  saving.value = true
  error.value = ''
  try {
    const project = await api<{ id: string }>('/projects', {
      method: 'POST',
      body: JSON.stringify({
        name: name.value,
        description: description.value,
        type: type.value,
        visibility: visibility.value,
      }),
    })
    router.push(`/projects/${project.id}`)
  } catch (err) {
    error.value = err instanceof ApiError ? err.message : 'Не удалось создать проект'
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <section class="mx-auto max-w-3xl space-y-6">
    <Button as-child variant="ghost" class="-ml-3 gap-2 text-muted-foreground">
      <RouterLink to="/projects">
        <ArrowLeft class="size-4" aria-hidden="true" />
        К реестру проектов
      </RouterLink>
    </Button>

    <Card>
      <CardHeader>
        <div class="mb-2 grid size-11 place-items-center rounded-xl bg-primary/10 text-primary">
          <FolderPlus class="size-5" aria-hidden="true" />
        </div>
        <CardTitle as="h1" class="text-2xl">Новый проект</CardTitle>
        <CardDescription>
          Создайте проект и начните командную разработку
        </CardDescription>
      </CardHeader>
      <CardContent>
        <form class="space-y-6" @submit.prevent="submit">
          <div class="space-y-2">
            <Label for="name">Название проекта</Label>
            <Input
              id="name"
              v-model="name"
              required
              maxlength="200"
              placeholder="Например, расписание аудиторий"
            />
          </div>

          <div class="space-y-2">
            <Label for="description">Описание</Label>
            <Textarea
              id="description"
              v-model="description"
              rows="5"
              placeholder="Расскажите о целях и возможностях проекта"
            />
          </div>

          <div class="grid gap-5 sm:grid-cols-2">
            <div class="space-y-2">
              <Label for="type">Тип проекта</Label>
              <select
                id="type"
                v-model="type"
                class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm shadow-xs outline-none transition-colors focus-visible:ring-3 focus-visible:ring-ring/50"
              >
                <option value="COURSE_WORK">Курсовая работа</option>
                <option value="DIPLOMA_WORK">Дипломная работа</option>
                <option value="HACKATHON">Хакатон</option>
              </select>
            </div>
            <div class="space-y-2">
              <Label for="visibility">Видимость</Label>
              <select
                id="visibility"
                v-model="visibility"
                class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm shadow-xs outline-none transition-colors focus-visible:ring-3 focus-visible:ring-ring/50"
              >
                <option value="UNIVERSITY">Университету</option>
                <option value="PRIVATE">Приватный</option>
              </select>
            </div>
          </div>

          <Alert v-if="error" variant="destructive">
            <AlertTitle>Проект не создан</AlertTitle>
            <AlertDescription>{{ error }}</AlertDescription>
          </Alert>

          <div class="flex flex-col-reverse justify-end gap-3 border-t pt-5 sm:flex-row">
            <Button as-child variant="outline">
              <RouterLink to="/projects">Отмена</RouterLink>
            </Button>
            <Button type="submit" class="gap-2" :disabled="saving || !name.trim()">
              <FolderPlus class="size-4" aria-hidden="true" />
              {{ saving ? 'Создание…' : 'Создать проект' }}
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>
  </section>
</template>
