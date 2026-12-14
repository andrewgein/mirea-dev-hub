<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import GitAccessSettings from './GitAccessSettings.vue'
import { ApiError } from '@/shared/api/client'
import { profileApi } from '@/entities/profile/api'
import type { Profile } from '@/entities/profile/types'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'
import { Skeleton } from '@/components/ui/skeleton'

const route = useRoute()
const gitTab = computed(() => route.query.tab === 'git')
const profile = ref<Profile | null>(null)
const form = reactive({ firstName: '', lastName: '', middleName: '', bio: '' })
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const message = ref('')

function fillForm(value: Profile) {
  form.firstName = value.firstName ?? ''
  form.lastName = value.lastName ?? ''
  form.middleName = value.middleName ?? ''
  form.bio = value.bio ?? ''
}

async function loadProfile() {
  if (loading.value || saving.value) return
  loading.value = true
  error.value = ''
  message.value = ''
  try {
    const value = await profileApi.getMe()
    profile.value = value
    fillForm(value)
  } catch (err) {
    error.value = err instanceof ApiError && err.status === 404
      ? 'Профиль пока не найден. Возможно, он ещё создаётся.'
      : err instanceof Error ? err.message : 'Не удалось загрузить профиль'
  } finally {
    loading.value = false
  }
}

async function saveProfile() {
  if (!profile.value || loading.value || saving.value) return
  error.value = ''
  message.value = ''
  if (!form.firstName.trim() || !form.lastName.trim()) {
    error.value = 'Укажите имя и фамилию.'
    return
  }
  saving.value = true
  try {
    const value = await profileApi.updateMe({
      firstName: form.firstName.trim(),
      lastName: form.lastName.trim(),
      middleName: form.middleName.trim() || null,
      bio: form.bio.trim() || null,
    })
    profile.value = value
    fillForm(value)
    message.value = 'Профиль сохранён.'
  } catch (err) {
    error.value = err instanceof Error ? err.message : 'Не удалось сохранить профиль'
  } finally {
    saving.value = false
  }
}

function resetForm() {
  if (profile.value) fillForm(profile.value)
  error.value = ''
  message.value = ''
}

const searchMode = ref<'username' | 'id'>('username')
const search = ref('')
const found = ref<Profile | null>(null)
const searching = ref(false)
const searchError = ref('')

async function findProfile() {
  if (searching.value) return
  const value = search.value.trim()
  found.value = null
  searchError.value = ''
  if (!value) return
  if (searchMode.value === 'id' && !/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(value)) {
    searchError.value = 'Введите корректный UUID.'
    return
  }
  searching.value = true
  try {
    found.value = searchMode.value === 'id'
      ? await profileApi.getById(value)
      : await profileApi.getByUsername(value.toLowerCase())
  } catch (err) {
    searchError.value = err instanceof ApiError && err.status === 404
      ? 'Пользователь не найден.'
      : err instanceof Error ? err.message : 'Не удалось найти пользователя'
  } finally {
    searching.value = false
  }
}

onMounted(loadProfile)
</script>

<template>
  <section class="space-y-6">
    <h1 class="text-2xl font-semibold tracking-tight">Профиль</h1>
    <nav class="flex gap-5 border-b border-border text-sm" aria-label="Настройки профиля">
      <RouterLink :to="{ path: '/profile' }" class="-mb-px border-b-2 px-1 pb-3 font-medium" :class="!gitTab ? 'border-primary text-foreground' : 'border-transparent text-muted-foreground hover:text-foreground'" :aria-current="!gitTab ? 'page' : undefined">Личные данные</RouterLink>
      <RouterLink :to="{ path: '/profile', query: { tab: 'git' } }" class="-mb-px border-b-2 px-1 pb-3 font-medium" :class="gitTab ? 'border-primary text-foreground' : 'border-transparent text-muted-foreground hover:text-foreground'" :aria-current="gitTab ? 'page' : undefined">Доступ к Git</RouterLink>
    </nav>
    <GitAccessSettings v-if="gitTab" />
    <template v-else>
    <Card>
      <CardHeader>
        <CardTitle>Ваш профиль</CardTitle>
        <CardDescription>Имя пользователя и сведения о себе</CardDescription>
      </CardHeader>
      <CardContent class="space-y-4">
        <Alert v-if="error" variant="destructive">
          <AlertTitle>Ошибка</AlertTitle>
          <AlertDescription>{{ error }}</AlertDescription>
        </Alert>
        <Alert v-if="message">
          <AlertDescription>{{ message }}</AlertDescription>
        </Alert>
        <div v-if="loading" class="space-y-3">
          <Skeleton class="h-10 w-full" />
          <Skeleton class="h-10 w-full" />
          <Skeleton class="h-24 w-full" />
        </div>
        <form v-else-if="profile" class="space-y-5" @submit.prevent="saveProfile">
          <div class="space-y-2">
            <Label for="profile-username">Имя пользователя</Label>
            <Input id="profile-username" :model-value="profile.username" readonly />
            <p class="break-all text-xs text-muted-foreground">UUID: {{ profile.id }}</p>
          </div>
          <div class="grid gap-4 sm:grid-cols-2">
            <div class="space-y-2">
              <Label for="profile-last-name">Фамилия</Label>
              <Input id="profile-last-name" v-model="form.lastName" maxlength="100" required :disabled="saving" />
            </div>
            <div class="space-y-2">
              <Label for="profile-first-name">Имя</Label>
              <Input id="profile-first-name" v-model="form.firstName" maxlength="100" required :disabled="saving" />
            </div>
          </div>
          <div class="space-y-2">
            <Label for="profile-middle-name">Отчество</Label>
            <Input id="profile-middle-name" v-model="form.middleName" maxlength="100" :disabled="saving" />
          </div>
          <div class="space-y-2">
            <Label for="profile-bio">О себе</Label>
            <Textarea id="profile-bio" v-model="form.bio" rows="4" maxlength="1000" :disabled="saving" />
            <p class="text-right text-xs text-muted-foreground">{{ form.bio.length }} / 1000</p>
          </div>
          <div class="flex flex-wrap gap-2">
            <Button type="submit" :disabled="saving">{{ saving ? 'Сохранение…' : 'Сохранить' }}</Button>
            <Button type="button" variant="outline" :disabled="saving" @click="resetForm">Отменить изменения</Button>
          </div>
        </form>
        <Button v-else type="button" variant="outline" @click="loadProfile">Повторить загрузку</Button>
      </CardContent>
    </Card>

    <Card>
      <CardHeader>
        <CardTitle>Поиск пользователя</CardTitle>
        <CardDescription>По точному имени пользователя или UUID</CardDescription>
      </CardHeader>
      <CardContent class="space-y-4">
        <form class="flex flex-wrap items-end gap-3" @submit.prevent="findProfile">
          <div class="space-y-2">
            <Label for="profile-search-mode">Поиск по</Label>
            <select id="profile-search-mode" v-model="searchMode" :disabled="searching" class="h-9 rounded-md border border-input bg-background px-3 text-sm">
              <option value="username">Логину</option>
              <option value="id">UUID</option>
            </select>
          </div>
          <div class="min-w-48 flex-1 space-y-2">
            <Label for="profile-search">{{ searchMode === 'id' ? 'UUID пользователя' : 'Имя пользователя' }}</Label>
            <Input id="profile-search" v-model="search" :disabled="searching" required />
          </div>
          <Button type="submit" :disabled="searching || !search.trim()">{{ searching ? 'Поиск…' : 'Найти' }}</Button>
        </form>
        <Alert v-if="searchError" variant="destructive">
          <AlertDescription>{{ searchError }}</AlertDescription>
        </Alert>
        <div v-if="found" class="space-y-2 rounded-lg border p-4">
          <p class="font-medium">{{ [found.lastName, found.firstName, found.middleName].filter(Boolean).join(' ') || found.username }}</p>
          <p class="text-sm text-muted-foreground">@{{ found.username }}</p>
          <p class="break-all text-xs text-muted-foreground">UUID: {{ found.id }}</p>
          <p v-if="found.bio" class="whitespace-pre-wrap break-words text-sm">{{ found.bio }}</p>
        </div>
      </CardContent>
    </Card>
    </template>
  </section>
</template>
